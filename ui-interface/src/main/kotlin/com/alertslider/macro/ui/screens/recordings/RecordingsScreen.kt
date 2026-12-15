package com.alertslider.macro.ui.screens.recordings

import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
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
import com.alertslider.macro.ui.design.StudioTheme
import com.alertslider.macro.ui.design.components.StudioStatusPill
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
    modifier: Modifier = Modifier,
) {
    val colors = StudioTheme.colors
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Recordings",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.inkPrimary,
                )
                Text(
                    text = "Saved clips from Alert Slider macros",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
            StudioStatusPill(
                text = "${recordings.size} ${if (recordings.size == 1) "clip" else "clips"}",
                dotColor = if (recordings.isNotEmpty()) colors.onePlusRed else colors.inkTertiary,
                isPositive = false,
            )
        }

        if (recordings.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = colors.card,
                border = BorderStroke(1.dp, colors.border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.onePlusRedBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colors.onePlusRed,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = "No recordings yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                    )
                    Text(
                        text = "Assign Voice Recording to any slider slot and slide into it to capture a memo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
            ) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = colors.card,
                        border = BorderStroke(1.dp, colors.border),
                        shadowElevation = if (colors.isDark) 0.dp else 2.dp,
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            recordings.forEachIndexed { index, item ->
                                val isPlaying = playingId == item.id
                                RecordingStudioRow(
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
                                if (index < recordings.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                        color = colors.divider,
                                        thickness = 1.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = colors.card,
            title = {
                Text(
                    text = "Delete Recording?",
                    color = colors.inkPrimary,
                )
            },
            text = {
                Text(
                    text = "Remove \"${candidate.displayName}\" permanently from MediaStore?",
                    color = colors.inkSecondary,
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
                    Text("Delete", color = colors.onePlusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = colors.inkSecondary)
                }
            },
        )
    }
}

@Composable
private fun RecordingStudioRow(
    item: AudioRecordingItem,
    isPlaying: Boolean,
    progress: Float,
    onTogglePlay: () -> Unit,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = StudioTheme.colors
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
                color = if (isPlaying) colors.onePlusRed else colors.surfaceSubtle,
                onClick = onTogglePlay,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Stop" else "Play",
                        tint = if (isPlaying) Color.White else colors.inkPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${formatDate(item.dateAddedEpochSec)} • ${formatDuration(item.durationMs)} • ${item.sizeBytes / 1024} KB",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            IconButton(onClick = onShare, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.IosShare,
                    contentDescription = "Share",
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onRequestDelete, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete",
                    tint = colors.inkTertiary,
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
                color = colors.onePlusRed,
                trackColor = colors.surfaceSubtle,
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
