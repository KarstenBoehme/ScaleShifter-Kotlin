package com.scaleshifter.kotlin.models

/** Note and scale information for one string and fret position. */
data class Position(
    val note: Note,
    val octave: Int,
    val scaleNote: Boolean,
    val root: Boolean,
    val interval: String
)

internal fun Position.isVisible(
    displayMode: String,
    active: Boolean,
    chordNotes: Set<Note>?
): Boolean =
    displayMode == "ALL" ||
        active && (chordNotes?.contains(note) == true ||
            displayMode == "SCALE" && scaleNote)

internal fun Position.isDimmed(
    displayMode: String,
    active: Boolean,
    chordNotes: Set<Note>?
): Boolean =
    if (chordNotes != null) {
        !active || note !in chordNotes
    } else {
        displayMode == "ALL" && !scaleNote
    }

internal fun Position.isChordToneOutsideScale(
    active: Boolean,
    chordNotes: Set<Note>?
): Boolean =
    active &&
        !scaleNote &&
        chordNotes?.contains(note) == true
