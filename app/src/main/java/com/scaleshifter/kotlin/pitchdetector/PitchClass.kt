package com.scaleshifter.kotlin.pitchdetector

/** Normalizes a semitone value to its pitch class in the range 0–11. */
internal fun pitchClass(value: Int): Int = ((value % 12) + 12) % 12
