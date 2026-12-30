package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.pitchdetector.GuitarTuner
import com.scaleshifter.kotlin.pitchdetector.PitchReading
import com.scaleshifter.kotlin.ui.theme.Coral
import com.scaleshifter.kotlin.ui.theme.Mint
import com.scaleshifter.kotlin.ui.theme.TextMuted
import com.scaleshifter.kotlin.ui.theme.TextPrimary

@Composable
internal fun TunerDialog(close: () -> Unit) {
    var reading by remember { mutableStateOf<PitchReading?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        val tuner = GuitarTuner { result, message ->
            reading = result
            error = message
        }.also { it.start() }
        onDispose { tuner.stop() }
    }
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Tuner") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) {
                TunerMeter(reading?.cents)
                val pitch = reading
                Text(
                    error ?: pitch?.let {
                        "${it.note}${it.octave}  ·  %.1f Hz  ·  %+d Cent"
                            .format(it.frequency, it.cents)
                    } ?: "Waiting for a note …",
                    fontSize = 17.sp,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
                Text(
                    when {
                        error != null -> "Microphone error"
                        pitch == null -> "Play a note"
                        pitch.cents in -5..5 -> "IN TUNE"
                        pitch.cents < 0 -> "TOO LOW"
                        else -> "TOO HIGH"
                    },
                    color = if (pitch != null && pitch.cents in -5..5) {
                        Mint
                    } else if (pitch == null) {
                        TextMuted
                    } else {
                        Coral
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        },
        confirmButton = { TextButton(onClick = close) { Text("Close") } }
    )
}

@Composable
private fun TunerMeter(cents: Int?) {
    val inTune = cents != null && cents in -5..5
    val needleColor = when {
        cents == null -> TextMuted
        inTune -> Mint
        else -> Coral
    }
    Canvas(
        Modifier.fillMaxWidth()
            .height(132.dp)
            .semantics {
                contentDescription = when (cents) {
                    null -> "Tuning meter waiting for a note"
                    in -5..5 -> "In tune, ${cents} cents"
                    else -> "${if (cents < 0) "Too low" else "Too high"}, " +
                            "${cents} cents"
                }
            }
    ) {
        val center = Offset(size.width / 2f, size.height * 0.9f)
        val radius = minOf(size.width / 2f - 18.dp.toPx(), size.height * 0.82f)
        val arc = Rect(
            center.x - radius,
            center.y - radius,
            center.x + radius,
            center.y + radius
        )
        drawArc(
            color = TextMuted.copy(alpha = 0.45f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(arc.left, arc.top),
            size = Size(arc.width, arc.height),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
        for (index in 0..10) {
            val angle = Math.toRadians(180.0 + index * 18.0)
            val outer = radius
            val inner = radius - if (index == 5) 14.dp.toPx() else 8.dp.toPx()
            drawLine(
                color = TextMuted,
                start = Offset(
                    center.x + kotlin.math.cos(angle).toFloat() * inner,
                    center.y + kotlin.math.sin(angle).toFloat() * inner
                ),
                end = Offset(
                    center.x + kotlin.math.cos(angle).toFloat() * outer,
                    center.y + kotlin.math.sin(angle).toFloat() * outer
                ),
                strokeWidth = if (index == 5) 2.dp.toPx() else 1.dp.toPx()
            )
        }
        val deviation = cents?.coerceIn(-50, 50)?.div(50f) ?: 0f
        val needleAngle = Math.toRadians(270.0 + deviation * 90.0)
        val needleLength = radius * 0.78f
        drawLine(
            color = needleColor,
            start = center,
            end = Offset(
                center.x + kotlin.math.cos(needleAngle).toFloat() * needleLength,
                center.y + kotlin.math.sin(needleAngle).toFloat() * needleLength
            ),
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(needleColor, radius = 6.dp.toPx(), center = center)
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("−50", color = TextMuted, fontSize = 11.sp)
        Text("0", color = TextMuted, fontSize = 11.sp)
        Text("+50", color = TextMuted, fontSize = 11.sp)
    }
}
