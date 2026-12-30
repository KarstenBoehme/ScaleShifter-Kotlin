package com.scaleshifter.kotlin.ui.fretboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.models.CagedPattern
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.GuitarString
import com.scaleshifter.kotlin.models.Note
import com.scaleshifter.kotlin.NotePlayer
import com.scaleshifter.kotlin.models.isChordToneOutsideScale
import com.scaleshifter.kotlin.models.isDimmed
import com.scaleshifter.kotlin.models.isVisible
import com.scaleshifter.kotlin.ui.theme.Border
import com.scaleshifter.kotlin.ui.theme.Canvas
import com.scaleshifter.kotlin.ui.theme.Coral
import com.scaleshifter.kotlin.ui.theme.DarkMint
import com.scaleshifter.kotlin.ui.theme.Mint
import com.scaleshifter.kotlin.ui.theme.Raised
import com.scaleshifter.kotlin.ui.theme.TextMuted
import com.scaleshifter.kotlin.ui.theme.TextPrimary

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FretCell(
    board: FretBoard,
    player: NotePlayer,
    string: GuitarString,
    fret: Int,
    cellWidth: Dp,
    displayMode: String,
    notation: String,
    flat: Boolean,
    selectedChord: Chord?,
    chordNotes: Set<Note>?,
    cagedPattern: CagedPattern?,
    onChordChoice: (Note) -> Unit
) {
    val position = board.position(string, fret)
    val active = fret >= board.capo
    val visible = position.isVisible(displayMode, active, chordNotes)
    val text =
        if (!visible) {
            ""
        } else if (notation == "INTERVAL") {
            if (selectedChord != null) {
                FretBoard.interval(selectedChord.root, position.note)
            } else {
                position.interval
            }
        } else {
            position.note.display(flat)
        }
    val description =
        "${string.name}, " +
            "${if (fret == 0) "open string" else "fret $fret"}, " +
            position.note.display(flat)
    val playable = selectedChord != null && active ||
        displayMode == "ALL" || position.scaleNote && active
    val modifier = Modifier.width(cellWidth).fillMaxHeight()
        .background(
            if (fret == board.capo && fret > 0) {
                Raised
            } else {
                Color.Transparent
            }
        )
        .drawBehind {
            drawLine(
                Border,
                Offset(0f, size.height / 2),
                Offset(size.width, size.height / 2),
                1.dp.toPx()
            )
            drawLine(
                Border,
                Offset(size.width, 0f),
                Offset(size.width, size.height),
                if (fret == 0) 5.dp.toPx() else 1.dp.toPx()
            )
            val markedFret = fret in listOf(3, 5, 7, 9, 12, 15, 17, 19, 21)
            val doubleMarker = fret == 12 || fret == 24
            val markerString =
                if (doubleMarker) {
                    string == GuitarString.B || string == GuitarString.D
                } else {
                    string == GuitarString.G
                }
            if (markedFret && markerString) {
                drawCircle(
                    color = TextMuted,
                    radius = 4.dp.toPx(),
                    center = Offset(size.width / 2, size.height)
                )
            }
        }
        .semantics { contentDescription = description }
        .combinedClickable(
            onClick = { if (playable) player.play(position) },
            onLongClickLabel = "Choose chord",
            onLongClick = { onChordChoice(position.note) }
        )
    Box(modifier, contentAlignment = Alignment.Center) {
        if (visible) {
            val marker = minOf(38.dp, cellWidth - 2.dp)
            val color = when {
                selectedChord != null && active &&
                    position.note == selectedChord.root -> Coral
                selectedChord != null && active &&
                    position.note in chordNotes.orEmpty() -> Mint
                selectedChord != null -> Raised
                active && position.root -> Coral
                active && position.scaleNote -> Mint
                else -> Raised
            }
            Box(
                // Keep the marker square even when the fret cell is shorter.
                Modifier.sizeIn(maxWidth = marker, maxHeight = marker)
                    .aspectRatio(1f)
                    .alpha(
                        if (
                            position.isDimmed(
                                displayMode,
                                active,
                                if (selectedChord != null) chordNotes else null
                            ) ||
                            cagedPattern?.let {
                                !board.isInPattern(fret, it)
                            } == true
                        ) 0.6f else 1f
                    )
                    .clip(CircleShape)
                    .background(color)
                    .then(
                        if (position.isChordToneOutsideScale(
                                active,
                                if (selectedChord != null) chordNotes else null
                            )
                        ) {
                            Modifier.border(2.dp, DarkMint, CircleShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text,
                    color = if (color == Raised) TextPrimary else Canvas,
                    fontSize = minOf(13.sp.value, marker.value * 0.45f).sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
