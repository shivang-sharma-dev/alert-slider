package com.alertslider.macro.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaRecorder
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import com.alertslider.macro.data.MediaStoreRecordingsRepository
import com.alertslider.macro.model.RecordingState
import com.alertslider.macro.model.RecordingTriggerMode
import com.alertslider.macro.model.RecordingsRepository
import com.alertslider.macro.model.SliderPosition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AudioRecordingController(
    private val context: Context,
    private val recordingsRepository: RecordingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _recordingState = MutableStateFlow<RecordingState>(RecordingState.Idle)
    val recordingState: StateFlow<RecordingState> = _recordingState.asStateFlow()

    private var mediaRecorder: MediaRecorder? = null
    private var activePfd: ParcelFileDescriptor? = null
    private var activeUri: Uri? = null

    @Synchronized
    fun startRecording(
        triggerPosition: SliderPosition,
        triggerMode: RecordingTriggerMode,
    ): Result<String> {
        if (_recordingState.value is RecordingState.Recording) {
            return Result.success((_recordingState.value as RecordingState.Recording).fileName)
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "SliderRec_$timestamp.m4a"

        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                put(
                    MediaStore.Audio.Media.RELATIVE_PATH,
                    MediaStoreRecordingsRepository.RECORDINGS_RELATIVE_DIR,
                )
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create MediaStore entry for recording")
            val pfd = resolver.openFileDescriptor(uri, "w")
                ?: run {
                    resolver.delete(uri, null, null)
                    error("Unable to open file descriptor for recording")
                }

            val recorder = MediaRecorder(context).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioEncodingBitRate(128_000)
                setAudioSamplingRate(44_100)
                setOutputFile(pfd.fileDescriptor)
                prepare()
                start()
            }

            activeUri = uri
            activePfd = pfd
            mediaRecorder = recorder
            _recordingState.value = RecordingState.Recording(
                startedAtEpochMs = System.currentTimeMillis(),
                triggerPosition = triggerPosition,
                triggerMode = triggerMode,
                fileName = fileName,
            )
            fileName
        }.onFailure {
            cleanupFailedStart()
        }
    }

    @Synchronized
    fun stopRecording(): Boolean {
        val recorder = mediaRecorder ?: return false
        var stoppedCleanly = true
        runCatching {
            recorder.stop()
        }.onFailure {
            stoppedCleanly = false
        }
        runCatching { recorder.release() }
        mediaRecorder = null

        runCatching { activePfd?.close() }
        activePfd = null

        val uri = activeUri
        activeUri = null

        if (uri != null) {
            if (stoppedCleanly) {
                val finalizeValues = ContentValues().apply {
                    put(MediaStore.Audio.Media.IS_PENDING, 0)
                }
                runCatching { context.contentResolver.update(uri, finalizeValues, null, null) }
            } else {
                runCatching { context.contentResolver.delete(uri, null, null) }
            }
        }

        _recordingState.value = RecordingState.Idle
        scope.launch { recordingsRepository.refresh() }
        return stoppedCleanly
    }

    private fun cleanupFailedStart() {
        runCatching { mediaRecorder?.release() }
        mediaRecorder = null
        runCatching { activePfd?.close() }
        activePfd = null
        activeUri?.let { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
        activeUri = null
        _recordingState.value = RecordingState.Idle
    }
}
