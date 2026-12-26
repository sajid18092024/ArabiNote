package com.arabinote.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddAPhoto
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.arabinote.app.data.model.ClassNoteEntity
import com.arabinote.app.data.prefs.NoteLanguage
import com.arabinote.app.data.prefs.SessionMode
import com.arabinote.app.service.AudioRecorderService
import com.arabinote.app.ui.theme.DangerRed
import com.arabinote.app.ui.theme.MutedText
import com.arabinote.app.ui.theme.NavyDark
import com.arabinote.app.ui.theme.NavyLight
import com.arabinote.app.ui.theme.NavyMist
import com.arabinote.app.ui.theme.NavyPrimary
import com.arabinote.app.ui.theme.OrangeAccent
import com.arabinote.app.ui.theme.OrangeTint
import com.arabinote.app.ui.viewmodel.MainViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onOpenNote: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val context = LocalContext.current
    val recState by viewModel.recordingState.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val boardImages by viewModel.boardImages.collectAsState()
    val classTitle by viewModel.classTitleInput.collectAsState()
    val extraContext by viewModel.extraContextInput.collectAsState()
    val processing by viewModel.processingState.collectAsState()
    val notes by viewModel.notes.collectAsState()

    var pendingCameraPath by remember { mutableStateOf<String?>(null) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results[Manifest.permission.RECORD_AUDIO] == true) {
            viewModel.startRecording()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraPath
        if (success && path != null) {
            viewModel.addBoardImageFromFile(path)
        }
        pendingCameraPath = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val dir = File(context.filesDir, "board_photos").apply { mkdirs() }
            val photoFile = File(dir, "slide_${System.currentTimeMillis()}.jpg")
            pendingCameraPath = photoFile.absolutePath
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            cameraLauncher.launch(uri)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        uris.forEach { viewModel.addBoardImageFromUri(it) }
    }

    LaunchedEffect(processing.completedNoteId) {
        val completedId = processing.completedNoteId
        if (completedId != null) {
            viewModel.clearProcessingMessages()
            onOpenNote(completedId)
        }
    }

    fun launchRecord() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isEmpty()) viewModel.startRecording()
        else audioPermissionLauncher.launch(needed.toTypedArray())
    }

    fun launchCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val dir = File(context.filesDir, "board_photos").apply { mkdirs() }
            val photoFile = File(dir, "slide_${System.currentTimeMillis()}.jpg")
            pendingCameraPath = photoFile.absolutePath
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Minimal Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Note",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NavyPrimary
                        )
                        Text(
                            text = "Forge",
                            style = MaterialTheme.typography.headlineMedium,
                            color = OrangeAccent
                        )
                    }
                    Text(
                        text = "Classes • Conferences • 10 Languages",
                        style = MaterialTheme.typography.labelMedium,
                        color = MutedText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OrangeTint,
                    border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Language,
                            contentDescription = null,
                            tint = OrangeAccent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = settings.outputLanguage.nativeName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyDark
                        )
                    }
                }
            }
        }

        // Compact API Key Banner (only when missing)
        if (settings.apiKey.isBlank()) {
            item {
                Surface(
                    color = OrangeTint,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, OrangeAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = OrangeAccent
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Add your free Gemini API Key in Settings to start.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NavyDark,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onOpenSettings) {
                            Text("Setup", color = OrangeAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Minimal Dark Navy Hero Recorder Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(NavyDark, NavyLight)))
                        .padding(horizontal = 20.dp, vertical = 22.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                recState.isRecording && recState.isPaused -> "PAUSED"
                                recState.isRecording -> "RECORDING"
                                recState.currentFilePath.isNotBlank() -> "READY TO SUMMARIZE"
                                else -> "TAP TO RECORD"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            color = if (recState.isRecording && !recState.isPaused) OrangeAccent else Color(0xFFB6C6DC)
                        )

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = AudioRecorderService.formatDuration(recState.elapsedSeconds),
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.5.sp
                        )

                        Spacer(Modifier.height(10.dp))

                        // Minimal Audio Level Bars
                        val normalizedAmp = (recState.amplitude / 16000f).coerceIn(0.06f, 1f)
                        val animatedAmp by animateFloatAsState(
                            targetValue = if (recState.isRecording && !recState.isPaused) normalizedAmp else 0.06f,
                            label = "amp"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(22.dp)
                        ) {
                            listOf(0.4f, 0.7f, 1f, 0.8f, 0.5f, 0.9f, 0.6f, 0.35f).forEach { w ->
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height((20 * animatedAmp * w).coerceAtLeast(4f).dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(
                                            if (recState.isRecording && !recState.isPaused) OrangeAccent
                                            else Color.White.copy(alpha = 0.25f)
                                        )
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        if (!recState.isRecording) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { launchRecord() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OrangeAccent,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp)
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (recState.currentFilePath.isBlank()) "Start Recording" else "Record Again",
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                if (recState.currentFilePath.isNotBlank()) {
                                    IconButton(
                                        onClick = { viewModel.discardCurrentRecording() },
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Discard",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (recState.isPaused) viewModel.resumeRecording()
                                        else viewModel.pauseRecording()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(
                                        if (recState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (recState.isPaused) "Resume" else "Pause")
                                }

                                Button(
                                    onClick = { viewModel.stopRecording() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DangerRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Stop", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        if (!recState.error.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = recState.error.orEmpty(),
                                color = Color(0xFFFCA5A5),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Minimal Mode & 10-Language Quick Selectors
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "MODE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MutedText
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SessionMode.entries) { mode ->
                        val selected = settings.sessionMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setSessionMode(mode.id) },
                            label = {
                                Text(
                                    mode.shortLabel,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = NavyPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFFD6DFEB)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Text(
                    text = "OUTPUT LANGUAGE (10)",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MutedText
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NoteLanguage.ALL) { lang ->
                        val selected = settings.outputLanguageCode == lang.code
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.setOutputLanguage(lang.code) },
                            label = {
                                Text(
                                    lang.nativeName,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = OrangeAccent,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = NavyPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = Color(0xFFD6DFEB)
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                    }
                }
            }
        }

        // Minimal Slide / Board Photos + Title + Generate Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Icon(
                                Icons.Rounded.AddAPhoto,
                                contentDescription = null,
                                tint = NavyPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Slide Photo", color = NavyPrimary)
                        }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Icon(
                                Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = NavyPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Gallery", color = NavyPrimary)
                        }
                    }

                    if (boardImages.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(boardImages) { path ->
                                val bitmap = remember(path) {
                                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, NavyMist, RoundedCornerShape(10.dp))
                                ) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(NavyDark.copy(alpha = 0.75f))
                                            .clickable { viewModel.removeBoardImage(path) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove",
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = classTitle,
                        onValueChange = viewModel::updateClassTitle,
                        label = { Text("Title (optional)") },
                        placeholder = { Text("e.g. AI Summit Keynote / Physics Ch. 4") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    OutlinedTextField(
                        value = extraContext,
                        onValueChange = viewModel::updateExtraContext,
                        label = { Text("Focus instruction (optional)") },
                        placeholder = { Text("e.g. Highlight action items & formulas") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    val canGenerate = !recState.isRecording &&
                        !processing.isProcessing &&
                        (recState.currentFilePath.isNotBlank() || boardImages.isNotEmpty())

                    Button(
                        onClick = { viewModel.generateNoteFromCurrentSession() },
                        enabled = canGenerate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrangeAccent,
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFCBD5E1),
                            disabledContentColor = Color(0xFF64748B)
                        )
                    ) {
                        if (processing.isProcessing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                processing.statusText.ifBlank { "Generating note..." },
                                color = Color.White
                            )
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Generate Notes & PDF (${settings.outputLanguage.nativeName})",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!processing.error.isNullOrBlank()) {
                        Text(
                            text = processing.error.orEmpty(),
                            color = DangerRed,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Recent Notes
        if (notes.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyPrimary
                    )
                    TextButton(onClick = onOpenHistory) {
                        Text("View all", color = OrangeAccent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            items(notes.take(3), key = { it.id }) { note ->
                NoteSummaryRow(note = note, onClick = { onOpenNote(note.id) })
            }
        }
    }
}

@Composable
fun NoteSummaryRow(note: ClassNoteEntity, onClick: () -> Unit) {
    val dateStr = remember(note.createdAt) {
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault()).format(Date(note.createdAt))
    }
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (note.durationSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NavyMist
                    ) {
                        Text(
                            text = AudioRecorderService.formatDuration(note.durationSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            if (note.topic.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = note.topic,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(dateStr, style = MaterialTheme.typography.labelMedium, color = MutedText)
                Text(
                    "• ${note.vocabCount} terms",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyPrimary
                )
                Text(
                    "• ${note.grammarCount} concepts",
                    style = MaterialTheme.typography.labelMedium,
                    color = OrangeAccent
                )
            }
        }
    }
}
