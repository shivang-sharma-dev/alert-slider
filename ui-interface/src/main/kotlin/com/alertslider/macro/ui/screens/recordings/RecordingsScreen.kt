package com.alertslider.macro.ui.screens.recordings

import android.media.MediaPlayer
import android.net.Uri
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alertslider.macro.model.AudioRecordingItem
import com.alertslider.macro.ui.design.IosDivider
import com.alertslider.macro.ui.design.IosElevated
import com.alertslider.macro.ui.design.IosLabelPrimary
import com.alertslider.macro.ui.design.IosLabelSecondary
import com.alertslider.macro.ui.design.IosRed
import com.alertslider.macro.ui.design.IosSurface
import com.alertslider.macro.ui.design.OledBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Apple Voice Memos Dark style recordings browser and inline player.
 */
@Composable
fun RecordingsScreen(
    recordings: List<AudioRecordingItem>,
    onShare: (AudioRecordingItem) -> Unit,
    onDelete: (Long) -> Unit,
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
        currentPosMs = 0
    }

    fun togglePlayback(item: AudioRecordingItem) {
        if (playingId == item.id) {
            stopPlayback()
            return
        }

        stopPlayback()
        val player = MediaPlayer()
        runCatching {
            player.setDataSource(context, Uri.parse(item.contentUri))
            player.setOnCompletionListener {
                playingId = null
                currentPosMs = 0
                runCatching { player.release() }
                mediaPlayer = null
            }
            player.prepare()
            totalDurationMs = player.duration.coerceAtLeast(1)
            player.start()
            mediaPlayer = player
            playingId = item.id
        }.onFailure {
            runCatching { player.release() }
            playingId = null
        }
    }

    deleteCandidate?.let { candidate ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = IosSurface,
            title = { Text("Delete Recording?", color = IosLabelPrimary) },
            text = {
                Text(
                    "Remove ${candidate.displayName} permanently from your device?",
                    color = IosLabelSecondary,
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
                    Text("Delete", color = IosRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = IosLabelPrimary)
                }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Voice Memos",
                style = MaterialTheme.typography.headlineSmall,
                color = IosLabelPrimary,
            )
            Text(
                text = "${recordings.size} clips",
                style = MaterialTheme.typography.bodySmall,
                color = IosLabelSecondary,
            )
        }

        if (recordings.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(32.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(IosSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = IosLabelSecondary,
                        )
                    }
                    Text(
                        text = "No Recordings",
                        style = MaterialTheme.typography.titleMedium,
                        color = IosLabelPrimary,
                    )
                    Text(
                        text = "Assign Voice Rec to any Alert Slider slot to save recordings in Music/AlertSliderRecordings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = IosLabelSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 104.dp),
        ) {
            itemsIndexed(recordings, key = { _, item -> item.id }) { index, item ->
                val isPlaying = playingId == item.id
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isPlaying) IosLabelPrimary else IosElevated,
                            onClick = { togglePlayback(item) },
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop" else "Play",
                                    tint = if (isPlaying) OledBlack else IosLabelPrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = IosLabelPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val durationText = formatDurationMs(item.durationMs)
                            val kb = (item.sizeBytes / 1024L).coerceAtLeast(1L)
                            val dateText = SimpleDateFormat("MMM dd, HH:mm", Locale.US)
                                .format(Date(item.dateAddedEpochSec * 1000L))
                            Text(
                                text = "$dateText  •  $durationText  •  ${kb} KB",
                                style = MaterialTheme.typography.bodySmall,
                                color = IosLabelSecondary,
                            )
                        }

                        IconButton(onClick = { onShare(item) }) {
                            Icon(
                                Icons.Rounded.IosShare,
                                contentDescription = "Share",
                                tint = IosLabelSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(onClick = { deleteCandidate = item }) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Delete",
                                tint = IosLabelSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    if (isPlaying) {
                        val progress = (currentPosMs.toFloat() / totalDurationMs.toFloat())
                            .coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(
                                progress = { progress },
                                color = IosLabelPrimary,
                                trackColor = IosElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatDurationMs(currentPosMs.toLong()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IosLabelPrimary,
                                )
                                Text(
                                    text = formatDurationMs(totalDurationMs.toLong()),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = IosLabelSecondary,
                                )
                            }
                        }
                    }
                }

                if (index < recordings.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 72.dp),
                        thickness = 0.5.dp,
                        color = IosDivider,
                    )
                }
            }
        }
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
