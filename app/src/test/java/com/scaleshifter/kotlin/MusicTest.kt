package com.scaleshifter.kotlin

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class MusicTest {
    private val standard = Tuning(1, "Standard", listOf(Note.E, Note.B, Note.G, Note.D, Note.A, Note.E), true)
    private val major = Scale(6, "Major Pentatonic", "22323")

    @Test fun scaleNotesWrapAroundTheOctave() {
        assertEquals(setOf(Note.C, Note.D, Note.E, Note.G, Note.A), major.notes(Note.C))
        assertEquals(setOf(Note.B, Note.CSHARP, Note.DSHARP, Note.FSHARP, Note.GSHARP), major.notes(Note.B))
    }

    @Test fun standardFretsHaveCorrectNotesAndOctaves() {
        val board = FretBoard(standard, major, Note.C)
        assertEquals(Note.E, board.position(GuitarString.LOW_E, 0).note)
        assertEquals(2, board.position(GuitarString.LOW_E, 0).octave)
        assertEquals(4, board.position(GuitarString.HIGH_E, 0).octave)
        assertEquals(Note.C, board.position(GuitarString.LOW_E, 8).note)
        assertTrue(board.position(GuitarString.LOW_E, 8).root)
        assertEquals("P1", board.position(GuitarString.LOW_E, 8).interval)
        assertEquals(3, board.position(GuitarString.LOW_E, 12).octave)
    }

    @Test fun tuningRespectsOriginalOffsetRange() {
        val board = FretBoard(standard, major, Note.C)
        board.tune(GuitarString.LOW_E, -2)
        assertEquals(-2, board.offset(GuitarString.LOW_E))
        assertEquals(Note.D, board.position(GuitarString.LOW_E, 0).note)
        assertEquals(2, board.position(GuitarString.LOW_E, 0).octave)
        board.tune(GuitarString.LOW_E, 6)
        assertEquals(-8, board.offset(GuitarString.LOW_E))
        assertEquals(1, board.position(GuitarString.LOW_E, 0).octave)
    }

    @Test fun pitchDetectionFindsSyntheticGuitarNoteAndSilence() {
        val rate = 44100
        listOf(41.2, 82.4, 110.0, 440.0, 1300.0).forEach { expected ->
            val samples = ShortArray(4096) { (2000 * sin(2 * PI * expected * it / rate)).toInt().toShort() }
            assertEquals(expected, PitchDetector.frequency(samples, rate), expected * 0.02)
        }
        assertEquals(0.0, PitchDetector.frequency(ShortArray(4096), rate), 0.0)
    }
}

