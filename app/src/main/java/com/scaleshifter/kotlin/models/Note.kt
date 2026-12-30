package com.scaleshifter.kotlin.models

import com.scaleshifter.kotlin.pitchdetector.pitchClass
import java.util.Locale

/** The twelve chromatic pitch classes, ordered by ascending semitone. */
enum class Note {
    C, CSHARP, D, DSHARP, E, F, FSHARP, G, GSHARP, A, ASHARP, B;

    /**
     * Returns the note [semitones] away, wrapping around the chromatic
     * scale.
     */
    fun transpose(semitones: Int): Note =
        entries[pitchClass(ordinal + semitones)]

    /**
     * Returns the note name using sharp notation by default or flat notation
     * when requested.
     */
    fun display(flat: Boolean = false): String {
        val sharpNames = listOf(
            "C", "C♯", "D", "D♯", "E", "F", "F♯",
            "G", "G♯", "A", "A♯", "B"
        )
        val flatNames = listOf(
            "C", "D♭", "D", "E♭", "E", "F", "G♭",
            "G", "A♭", "A", "B♭", "B"
        )
        return (if (flat) flatNames else sharpNames)[ordinal]
    }
    /**
     * Returns the locale-independent lowercase name used to locate audio
     * assets.
     */
    fun assetName(): String = name.lowercase(Locale.ROOT)
}
