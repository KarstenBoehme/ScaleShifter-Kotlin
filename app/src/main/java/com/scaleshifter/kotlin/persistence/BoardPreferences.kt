package com.scaleshifter.kotlin.persistence

import android.content.Context
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.ChordType
import com.scaleshifter.kotlin.models.CagedPattern
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.ui.fretboard.MIN_VISIBLE_FRETS
import com.scaleshifter.kotlin.ui.fretboard.MAX_VISIBLE_FRETS
import com.scaleshifter.kotlin.models.Note
import kotlin.math.roundToInt

data class LoadedBoardSettings(
    val board: FretBoard,
    val displayMode: String,
    val notation: String,
    val cagedPattern: CagedPattern?,
    val leftHanded: Boolean,
    val visibleFrets: Float?,
    val chord: Chord?
)

/** Loads and persists the fretboard's user-selected settings. */
class BoardPreferences(context: Context) {
    private val preferences =
        context.getSharedPreferences("scale_shifter", Context.MODE_PRIVATE)

    fun load(catalog: Catalog): LoadedBoardSettings {
        val scales = catalog.scales()
        val tunings = catalog.tunings()
        val tuning =
            tunings.firstOrNull { it.id == preferences.getLong("tuning", 1) }
                ?: tunings.first()
        val savedNotes = preferences.getString("notes", null)
            ?.split(',')
            ?.mapNotNull { name ->
                Note.entries.firstOrNull { it.name == name }
            }
        val currentTuning =
            if (savedNotes?.size == 6) tuning.copy(notes = savedNotes)
            else tuning
        val scale = scales.firstOrNull {
            it.id == preferences.getInt("scale", 8)
        } ?: scales.first()
        val root = Note.entries.firstOrNull {
            it.name == preferences.getString("key", "C")
        } ?: Note.C
        val board = FretBoard(
            currentTuning,
            scale,
            root,
            preferences.getInt("capo", 0).coerceIn(0, 23)
        )
        val chordRoot = Note.entries.firstOrNull {
            it.name == preferences.getString("chord_root", null)
        }
        val chordType = ChordType.entries.firstOrNull {
            it.name == preferences.getString("chord_type", null)
        }
        return LoadedBoardSettings(
            board = board,
            displayMode = preferences.getString("display", "SCALE") ?: "SCALE",
            notation = preferences.getString("notation", "SHARP") ?: "SHARP",
            cagedPattern = preferences.getString("caged_pattern", null)
                ?.let { value ->
                    CagedPattern.entries.firstOrNull { it.name == value }
                },
            leftHanded = preferences.getBoolean("left", false),
            visibleFrets = preferences.getInt("visible_frets", 0)
                .takeIf { it > 0 }
                ?.toFloat()
                ?.coerceIn(MIN_VISIBLE_FRETS, MAX_VISIBLE_FRETS),
            chord = if (chordRoot != null && chordType != null) {
                Chord(chordRoot, chordType)
            } else {
                null
            }
        )
    }

    fun save(
        board: FretBoard,
        displayMode: String,
        notation: String,
        cagedPattern: CagedPattern?,
        leftHanded: Boolean,
        visibleFrets: Float?,
        chord: Chord?
    ) {
        preferences.edit()
            .putLong("tuning", board.tuning.id)
            .putString("notes", board.tuning.notes.joinToString(",") { it.name })
            .putInt("scale", board.scale.id)
            .putString("key", board.root.name)
            .putInt("capo", board.capo)
            .putString("display", displayMode)
            .putString("notation", notation)
            .putString("caged_pattern", cagedPattern?.name)
            .putBoolean("left", leftHanded)
            .putInt("visible_frets", visibleFrets?.roundToInt() ?: 0)
            .putString("chord_root", chord?.root?.name)
            .putString("chord_type", chord?.type?.name)
            .apply()
    }
}
