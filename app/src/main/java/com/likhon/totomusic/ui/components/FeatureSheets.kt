package com.likhon.totomusic.ui.components

import android.content.Context
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.likhon.totomusic.data.FeatureLogic
import com.likhon.totomusic.data.Song
import com.likhon.totomusic.data.db.BookmarkEntity
import com.likhon.totomusic.ui.tr
import kotlinx.coroutines.delay

// ---------------------------------------------------------------------------
// Drag reorder (queue / playlist / favourites)
// ---------------------------------------------------------------------------

/**
 * Long-press drag reorder state for a LazyColumn of uniform rows.
 * [onMove] is called live as the dragged row crosses neighbours, so the
 * list the user sees is always the real order; [onDrop] fires once at the
 * end (persist there). Row height is approximate ([itemHeightDp]) — rows
 * in this app are all ~72dp SongRows.
 */
class DragReorderState(
    private val onMove: (from: Int, to: Int) -> Unit,
    private val onDrop: () -> Unit
) {
    var draggingIndex by mutableIntStateOf(-1)
        private set
    var dragOffsetPx by mutableFloatStateOf(0f)
        private set

    fun offsetFor(index: Int): Float =
        if (index == draggingIndex) dragOffsetPx else 0f

    fun isDragging(index: Int): Boolean = index == draggingIndex

    internal fun onDragStart(index: Int) {
        draggingIndex = index
        dragOffsetPx = 0f
    }

    internal fun onDrag(deltaPx: Float, itemHeightPx: Float, itemCount: Int) {
        if (draggingIndex < 0 || itemHeightPx <= 0f) return
        dragOffsetPx += deltaPx
        val shift = (dragOffsetPx / itemHeightPx).toInt()
        if (shift != 0) {
            val target = (draggingIndex + shift).coerceIn(0, itemCount - 1)
            if (target != draggingIndex) {
                onMove(draggingIndex, target)
                dragOffsetPx -= (target - draggingIndex) * itemHeightPx
                draggingIndex = target
            }
        }
    }

    internal fun onDragEnd() {
        if (draggingIndex >= 0) onDrop()
        draggingIndex = -1
        dragOffsetPx = 0f
    }
}

@Composable
fun rememberDragReorderState(
    onMove: (from: Int, to: Int) -> Unit,
    onDrop: () -> Unit = {}
): DragReorderState {
    // Callers pass lambdas capturing the current list, so the lambda
    // instance changes on every move. Keying remember() on them recreated
    // the state mid-drag (draggingIndex reset to -1, drop never persisted).
    // Keep one state and always invoke the latest lambdas.
    val latestMove by rememberUpdatedState(onMove)
    val latestDrop by rememberUpdatedState(onDrop)
    return remember {
        DragReorderState(
            onMove = { from, to -> latestMove(from, to) },
            onDrop = { latestDrop() }
        )
    }
}

/** Drag handle icon; long-press and drag vertically to reorder. */
@Composable
fun DragHandleIcon(
    state: DragReorderState,
    index: Int,
    itemCount: Int,
    itemHeightDp: Float = 72f,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val density = LocalDensity.current
    val itemHeightPx = with(density) { itemHeightDp.dp.toPx() }
    // The row's index changes while it is being dragged; keying
    // pointerInput on it restarted the gesture detector mid-drag and
    // cancelled the drag after the first step. Read the latest values
    // instead and keep one detector for the handle's lifetime.
    val latestIndex by rememberUpdatedState(index)
    val latestCount by rememberUpdatedState(itemCount)
    Box(
        modifier = Modifier
            .size(40.dp)
            .pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { state.onDragStart(latestIndex) },
                    onDragEnd = { state.onDragEnd() },
                    onDragCancel = { state.onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        state.onDrag(dragAmount.y, itemHeightPx, latestCount)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Filled.DragHandle,
            contentDescription = tr("Drag to reorder"),
            tint = tint
        )
    }
}

/** Applies the live drag offset + lift to a row being dragged. */
fun Modifier.dragReorderRow(state: DragReorderState, index: Int): Modifier =
    this.graphicsLayer {
        translationY = state.offsetFor(index)
        if (state.isDragging(index)) {
            scaleX = 1.02f
            scaleY = 1.02f
            shadowElevation = 12f
        }
    }

// ---------------------------------------------------------------------------
// Bookmarks sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksSheet(
    song: Song,
    bookmarks: List<BookmarkEntity>,
    currentPositionMs: Long,
    onDismiss: () -> Unit,
    onAdd: (positionMs: Long, note: String) -> Unit,
    onJump: (BookmarkEntity) -> Unit,
    onDelete: (BookmarkEntity) -> Unit
) {
    var note by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Bookmark, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("Bookmarks"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        song.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(tr("Note (optional)")) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(10.dp))
                Button(onClick = {
                    onAdd(currentPositionMs, note)
                    note = ""
                }) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(formatDuration(currentPositionMs))
                }
            }
            Text(
                tr("Pin this moment, then tap a bookmark any time to jump back to it. Great for long lectures and podcasts."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 10.dp)
            )
            if (bookmarks.isEmpty()) {
                Text(
                    tr("No bookmarks in this song yet."),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                    items(bookmarks, key = { it.id }) { bookmark ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onJump(bookmark); onDismiss() }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.PlayArrow,
                                    contentDescription = tr("Jump to bookmark"),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    formatDuration(bookmark.positionMs),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                if (bookmark.note.isNotBlank()) {
                                    Text(
                                        bookmark.note,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                            IconButton(onClick = { onDelete(bookmark) }) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = tr("Delete bookmark"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// A–B loop sheet
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbLoopSheet(
    positionMs: Long,
    durationMs: Long,
    loopStartMs: Long,
    loopEndMs: Long,
    loopEnabled: Boolean,
    onDismiss: () -> Unit,
    onSetLoop: (startMs: Long, endMs: Long, enabled: Boolean) -> Unit,
    onSetEnabled: (Boolean) -> Unit,
    onClear: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val duration = durationMs.coerceAtLeast(1L)
    var start by remember(loopStartMs, durationMs) {
        mutableFloatStateOf(
            if (loopStartMs >= 0L) loopStartMs.toFloat() else positionMs.toFloat()
        )
    }
    var end by remember(loopEndMs, durationMs) {
        mutableFloatStateOf(
            if (loopEndMs > 0L) loopEndMs.toFloat()
            else (positionMs + 15_000L).coerceAtMost(duration).toFloat()
        )
    }
    val normalized = FeatureLogic.normalizeAbLoop(start.toLong(), end.toLong(), duration)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.Repeat,
                    contentDescription = null,
                    tint = if (loopEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        tr("A–B loop"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (loopEnabled) tr("Looping now — this part repeats")
                        else tr("Repeat one part of this song"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = loopEnabled,
                    onCheckedChange = { on ->
                        if (on && normalized != null) {
                            onSetLoop(normalized.first, normalized.second, true)
                        } else {
                            onSetEnabled(on)
                        }
                    },
                    enabled = normalized != null
                )
            }
            Spacer(Modifier.height(18.dp))
            // Seek line with the loop region: drag either end, no need to
            // play the song first.
            RangeSlider(
                value = start.coerceIn(0f, duration.toFloat())..
                    end.coerceIn(0f, duration.toFloat()),
                onValueChange = { range ->
                    start = range.start
                    end = range.endInclusive
                },
                onValueChangeFinished = {
                    normalized?.let { onSetLoop(it.first, it.second, loopEnabled) }
                },
                valueRange = 0f..duration.toFloat()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "A  ${formatDuration(start.toLong())}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    tr("Now") + "  ${formatDuration(positionMs)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "B  ${formatDuration(end.toLong())}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = false,
                    onClick = {
                        start = positionMs.toFloat()
                        FeatureLogic.normalizeAbLoop(start.toLong(), end.toLong(), duration)
                            ?.let { onSetLoop(it.first, it.second, loopEnabled) }
                    },
                    label = { Text(tr("Set A here")) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = false,
                    onClick = {
                        end = positionMs.toFloat()
                        FeatureLogic.normalizeAbLoop(start.toLong(), end.toLong(), duration)
                            ?.let { onSetLoop(it.first, it.second, loopEnabled) }
                    },
                    label = { Text(tr("Set B here")) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = false,
                    onClick = { normalized?.let { onSeek(it.first) } },
                    label = { Text(tr("Go to A")) },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        normalized?.let { onSetLoop(it.first, it.second, true) }
                        onDismiss()
                    },
                    enabled = normalized != null,
                    modifier = Modifier.weight(1f)
                ) { Text(tr("Start loop")) }
                OutlinedButton(
                    onClick = { onClear(); onDismiss() },
                    modifier = Modifier.weight(1f)
                ) { Text(tr("Clear loop")) }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Volume panel (system media volume)
// ---------------------------------------------------------------------------

@Composable
fun VolumePanel(
    fg: Color,
    fgMuted: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audio = remember {
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var volume by remember {
        mutableIntStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC))
    }
    // Keep in sync when hardware buttons change the volume.
    LaunchedEffect(Unit) {
        while (true) {
            delay(600L)
            val now = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
            if (now != volume) volume = now
        }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Icon(
            Icons.Filled.VolumeDown,
            contentDescription = tr("Volume down"),
            tint = fgMuted,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    audio.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER, 0
                    )
                    volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                }
                .padding(6.dp)
        )
        Slider(
            value = volume.toFloat(),
            onValueChange = { value ->
                volume = value.toInt()
                audio.setStreamVolume(AudioManager.STREAM_MUSIC, volume, 0)
            },
            valueRange = 0f..maxVolume.toFloat(),
            steps = (maxVolume - 1).coerceAtLeast(0),
            modifier = Modifier.weight(1f)
        )
        Icon(
            Icons.Filled.VolumeUp,
            contentDescription = tr("Volume up"),
            tint = fgMuted,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    audio.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE, 0
                    )
                    volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
                }
                .padding(6.dp)
        )
        Text(
            "${if (maxVolume > 0) volume * 100 / maxVolume else 0}%",
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            modifier = Modifier.width(44.dp)
        )
    }
}
