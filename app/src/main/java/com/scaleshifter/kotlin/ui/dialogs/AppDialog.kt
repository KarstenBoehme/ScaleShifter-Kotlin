package com.scaleshifter.kotlin.ui.dialogs

import com.scaleshifter.kotlin.models.Note
import com.scaleshifter.kotlin.models.Tuning as GuitarTuning

sealed interface AppDialog {
    data object None : AppDialog
    data object Key : AppDialog
    data object Scale : AppDialog
    data object Tuning : AppDialog
    data object SaveTuning : AppDialog
    data object DeleteTuning : AppDialog
    data class ConfirmDelete(val tuning: GuitarTuning) : AppDialog
    data object Settings : AppDialog
    data class Choice(val setting: Int) : AppDialog
    data object Tuner : AppDialog
    data class ChordChoice(val root: Note) : AppDialog
}
