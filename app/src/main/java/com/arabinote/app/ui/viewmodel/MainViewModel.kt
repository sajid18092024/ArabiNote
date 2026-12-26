package com.arabinote.app.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.arabinote.app.ArabiNoteApp
import com.arabinote.app.data.model.ClassNoteContent
import com.arabinote.app.data.model.ClassNoteEntity
import com.arabinote.app.data.model.NoteStatus
import com.arabinote.app.data.prefs.AppSettings
import com.arabinote.app.service.AudioRecorderService
import com.arabinote.app.service.RecordingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ProcessingState(
    val isProcessing: Boolean = false,
    val statusText: String = "",
    val error: String? = null,
    val completedNoteId: Long? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ArabiNoteApp
    private val dao = app.database.noteDao()
    private val settingsRepo = app.settingsRepository
    private val geminiClient = app.geminiClient

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    val recordingState: StateFlow<RecordingState> = AudioRecorderService.state

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val notes: StateFlow<List<ClassNoteEntity>> = _searchQuery
        .flatMapLatest { query ->
            if (query.isBlank()) dao.observeAllNotes() else dao.searchNotes(query.trim())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _boardImages = MutableStateFlow<List<String>>(emptyList())
    val boardImages: StateFlow<List<String>> = _boardImages.asStateFlow()

    private val _classTitleInput = MutableStateFlow("")
    val classTitleInput: StateFlow<String> = _classTitleInput.asStateFlow()

    private val _extraContextInput = MutableStateFlow("")
    val extraContextInput: StateFlow<String> = _extraContextInput.asStateFlow()

    private val _processingState = MutableStateFlow(ProcessingState())
    val processingState: StateFlow<ProcessingState> = _processingState.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateClassTitle(title: String) {
        _classTitleInput.value = title
    }

    fun updateExtraContext(text: String) {
        _extraContextInput.value = text
    }

    fun setOutputLanguage(code: String) {
        viewModelScope.launch {
            settingsRepo.updateOutputLanguage(code)
        }
    }

    fun setSessionMode(modeId: String) {
        viewModelScope.launch {
            settingsRepo.updateSessionMode(modeId)
        }
    }

    fun startRecording() {
        val intent = Intent(app, AudioRecorderService::class.java).apply {
            action = AudioRecorderService.ACTION_START
        }
        ContextCompat.startForegroundService(app, intent)
    }

    fun pauseRecording() {
        val intent = Intent(app, AudioRecorderService::class.java).apply {
            action = AudioRecorderService.ACTION_PAUSE
        }
        app.startService(intent)
    }

    fun resumeRecording() {
        val intent = Intent(app, AudioRecorderService::class.java).apply {
            action = AudioRecorderService.ACTION_RESUME
        }
        app.startService(intent)
    }

    fun stopRecording() {
        val intent = Intent(app, AudioRecorderService::class.java).apply {
            action = AudioRecorderService.ACTION_STOP
        }
        app.startService(intent)
    }

    fun discardCurrentRecording() {
        val path = recordingState.value.currentFilePath
        if (path.isNotBlank()) {
            try {
                File(path).delete()
            } catch (_: Exception) {
            }
        }
        AudioRecorderService.clearLastRecording()
        _boardImages.value = emptyList()
        _classTitleInput.value = ""
        _extraContextInput.value = ""
    }

    fun addBoardImageFromFile(path: String) {
        if (path.isNotBlank() && File(path).exists()) {
            _boardImages.update { it + path }
        }
    }

    fun addBoardImageFromUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val dir = File(app.filesDir, "board_photos").apply { mkdirs() }
                val dest = File(dir, "board_${System.currentTimeMillis()}.jpg")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output ->
                        input.copyTo(output)
                    }
                }
                if (dest.exists() && dest.length() > 0L) {
                    _boardImages.update { it + dest.absolutePath }
                }
            } catch (_: Exception) {
            }
        }
    }

    fun removeBoardImage(path: String) {
        _boardImages.update { list -> list.filterNot { it == path } }
    }

    fun generateNoteFromCurrentSession() {
        val currentSettings = settings.value
        if (currentSettings.apiKey.isBlank()) {
            _processingState.value = ProcessingState(
                isProcessing = false,
                error = "আগে Settings ট্যাবে গিয়ে আপনার Google AI Studio ফ্রি Gemini API Key বসান।"
            )
            return
        }

        val rec = recordingState.value
        val audioFile = rec.currentFilePath.takeIf { it.isNotBlank() }?.let { File(it) }
        val images = _boardImages.value.map { File(it) }.filter { it.exists() }

        if ((audioFile == null || !audioFile.exists()) && images.isEmpty()) {
            _processingState.value = ProcessingState(
                isProcessing = false,
                error = "নোট তৈরির জন্য আগে ক্লাসের অডিও রেকর্ড করুন অথবা বোর্ডের ছবি যোগ করুন।"
            )
            return
        }

        val defaultTitle = SimpleDateFormat("dd MMM ক্লাস", Locale("bn", "BD")).format(Date())
        val title = _classTitleInput.value.trim().ifBlank { defaultTitle }
        val extra = _extraContextInput.value.trim()

        _processingState.value = ProcessingState(
            isProcessing = true,
            statusText = "নোট তৈরি শুরু হচ্ছে..."
        )

        viewModelScope.launch {
            var draftId: Long = 0
            try {
                val imagesJson = json.encodeToString(images.map { it.absolutePath })
                draftId = withContext(Dispatchers.IO) {
                    dao.insertNote(
                        ClassNoteEntity(
                            title = title,
                            durationSeconds = rec.elapsedSeconds,
                            audioPath = audioFile?.absolutePath.orEmpty(),
                            boardImagePathsJson = imagesJson,
                            status = NoteStatus.PROCESSING
                        )
                    )
                }

                val result = geminiClient.generateClassNote(
                    settings = currentSettings,
                    classTitle = title,
                    audioFile = audioFile,
                    boardImageFiles = images,
                    extraContext = extra,
                    onProgress = { status ->
                        _processingState.update { it.copy(statusText = status) }
                    }
                )

                val contentJson = json.encodeToString(result.content)
                withContext(Dispatchers.IO) {
                    val existing = dao.getNoteById(draftId)
                    if (existing != null) {
                        dao.updateNote(
                            existing.copy(
                                title = result.content.title.ifBlank { title },
                                topic = result.content.topic,
                                noteContentJson = contentJson,
                                rawMarkdown = result.rawText,
                                vocabCount = result.content.vocabulary.size,
                                grammarCount = result.content.grammarRules.size,
                                status = NoteStatus.COMPLETED,
                                errorMessage = ""
                            )
                        )
                    }
                }

                AudioRecorderService.clearLastRecording()
                _boardImages.value = emptyList()
                _classTitleInput.value = ""
                _extraContextInput.value = ""

                _processingState.value = ProcessingState(
                    isProcessing = false,
                    completedNoteId = draftId
                )
            } catch (e: Exception) {
                if (draftId > 0) {
                    withContext(Dispatchers.IO) {
                        val existing = dao.getNoteById(draftId)
                        if (existing != null) {
                            dao.updateNote(
                                existing.copy(
                                    status = NoteStatus.FAILED,
                                    errorMessage = e.localizedMessage ?: "অজানা ত্রুটি"
                                )
                            )
                        }
                    }
                }
                _processingState.value = ProcessingState(
                    isProcessing = false,
                    error = e.localizedMessage ?: "নোট তৈরি করা যায়নি। আবার চেষ্টা করুন।"
                )
            }
        }
    }

    fun regenerateNote(note: ClassNoteEntity) {
        val currentSettings = settings.value
        if (currentSettings.apiKey.isBlank()) {
            _processingState.value = ProcessingState(error = "আগে Settings থেকে Gemini API Key বসান।")
            return
        }
        val audioFile = note.audioPath.takeIf { it.isNotBlank() }?.let { File(it) }?.takeIf { it.exists() }
        val images = decodeImagePaths(note.boardImagePathsJson).map { File(it) }.filter { it.exists() }
        if (audioFile == null && images.isEmpty()) {
            _processingState.value = ProcessingState(error = "এই ক্লাসের মূল অডিও বা ছবি আর ফোনে নেই।")
            return
        }

        _processingState.value = ProcessingState(isProcessing = true, statusText = "আবার নোট তৈরি হচ্ছে...")
        viewModelScope.launch {
            try {
                val result = geminiClient.generateClassNote(
                    settings = currentSettings,
                    classTitle = note.title,
                    audioFile = audioFile,
                    boardImageFiles = images,
                    onProgress = { status ->
                        _processingState.update { it.copy(statusText = status) }
                    }
                )
                withContext(Dispatchers.IO) {
                    dao.updateNote(
                        note.copy(
                            title = result.content.title.ifBlank { note.title },
                            topic = result.content.topic,
                            noteContentJson = json.encodeToString(result.content),
                            rawMarkdown = result.rawText,
                            vocabCount = result.content.vocabulary.size,
                            grammarCount = result.content.grammarRules.size,
                            status = NoteStatus.COMPLETED,
                            errorMessage = ""
                        )
                    )
                }
                _processingState.value = ProcessingState(isProcessing = false)
            } catch (e: Exception) {
                _processingState.value = ProcessingState(
                    isProcessing = false,
                    error = e.localizedMessage ?: "আবার নোট তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun clearProcessingMessages() {
        _processingState.value = ProcessingState()
    }

    fun observeNote(id: Long) = dao.observeNoteById(id)

    fun decodeNoteContent(entity: ClassNoteEntity): ClassNoteContent {
        return try {
            if (entity.noteContentJson.isBlank()) {
                ClassNoteContent(title = entity.title, topic = entity.topic, summary = entity.rawMarkdown)
            } else {
                json.decodeFromString<ClassNoteContent>(entity.noteContentJson)
            }
        } catch (_: Exception) {
            ClassNoteContent(title = entity.title, topic = entity.topic, summary = entity.rawMarkdown)
        }
    }

    fun decodeImagePaths(pathsJson: String): List<String> {
        return try {
            json.decodeFromString<List<String>>(pathsJson)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun deleteNote(note: ClassNoteEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (note.audioPath.isNotBlank()) File(note.audioPath).delete()
                decodeImagePaths(note.boardImagePathsJson).forEach { File(it).delete() }
            } catch (_: Exception) {
            }
            dao.deleteNote(note)
        }
    }

    fun saveSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            settingsRepo.saveSettings(newSettings)
        }
    }
}
