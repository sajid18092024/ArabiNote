package com.arabinote.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.arabinote.app.MainActivity
import com.arabinote.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class RecordingState(
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val elapsedSeconds: Long = 0,
    val amplitude: Int = 0,
    val currentFilePath: String = "",
    val error: String? = null
)

class AudioRecorderService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaRecorder: MediaRecorder? = null
    private var timerJob: Job? = null
    private var outputFile: File? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecording()
            ACTION_PAUSE -> pauseRecording()
            ACTION_RESUME -> resumeRecording()
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording() {
        if (_state.value.isRecording) return

        try {
            val recordingsDir = File(filesDir, "recordings").apply { mkdirs() }
            val file = File(recordingsDir, "arabic_class_${System.currentTimeMillis()}.m4a")
            outputFile = file

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(this)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }

            recorder.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                // Mono 16kHz 48kbps keeps 1 hour of clear speech under ~22MB (ideal for Gemini free tier)
                setAudioChannels(1)
                setAudioSamplingRate(16000)
                setAudioEncodingBitRate(48000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }

            mediaRecorder = recorder

            val notification = buildNotification("ক্লাস রেকর্ডিং চলছে...")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }

            _state.value = RecordingState(
                isRecording = true,
                isPaused = false,
                elapsedSeconds = 0,
                amplitude = 0,
                currentFilePath = file.absolutePath
            )
            startTimerAndMeter()
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isRecording = false,
                    isPaused = false,
                    error = "রেকর্ডিং শুরু করা যায়নি: ${e.localizedMessage}"
                )
            }
            releaseRecorder()
            stopSelf()
        }
    }

    private fun pauseRecording() {
        val recorder = mediaRecorder ?: return
        if (!_state.value.isRecording || _state.value.isPaused) return
        try {
            recorder.pause()
            _state.update { it.copy(isPaused = true, amplitude = 0) }
            updateNotification("রেকর্ডিং পজ করা আছে")
        } catch (_: Exception) {
        }
    }

    private fun resumeRecording() {
        val recorder = mediaRecorder ?: return
        if (!_state.value.isRecording || !_state.value.isPaused) return
        try {
            recorder.resume()
            _state.update { it.copy(isPaused = false) }
            updateNotification("ক্লাস রেকর্ডিং চলছে...")
        } catch (_: Exception) {
        }
    }

    private fun stopRecording() {
        timerJob?.cancel()
        val savedPath = outputFile?.absolutePath.orEmpty()
        val duration = _state.value.elapsedSeconds
        try {
            mediaRecorder?.stop()
        } catch (_: Exception) {
        } finally {
            releaseRecorder()
        }
        _state.value = RecordingState(
            isRecording = false,
            isPaused = false,
            elapsedSeconds = duration,
            amplitude = 0,
            currentFilePath = savedPath
        )
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startTimerAndMeter() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            var tick = 0
            while (_state.value.isRecording) {
                delay(200)
                if (!_state.value.isPaused) {
                    val amp = try {
                        mediaRecorder?.maxAmplitude ?: 0
                    } catch (_: Exception) {
                        0
                    }
                    tick++
                    val newSeconds = if (tick % 5 == 0) _state.value.elapsedSeconds + 1 else _state.value.elapsedSeconds
                    _state.update { it.copy(elapsedSeconds = newSeconds, amplitude = amp) }
                    if (tick % 25 == 0) {
                        updateNotification("রেকর্ডিং চলছে • ${formatDuration(newSeconds)}")
                    }
                }
            }
        }
    }

    private fun releaseRecorder() {
        try {
            mediaRecorder?.reset()
            mediaRecorder?.release()
        } catch (_: Exception) {
        }
        mediaRecorder = null
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(text: String): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ArabiNote")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .setContentIntent(openAppIntent)
            .build()
    }

    private fun updateNotification(text: String) {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }

    override fun onDestroy() {
        timerJob?.cancel()
        releaseRecorder()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.arabinote.app.action.START"
        const val ACTION_PAUSE = "com.arabinote.app.action.PAUSE"
        const val ACTION_RESUME = "com.arabinote.app.action.RESUME"
        const val ACTION_STOP = "com.arabinote.app.action.STOP"

        private const val CHANNEL_ID = "arabinote_recording"
        private const val NOTIFICATION_ID = 1001

        private val _state = MutableStateFlow(RecordingState())
        val state: StateFlow<RecordingState> = _state.asStateFlow()

        fun clearLastRecording() {
            _state.value = RecordingState()
        }

        fun formatDuration(seconds: Long): String {
            val h = seconds / 3600
            val m = (seconds % 3600) / 60
            val s = seconds % 60
            return if (h > 0) {
                String.format("%02d:%02d:%02d", h, m, s)
            } else {
                String.format("%02d:%02d", m, s)
            }
        }
    }
}
