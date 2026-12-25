package com.alertslider.macro.ui.screens.recordings

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.AudioRecordingItem
import com.alertslider.macro.ui.design.MacroColors
import com.alertslider.macro.ui.design.components.MacroCard
import com.alertslider.macro.ui.design.components.ScreenHeader
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RecordingsScreen(
    recordings: List<AudioRecordingItem>,
    onShare: (AudioRecordingItem) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var playingId by remember { mutableStateOf<Long?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var totalDurationMs by remember { mutableIntStateOf(1) }
    var deleteCandidate by remember { mutableStateOf<AudioRecordingItem?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
        }
    }

    LaunchedEffect(playingId) {
        if (playingId != null) {
            while (isActive && playingId != null) {
                currentPosMs = runCatching { mediaPlayer?.currentPosition ?: 0 }.getOrDefault(0)
                delay(150L)
            }
        } else {
            currentPosMs = 0
        }
    }

    fun stopPlayback() {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        playingId = null
    }

    fun togglePlay(item: AudioRecordingItem) {
        if (playingId == item.id) {
            stopPlayback()
            return
        }
        stopPlayback()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(item.contentUri))
                prepare()
                setOnCompletionListener { stopPlayback() }
                start()
            }
            mediaPlayer = mp
            totalDurationMs = mp.duration.coerceAtLeast(1)
            playingId = item.id
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ScreenHeader(title = "Recordings", onBack = onBack)

        if (recordings.isEmpty()) {
            EmptyRecordings()
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(recordings, key = { it.id }) { item ->
                    val isPlaying = playingId == item.id
                    MacroCard {
                        RecordingRow(
                            item = item,
                            isPlaying = isPlaying,
                            progress = if (isPlaying) {
                                (currentPosMs.toFloat() / totalDurationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            },
                            onTogglePlay = { togglePlay(item) },
                            onShare = { onShare(item) },
                            onRequestDelete = { deleteCandidate = item },
                        )
                    }
                }
            }
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = MacroColors.card,
            title = {
                Text(
                    text = "Delete recording?",
                    color = MacroColors.textPrimary,
                )
            },
            text = {
                Text(
                    text = "Remove \"${candidate.displayName}\" permanently from your phone?",
                    color = MacroColors.textSecondary,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (playingId == candidate.id) stopPlayback()
                        onDelete(candidate.id)
                        deleteCandidate = null
                    },
                ) {
                    Text("Delete", color = MacroColors.red)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = MacroColors.textSecondary)
                }
            },
        )
    }
}

@Composable
private fun EmptyRecordings() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Mic,
            contentDescription = null,
            tint = MacroColors.iconIdle,
            modifier = Modifier.size(56.dp),
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "No recordings yet",
            style = MaterialTheme.typography.headlineSmall,
            color = MacroColors.textPrimary,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Set Voice Recording on a slider position, then slide to it.",
            style = MaterialTheme.typography.bodyMedium,
            color = MacroColors.textSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun RecordingRow(
    item: AudioRecordingItem,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = if (isPlaying) MacroColors.red else MacroColors.control,
                onClick = onTogglePlay,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Stop" else "Play",
                        tint = if (isPlaying) Color.White else MacroColors.textPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MacroColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatDate(item.dateAddedEpochSec)} • ${formatDuration(item.durationMs)} • ${item.sizeBytes / 1024} KB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MacroColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = "Share",
                    tint = MacroColors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onRequestDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = MacroColors.textDim,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        if (isPlaying) {
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(CircleShape),
                color = MacroColors.red,
                trackColor = MacroColors.control,
            )
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

private fun formatDate(epochSec: Long): String {
    if (epochSec <= 0L) return "Recent"
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(epochSec * 1000L))
}
