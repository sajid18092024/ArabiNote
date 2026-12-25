package com.arabinote.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.material.icons.rounded.GraphicEq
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
import com.arabinote.app.service.AudioRecorderService
import com.arabinote.app.ui.theme.DangerRed
import com.arabinote.app.ui.theme.EmeraldContainer
import com.arabinote.app.ui.theme.EmeraldDark
import com.arabinote.app.ui.theme.EmeraldPrimary
import com.arabinote.app.ui.theme.GoldAccent
import com.arabinote.app.ui.theme.GoldContainer
import com.arabinote.app.ui.theme.MutedText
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
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true
        if (micGranted) {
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
            val photoFile = File(dir, "board_${System.currentTimeMillis()}.jpg")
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
        if (needed.isEmpty()) {
            viewModel.startRecording()
        } else {
            audioPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    fun launchCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            val dir = File(context.filesDir, "board_photos").apply { mkdirs() }
            val photoFile = File(dir, "board_${System.currentTimeMillis()}.jpg")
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
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ArabiNote",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "আরবি ক্লাসের অডিও → বাংলা নোট ও PDF",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldContainer
                ) {
                    Text(
                        text = "العربية",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldDark
                    )
                }
            }
        }

        if (settings.apiKey.isBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = GoldContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = Color(0xFF8A5D0B)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Gemini API Key সেট করুন",
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF4A350E)
                            )
                            Text(
                                text = "Google AI Studio থেকে ফ্রি Key এনে Settings-এ বসালেই অডিও থেকে নোট তৈরি হবে।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF5C4314)
                            )
                        }
                        TextButton(onClick = onOpenSettings) {
                            Text("Settings", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Main Recorder Studio Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(EmeraldPrimary, Color(0xFF17665C))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFFEBD29F),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = when {
                                    recState.isRecording && recState.isPaused -> "রেকর্ডিং পজ করা আছে"
                                    recState.isRecording -> "ক্লাস রেকর্ডিং চলছে..."
                                    recState.currentFilePath.isNotBlank() -> "রেকর্ডিং সম্পন্ন • নোট তৈরির জন্য প্রস্তুত"
                                    else -> "ক্লাস শুরু করতে রেকর্ড বাটনে চাপুন"
                                },
                                color = Color(0xFFEAF3F1),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(Modifier.height(10.dp))

                        Text(
                            text = AudioRecorderService.formatDuration(recState.elapsedSeconds),
                            fontSize = 44.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 1.sp
                        )

                        Spacer(Modifier.height(10.dp))

                        // Simple live audio level bar
                        val normalizedAmp = (recState.amplitude / 16000f).coerceIn(0.05f, 1f)
                        val animatedAmp by animateFloatAsState(
                            targetValue = if (recState.isRecording && !recState.isPaused) normalizedAmp else 0.05f,
                            label = "amp"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.height(28.dp)
                        ) {
                            val weights = listOf(0.45f, 0.7f, 1f, 0.85f, 0.55f, 0.9f, 0.65f, 0.4f)
                            weights.forEach { w ->
                                Box(
                                    modifier = Modifier
                                        .width(6.dp)
                                        .height((26 * animatedAmp * w).coerceAtLeast(4f).dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(GoldAccent.copy(alpha = if (recState.isRecording) 0.95f else 0.4f))
                                )
                            }
                        }

                        Spacer(Modifier.height(18.dp))

                        // Control Buttons
                        if (!recState.isRecording) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { launchRecord() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GoldAccent,
                                        contentColor = EmeraldDark
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (recState.currentFilePath.isBlank()) "রেকর্ডিং শুরু করুন" else "নতুন রেকর্ডিং",
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (recState.currentFilePath.isNotBlank()) {
                                    IconButton(
                                        onClick = { viewModel.discardCurrentRecording() },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.16f))
                                    ) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "মুছে ফেলুন",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (recState.isPaused) viewModel.resumeRecording()
                                        else viewModel.pauseRecording()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        if (recState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                        contentDescription = null
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (recState.isPaused) "চালু রাখুন" else "পজ করুন")
                                }

                                Button(
                                    onClick = { viewModel.stopRecording() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DangerRed,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("শেষ করুন", fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (!recState.error.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = recState.error.orEmpty(),
                                color = Color(0xFFFFD6D4),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Digital Board Photos Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "ডিজিটাল বোর্ডের ছবি (ঐচ্ছিক)",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = "ক্লাসের সময় বোর্ডের ছবি তুলে রাখলে অডিওর সাথে মিলিয়ে আরও নির্ভুল নোট তৈরি হবে।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedText
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { launchCamera() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.AddAPhoto, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ছবি তুলুন")
                        }
                        OutlinedButton(
                            onClick = { galleryLauncher.launch("image/*") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("গ্যালারি")
                        }
                    }

                    if (boardImages.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(boardImages) { path ->
                                val bitmap = remember(path) {
                                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                                }
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, EmeraldContainer, RoundedCornerShape(12.dp))
                                ) {
                                    if (bitmap != null) {
                                        Image(
                                            bitmap = bitmap,
                                            contentDescription = "বোর্ডের ছবি",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.65f))
                                            .clickable { viewModel.removeBoardImage(path) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "সরান",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Note Generation Form
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = classTitle,
                        onValueChange = viewModel::updateClassTitle,
                        label = { Text("ক্লাসের শিরোনাম (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: ক্লাস ০৫ — মুবতাদা ও খবর") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = extraContext,
                        onValueChange = viewModel::updateExtraContext,
                        label = { Text("অতিরিক্ত নির্দেশনা (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: সব নতুন শব্দের বহুবচন আলাদা করে দিও") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(Modifier.height(14.dp))

                    val canGenerate = !recState.isRecording &&
                        !processing.isProcessing &&
                        (recState.currentFilePath.isNotBlank() || boardImages.isNotEmpty())

                    Button(
                        onClick = { viewModel.generateNoteFromCurrentSession() },
                        enabled = canGenerate,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        if (processing.isProcessing) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(processing.statusText.ifBlank { "নোট তৈরি হচ্ছে..." })
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("বিস্তারিত আরবি নোট ও PDF তৈরি করুন", fontWeight = FontWeight.Bold)
                        }
                    }

                    if (!processing.error.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = processing.error.orEmpty(),
                            color = DangerRed,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Recent Classes Preview
        if (notes.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "সাম্প্রতিক ক্লাসসমূহ",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldPrimary
                    )
                    TextButton(onClick = onOpenHistory) {
                        Text("সব দেখুন", color = EmeraldPrimary)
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
        SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale("bn", "BD")).format(Date(note.createdAt))
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    modifier = Modifier.weight(1f)
                )
                if (note.durationSeconds > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldContainer
                    ) {
                        Text(
                            text = AudioRecorderService.formatDuration(note.durationSeconds),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldDark,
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
                    color = MutedText
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedText
                )
                Text(
                    text = "• শব্দ: ${note.vocabCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary
                )
                Text(
                    text = "• গ্রামার: ${note.grammarCount}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldAccent
                )
            }
        }
    }
}
