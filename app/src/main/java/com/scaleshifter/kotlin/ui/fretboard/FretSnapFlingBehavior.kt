package com.scaleshifter.kotlin.ui.fretboard

import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.calculateTargetValue
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import kotlin.math.roundToInt

internal class FretSnapFlingBehavior(
    private val scrollState: ScrollState,
    private val stepSizePx: Float,
    private val decay: DecayAnimationSpec<Float>
) : FlingBehavior {
    override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
        val start = scrollState.value.toFloat()
        val maxAlignedOffset = (scrollState.maxValue / stepSizePx).toInt() * stepSizePx
        val projectedOffset = decay.calculateTargetValue(start, initialVelocity)
        val target = (projectedOffset / stepSizePx).roundToInt() * stepSizePx
        val boundedTarget = target.coerceIn(0f, maxAlignedOffset)
        var previousValue = start

        animate(
            initialValue = start,
            targetValue = boundedTarget,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
        ) { value, _ ->
            previousValue += scrollBy(value - previousValue)
        }
        return 0f
    }
}
