package com.scaleshifter.kotlin.models

enum class ChordType(val label: String, private val intervals: List<Int>) {
    MAJOR("Major", listOf(0, 4, 7)),
    MAJOR_7("Major 7", listOf(0, 4, 7, 11)),

    M_7("7th", listOf(0, 4, 7, 10)),
    MINOR("Minor", listOf(0, 3, 7)),
    MINOR_7("Minor 7", listOf(0, 3, 7, 10)),
    DIMINISHED("Diminished", listOf(0, 3, 6)),
    HALF_DIMINISHED_7("Half Diminished 7", listOf(0, 3, 6, 10)),
    DIMINISHED_7("Diminished 7", listOf(0, 3, 6, 9)),
    AUGMENTED("Augmented", listOf(0, 4, 8));

    fun notes(root: Note): Set<Note> = intervals.mapTo(mutableSetOf()) {
        root.transpose(it)
    }
}

data class Chord(val root: Note, val type: ChordType) {
    fun notes(): Set<Note> = type.notes(root)
}
