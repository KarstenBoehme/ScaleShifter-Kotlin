package com.scaleshifter.kotlin

/** Note and scale information for one string and fret position. */
data class Position(
    val note: Note,
    val octave: Int,
    val scaleNote: Boolean,
    val root: Boolean,
    val interval: String
)
