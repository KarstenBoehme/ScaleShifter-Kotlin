package com.scaleshifter.kotlin

import com.scaleshifter.kotlin.models.CagedPattern
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.ChordType
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.models.GuitarString
import com.scaleshifter.kotlin.models.Note
import com.scaleshifter.kotlin.models.Scale
import com.scaleshifter.kotlin.models.Tuning
import com.scaleshifter.kotlin.models.isChordToneOutsideScale
import com.scaleshifter.kotlin.models.isDimmed
import com.scaleshifter.kotlin.models.isVisible
import com.scaleshifter.kotlin.pitchdetector.PitchDetector
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/**
 * Unit tests for scale membership, fretboard calculations, tuning, and
 * pitch detection.
 */
class MusicTest {
    private val standard = Tuning(
        1,
        "Standard",
        listOf(Note.E, Note.B, Note.G, Note.D, Note.A, Note.E),
        true
    )
    private val major = Scale(6, "Major Pentatonic", "22323")

    @Test fun chordTypesContainExpectedNotesAndWrapAcrossOctaves() {
        val expected = mapOf(
            ChordType.MAJOR to setOf(Note.C, Note.E, Note.G),
            ChordType.MINOR to setOf(Note.C, Note.DSHARP, Note.G),
            ChordType.MAJOR_7 to setOf(Note.C, Note.E, Note.G, Note.B),
            ChordType.MINOR_7 to setOf(Note.C, Note.DSHARP, Note.G, Note.ASHARP),
            ChordType.DIMINISHED to setOf(Note.C, Note.DSHARP, Note.FSHARP),
            ChordType.DIMINISHED_7 to setOf(Note.C, Note.DSHARP, Note.FSHARP, Note.A),
            ChordType.HALF_DIMINISHED_7 to setOf(Note.C, Note.DSHARP, Note.FSHARP, Note.ASHARP),
            ChordType.AUGMENTED to setOf(Note.C, Note.E, Note.GSHARP)
        )
        expected.forEach { (type, notes) ->
            assertEquals(notes, Chord(Note.C, type).notes())
            assertEquals(
                notes.map { it.transpose(11) }.toSet(),
                Chord(Note.B, type).notes()
            )
        }
        assertEquals("m3", FretBoard.interval(Note.B, Note.D))
    }

    @Test fun chordViewRespectsNoteDisplayForNonChordNotes() {
        val board = FretBoard(standard, major, Note.C)
        val chordNotes = Chord(Note.C, ChordType.MINOR).notes()
        val chordOutsideScale = board.position(GuitarString.LOW_E, 11)
        val scaleOutsideChord = board.position(GuitarString.LOW_E, 0)
        val outsideBoth = board.position(GuitarString.LOW_E, 1)

        assertEquals(Note.DSHARP, chordOutsideScale.note)
        assertTrue(chordOutsideScale.isVisible("SCALE", true, chordNotes))
        assertTrue(scaleOutsideChord.isVisible("SCALE", true, chordNotes))
        assertFalse(outsideBoth.isVisible("SCALE", true, chordNotes))
        assertTrue(outsideBoth.isVisible("ALL", true, chordNotes))
        assertTrue(chordOutsideScale.isVisible("NONE", true, chordNotes))
        assertFalse(scaleOutsideChord.isVisible("NONE", true, chordNotes))
        assertFalse(chordOutsideScale.isVisible("SCALE", false, chordNotes))
        assertTrue(outsideBoth.isVisible("ALL", false, chordNotes))
        assertFalse(chordOutsideScale.isVisible("SCALE", true, null))
    }

    @Test fun chordTonesOutsideScaleAreBordered() {
        val board = FretBoard(standard, major, Note.C)
        val chordNotes = Chord(Note.C, ChordType.MINOR).notes()
        val chordOutsideScale = board.position(GuitarString.LOW_E, 11)
        val chordInsideScale = board.position(GuitarString.LOW_E, 8)

        assertTrue(chordOutsideScale.isChordToneOutsideScale(true, chordNotes))
        assertFalse(chordOutsideScale.isChordToneOutsideScale(false, chordNotes))
        assertFalse(chordInsideScale.isChordToneOutsideScale(true, chordNotes))
        assertFalse(chordInsideScale.isChordToneOutsideScale(true, null))
    }

    @Test fun allNotesDimsNotesOutsideTheScale() {
        val board = FretBoard(standard, major, Note.C)
        val scaleNote = board.position(GuitarString.LOW_E, 0)
        val outsideScale = board.position(GuitarString.LOW_E, 1)

        assertFalse(scaleNote.isDimmed("ALL", true, null))
        assertTrue(outsideScale.isDimmed("ALL", true, null))
        assertFalse(outsideScale.isDimmed("SCALE", true, null))
    }

    @Test fun cagedPatternsUseRootRelativePositionsAndRepeatAtTheOctave() {
        val board = FretBoard(standard, major, Note.C)

        assertTrue(board.isInPattern(12, CagedPattern.C))
        assertFalse(board.isInPattern(8, CagedPattern.C))
        assertTrue(board.isInPattern(3, CagedPattern.A))
        assertTrue(board.isInPattern(5, CagedPattern.G))
        assertTrue(board.isInPattern(8, CagedPattern.E))
        assertTrue(board.isInPattern(10, CagedPattern.D))
        assertTrue(board.isInPattern(20, CagedPattern.E))
    }

    /**
     * Confirms that scale construction wraps correctly across the chromatic
     * octave boundary.
     */
    @Test fun scaleNotesWrapAroundTheOctave() {
        assertEquals(
            setOf(Note.C, Note.D, Note.E, Note.G, Note.A),
            major.notes(Note.C)
        )
        assertEquals(
            setOf(
                Note.B,
                Note.CSHARP,
                Note.DSHARP,
                Note.FSHARP,
                Note.GSHARP
            ),
            major.notes(Note.B)
        )
    }

    /**
     * Checks note names, octaves, root identification, and intervals in
     * standard tuning.
     */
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

    /**
     * Verifies fretboard offsets and octave calculations after tuning
     * changes.
     */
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

    /**
     * Checks pitch estimates for synthetic tones and confirms silence is not
     * detected as a note.
     */
    @Test fun pitchDetectionFindsSyntheticGuitarNoteAndSilence() {
        val rate = 44100
        listOf(41.2, 82.4, 110.0, 440.0, 1300.0).forEach { expected ->
            val samples = ShortArray(4096) {
                (
                    2000 *
                        sin(2 * PI * expected * it / rate)
                    ).toInt().toShort()
            }
            assertEquals(
                expected,
                PitchDetector.frequency(samples, rate),
                expected * 0.02
            )
        }
        assertEquals(0.0, PitchDetector.frequency(ShortArray(4096), rate), 0.0)
    }

    @Test fun pitchReadingReportsNoteAndCentDeviation() {
        val inTune = PitchDetector.reading(440.0)
        assertEquals("A", inTune?.note)
        assertEquals(4, inTune?.octave)
        assertEquals(0, inTune?.cents)

        val sharp = PitchDetector.reading(440.0 * Math.pow(2.0, 10.0 / 1200.0))
        assertEquals(10, sharp?.cents)
        assertEquals(null, PitchDetector.reading(0.0))
    }
}

