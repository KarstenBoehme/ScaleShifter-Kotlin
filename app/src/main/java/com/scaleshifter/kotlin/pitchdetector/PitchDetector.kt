package com.scaleshifter.kotlin.pitchdetector

import com.scaleshifter.kotlin.models.Note
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class PitchReading(
    val note: String,
    val octave: Int,
    val frequency: Double,
    val cents: Int
)

/** Estimates pitch from PCM samples using a difference function. */
object PitchDetector {
    /**
     * Returns the estimated frequency in hertz, or zero for silence or
     * unpitched input.
     */
    fun frequency(samples: ShortArray, sampleRate: Int): Double {
        if (samples.isEmpty()) return 0.0
        val rms = sqrt(samples.sumOf { it.toDouble() * it } / samples.size)
        if (rms < 60 || rms > 5600) return 0.0
        val minLag = (sampleRate / 1760).coerceAtLeast(2)
        val maxLag = (sampleRate / 40).coerceAtMost(samples.size / 2 - 1)
        if (maxLag <= minLag) return 0.0
        val difference = DoubleArray(maxLag + 1)
        for (lag in 1..maxLag) {
            var sum = 0.0
            for (i in 0 until samples.size / 2) {
                val delta = samples[i].toDouble() - samples[i + lag]
                sum += delta * delta
            }
            difference[lag] = sum
        }
        var running = 0.0
        for (lag in 1..maxLag) {
            running += difference[lag]
            difference[lag] =
                if (running == 0.0) {
                    1.0
                } else {
                    difference[lag] * lag / running
                }
        }
        var lag = minLag
        while (lag < maxLag) {
            if (difference[lag] < 0.15) {
                while (
                    lag + 1 <= maxLag &&
                        difference[lag + 1] < difference[lag]
                ) {
                    lag++
                }
                val left = difference[lag - 1]
                val mid = difference[lag]
                val right = difference[(lag + 1).coerceAtMost(maxLag)]
                val denominator = 2 * (2 * mid - left - right)
                val refined = if (denominator == 0.0) {
                    lag.toDouble()
                } else {
                    lag + (right - left) / denominator
                }
                return sampleRate / refined
            }
            lag++
        }
        return 0.0
    }

    /** Returns the nearest note and its deviation in cents, or null. */
    fun reading(frequency: Double): PitchReading? {
        if (frequency <= 0) return null
        val midi =
            (69 + 12 * ln(frequency / 440.0) / ln(2.0)).roundToInt()
        val reference = 440.0 * Math.pow(2.0, (midi - 69) / 12.0)
        val cents =
            (1200 * ln(frequency / reference) / ln(2.0)).roundToInt()
        val note = Note.entries[pitchClass(midi)].display()
        val octave = midi / 12 - 1
        return PitchReading(note, octave, frequency, cents)
    }

    /**
     * Formats a frequency as a note name, octave, frequency, and cent
     * deviation.
     */
    fun describe(frequency: Double): String {
        val reading = reading(frequency) ?: return "No note detected"
        return "${reading.note}${reading.octave}  ·  %.1f Hz  ·  %+d Cent"
            .format(reading.frequency, reading.cents)
    }
}
