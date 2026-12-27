package com.scaleshifter.kotlin

import java.util.Locale

internal fun pitchClass(value: Int): Int = ((value % 12) + 12) % 12

enum class Note {
    C, CSHARP, D, DSHARP, E, F, FSHARP, G, GSHARP, A, ASHARP, B;

    fun transpose(semitones: Int): Note = entries[pitchClass(ordinal + semitones)]
    fun display(flat: Boolean = false): String {
        val sharpNames = listOf("C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B")
        val flatNames = listOf("C", "D♭", "D", "E♭", "E", "F", "G♭", "G", "A♭", "A", "B♭", "B")
        return (if (flat) flatNames else sharpNames)[ordinal]
    }
    fun assetName(): String = name.lowercase(Locale.ROOT)
}

data class Scale(val id: Int, val name: String, val steps: String) {
    fun notes(root: Note): Set<Note> {
        var offset = 0
        return buildSet {
            steps.forEach { step ->
                require(step in '1'..'9') { "Invalid scale steps: $steps" }
                add(root.transpose(offset))
                offset += step.digitToInt()
            }
        }
    }
}

// Strings are ordered as in the original app: high E to low E.
enum class GuitarString(val standard: Note, val standardMidi: Int) {
    HIGH_E(Note.E, 64), B(Note.B, 59), G(Note.G, 55), D(Note.D, 50), A(Note.A, 45), LOW_E(Note.E, 40)
}

data class Tuning(val id: Long, val description: String, val notes: List<Note>, val locked: Boolean) {
    init { require(notes.size == GuitarString.entries.size) }
    fun display(flat: Boolean = false) = notes.asReversed().joinToString("") { it.display(flat) }
}

data class Position(val note: Note, val octave: Int, val scaleNote: Boolean, val root: Boolean, val interval: String)

class FretBoard(var tuning: Tuning, var scale: Scale, var root: Note, var capo: Int = 0) {
    companion object {
        const val FRET_COUNT = 24
        private val intervals = listOf("P1", "m2", "M2", "m3", "M3", "P4", "TT", "P5", "m6", "M6", "m7", "M7")
    }

    fun offset(string: GuitarString): Int {
        val distance = pitchClass(tuning.notes[string.ordinal].ordinal - string.standard.ordinal)
        return if (distance <= 3) distance else distance - 12
    }

    fun tune(string: GuitarString, semitones: Int) {
        val updated = tuning.notes.toMutableList()
        updated[string.ordinal] = updated[string.ordinal].transpose(semitones)
        tuning = tuning.copy(notes = updated)
    }

    fun position(string: GuitarString, fret: Int): Position {
        require(fret in 0 until FRET_COUNT)
        val midi = string.standardMidi + offset(string) + fret
        val note = tuning.notes[string.ordinal].transpose(fret)
        return Position(note, midi / 12 - 1, note in scale.notes(root), note == root,
            intervals[pitchClass(note.ordinal - root.ordinal)])
    }
}

