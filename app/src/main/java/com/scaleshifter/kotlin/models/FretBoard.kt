package com.scaleshifter.kotlin.models

import com.scaleshifter.kotlin.pitchdetector.pitchClass

/**
 * Computes notes and scale membership across a fretboard for a tuning,
 * scale, root, and capo.
 */
class FretBoard(
    var tuning: Tuning,
    var scale: Scale,
    var root: Note,
    var capo: Int = 0
) {
    companion object {
        const val FRET_COUNT = 24
        private val intervals = listOf(
            "P1", "m2", "M2", "m3", "M3", "P4", "TT",
            "P5", "m6", "M6", "m7", "M7"
        )

        fun interval(root: Note, note: Note): String =
            intervals[pitchClass(note.ordinal - root.ordinal)]
    }

    /** Returns the semitone offset of [string] from standard tuning. */
    fun offset(string: GuitarString): Int {
        val distance = pitchClass(
            tuning.notes[string.ordinal].ordinal - string.standard.ordinal
        )
        return if (distance <= 3) distance else distance - 12
    }

    /**
     * Shifts [string]'s tuning pitch by [semitones] and stores the updated
     * tuning.
     */
    fun tune(string: GuitarString, semitones: Int) {
        val updated = tuning.notes.toMutableList()
        updated[string.ordinal] = updated[string.ordinal].transpose(semitones)
        tuning = tuning.copy(notes = updated)
    }

    /**
     * Calculates note, octave, scale membership, root status, and interval
     * at [fret].
     */
    fun position(string: GuitarString, fret: Int): Position {
        require(fret in 0 until FRET_COUNT)
        val midi = string.standardMidi + offset(string) + fret
        val note = tuning.notes[string.ordinal].transpose(fret)
        return Position(
            note,
            midi / 12 - 1,
            note in scale.notes(root),
            note == root,
            interval(root, note)
        )
    }

    /** Returns whether [fret] belongs to the selected CAGED position. */
    fun isInPattern(fret: Int, pattern: CagedPattern): Boolean {
        require(fret in 0 until FRET_COUNT)
        val lowERootFret = (0..11).first {
            position(GuitarString.LOW_E, it).note == root
        }
        return pattern.contains(fret, lowERootFret)
    }
}

/** Five neighboring fretboard positions in the CAGED system. */
enum class CagedPattern(private val fretOffset: Int) {
    C(4),
    A(-5),
    G(-3),
    E(0),
    D(2);

    internal fun contains(fret: Int, lowERootFret: Int): Boolean =
        (-2..2).any { octave ->
            val patternRoot = lowERootFret + fretOffset + octave * 12
            fret in (patternRoot - 1)..(patternRoot + 3)
        }
}
