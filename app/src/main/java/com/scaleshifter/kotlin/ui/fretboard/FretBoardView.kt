package com.scaleshifter.kotlin.ui.fretboard

import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.models.CagedPattern
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.GuitarString
import com.scaleshifter.kotlin.models.Note
import com.scaleshifter.kotlin.NotePlayer
import com.scaleshifter.kotlin.ui.components.Pill
import com.scaleshifter.kotlin.ui.theme.Border
import com.scaleshifter.kotlin.ui.theme.Mint
import com.scaleshifter.kotlin.ui.theme.Surface
import com.scaleshifter.kotlin.ui.theme.TextMuted
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.roundToInt

@Composable
internal fun FretBoardView(
    modifier: Modifier,
    boardVersion: Int,
    board: FretBoard,
    player: NotePlayer,
    displayMode: String,
    notation: String,
    flat: Boolean,
    cagedPattern: CagedPattern?,
    leftHanded: Boolean,
    visibleFrets: Float?,
    chord: Chord?,
    onVisibleFretsChange: (Float?) -> Unit,
    onChordChoice: (Note) -> Unit,
    saveSettings: () -> Unit,
    refresh: () -> Unit
) {
    var tuningExpanded by rememberSaveable { mutableStateOf(false) }
    val fretScrollState = rememberScrollState()
    val splineDecay = rememberSplineBasedDecay<Float>()
    var pinchOffset by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(fretScrollState) {
        snapshotFlow { pinchOffset }.filterNotNull().collect {
            // The scroll range only matches the new width after layout.
            withFrameNanos {}
            // User priority replaces the fling of an aborted drag.
            fretScrollState.scroll(MutatePriority.UserInput) {
                scrollBy(it - fretScrollState.value)
            }
        }
    }
    val frets = if (leftHanded) (0..23).reversed().toList() else (0..23).toList()
    val markedFrets = listOf(3, 5, 7, 9, 12, 15, 17, 19, 21)
    val selectedChord = chord
    val chordNotes = selectedChord?.notes()
    Row(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Surface)
            .border(1.dp, Border, RoundedCornerShape(16.dp))
            .padding(8.dp)
    ) {
        if (!leftHanded) {
            StringTuningControls(
                tuningExpanded,
                board,
                flat,
                controlsOnRight = false,
                onToggle = { tuningExpanded = !tuningExpanded },
                refresh = refresh
            )
        }
        var viewportPx by remember { mutableIntStateOf(0) }
        Box(
            Modifier.weight(1f).fillMaxHeight()
                .onSizeChanged { viewportPx = it.width }
        ) {
            // Composing before the width is known would clamp the scroll.
            if (viewportPx == 0) return@Box
            val density = LocalDensity.current
            val shownFrets = visibleFrets
                ?: (viewportPx / with(density) { 52.dp.toPx() })
                    .roundToInt().toFloat()
                    .coerceIn(MIN_VISIBLE_FRETS, MAX_VISIBLE_FRETS)
            val cellPx = fretWidthPx(viewportPx, shownFrets)
            val cellWidth = with(density) { cellPx.toDp() }
            val fretFlingBehavior =
                remember(fretScrollState, cellPx, splineDecay) {
                    FretSnapFlingBehavior(
                        fretScrollState,
                        cellPx.toFloat(),
                        splineDecay
                    )
                }
            // These values are read directly by pointer callbacks during a gesture.
            var zoom = shownFrets
            var offset = 0f
            Column(
                Modifier.fillMaxSize()
                    .horizontalPinch(
                        key = viewportPx,
                        onStart = {
                            zoom = visibleFrets ?: shownFrets
                            offset = fretScrollState.value.toFloat()
                            pinchOffset = null
                        },
                        onPinch = { scale, previousFocusX, focusX ->
                            val oldCell = fretWidthPx(viewportPx, zoom)
                            zoom = (zoom / scale).coerceIn(
                                MIN_VISIBLE_FRETS, MAX_VISIBLE_FRETS
                            )
                            val newCell = fretWidthPx(viewportPx, zoom)
                            offset = zoomedOffset(
                                offset,
                                previousFocusX,
                                focusX,
                                newCell.toFloat() / oldCell,
                                (frets.size * newCell - viewportPx).toFloat()
                            )
                            onVisibleFretsChange(zoom)
                            pinchOffset = offset
                        },
                        onEnd = {
                            val oldCell = fretWidthPx(viewportPx, zoom)
                            zoom = zoom.roundToInt().toFloat()
                            val newCell = fretWidthPx(viewportPx, zoom)
                            val fretIndex = (offset / oldCell).roundToInt()
                                .coerceIn(0, frets.size - zoom.toInt())
                            onVisibleFretsChange(zoom)
                            pinchOffset = (fretIndex * newCell).toFloat()
                            saveSettings()
                        }
                    )
                    .horizontalScroll(
                        fretScrollState,
                        flingBehavior = fretFlingBehavior
                    )
            ) {
                Row(
                    Modifier.weight(0.67f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    frets.forEach { fret ->
                        Row(
                            Modifier.width(cellWidth),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (fret == 0) {
                                Pill(
                                    if (cellWidth < 36.dp) "0" else "Open",
                                    Modifier.width(cellWidth).fillMaxHeight()
                                        .padding(vertical = 2.dp),
                                    "Strum open strings"
                                ) {
                                    player.strum(board)
                                }
                            } else {
                                Text(
                                    fret.toString(),
                                    color = if (fret in markedFrets) Mint else TextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (fret in markedFrets) {
                                if (fret == 12) {
                                    Column(
                                        modifier = Modifier.padding(start = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            ":",
                                            color = Mint,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                } else {
                                    Text(
                                        "•",
                                        color = Mint,
                                        fontSize = 7.sp,
                                        modifier = Modifier.padding(start = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                GuitarString.entries.forEach { string ->
                    Row(
                        Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        frets.forEach { fret ->
                            key(boardVersion) {
                                FretCell(
                                    board = board,
                                    player = player,
                                    string = string,
                                    fret = fret,
                                    cellWidth = cellWidth,
                                    displayMode = displayMode,
                                    notation = notation,
                                    flat = flat,
                                    selectedChord = selectedChord,
                                    chordNotes = chordNotes,
                                    cagedPattern = cagedPattern,
                                    onChordChoice = onChordChoice
                                )
                            }
                        }
                    }
                }
            }
        }
        if (leftHanded) {
            StringTuningControls(
                tuningExpanded,
                board,
                flat,
                controlsOnRight = true,
                onToggle = { tuningExpanded = !tuningExpanded },
                refresh = refresh
            )
        }
    }
}
