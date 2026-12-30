package com.scaleshifter.kotlin.ui.fretboard

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil

internal const val MIN_VISIBLE_FRETS = 4f
internal const val MAX_VISIBLE_FRETS = 14f

/** Whole-pixel fret width, rounded up so the last scroll step stays reachable. */
internal fun fretWidthPx(viewportPx: Int, visibleFrets: Float): Int =
    ceil(viewportPx / visibleFrets).toInt().coerceAtLeast(1)

/** Scroll offset that keeps the content below the fingers in place. */
internal fun zoomedOffset(
    offset: Float,
    previousFocusX: Float,
    focusX: Float,
    scale: Float,
    maxOffset: Float
): Float = ((offset + previousFocusX) * scale - focusX)
    .coerceIn(0f, maxOffset.coerceAtLeast(0f))

/**
 * Detects two-finger horizontal pinches. Events are consumed in the initial
 * pass so that a pinch neither scrolls nor clicks the content.
 */
internal fun Modifier.horizontalPinch(
    key: Any,
    onStart: () -> Unit,
    onPinch: (scale: Float, previousFocusX: Float, focusX: Float) -> Unit,
    onEnd: () -> Unit
): Modifier = pointerInput(key) {
    // Fingers stacked vertically give no meaningful horizontal scale.
    val minSpread = 12.dp.toPx()
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        var pinching = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = event.changes.filter { it.pressed && it.previousPressed }
            if (pressed.size >= 2) {
                if (!pinching) onStart()
                pinching = true
                val focus = pressed.map { it.position.x }.average().toFloat()
                val previousFocus =
                    pressed.map { it.previousPosition.x }.average().toFloat()
                val spread = pressed
                    .map { abs(it.position.x - focus) }.average().toFloat()
                val previousSpread = pressed
                    .map { abs(it.previousPosition.x - previousFocus) }
                    .average().toFloat()
                val scale =
                    if (spread > minSpread && previousSpread > minSpread) {
                        spread / previousSpread
                    } else {
                        1f
                    }
                onPinch(scale, previousFocus, focus)
            }
            if (pinching) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        if (pinching) onEnd()
    }
}
