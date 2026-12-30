package com.scaleshifter.kotlin.models

/**
 * A six-string tuning, including its catalog identity and whether it is
 * protected.
 */
data class Tuning(
    val id: Long,
    val description: String,
    val notes: List<Note>,
    val locked: Boolean
) {
    init { require(notes.size == GuitarString.entries.size) }
    /** Formats the tuning from low string to high string. */
    fun display(flat: Boolean = false) =
        notes.asReversed().joinToString("") { it.display(flat) }
}
