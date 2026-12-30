package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.runtime.Composable
import com.scaleshifter.kotlin.models.Chord
import com.scaleshifter.kotlin.models.FretBoard
import com.scaleshifter.kotlin.persistence.Catalog

@Composable
internal fun AppDialogs(
    dialog: AppDialog,
    onDialogChange: (AppDialog) -> Unit,
    catalog: Catalog,
    board: FretBoard,
    flat: Boolean,
    displayMode: String,
    notation: String,
    leftHanded: Boolean,
    chord: Chord?,
    version: Int,
    onDisplayModeChange: (String) -> Unit,
    onNotationChange: (String) -> Unit,
    onLeftHandedToggle: () -> Unit,
    onChordChange: (Chord?) -> Unit,
    refresh: () -> Unit
) {
    val close = { onDialogChange(AppDialog.None) }
    when (val activeDialog = dialog) {
        AppDialog.None -> Unit
        AppDialog.Key -> KeyDialog(board, flat, close, refresh)
        AppDialog.Scale -> ScaleDialog(catalog, board, close, refresh)
        AppDialog.Tuning -> TuningDialog(
            catalog = catalog,
            board = board,
            flat = flat,
            version = version,
            close = close,
            openSave = { onDialogChange(AppDialog.SaveTuning) },
            openDelete = { onDialogChange(AppDialog.DeleteTuning) },
            refresh = refresh
        )
        AppDialog.SaveTuning -> SaveTuningDialog(
            catalog = catalog,
            board = board,
            close = close,
            refresh = refresh
        )
        AppDialog.DeleteTuning -> DeleteTuningDialog(
            catalog = catalog,
            close = close,
            confirmDelete = { onDialogChange(AppDialog.ConfirmDelete(it)) }
        )
        is AppDialog.ConfirmDelete -> ConfirmDeleteTuningDialog(
            catalog = catalog,
            board = board,
            tuning = activeDialog.tuning,
            close = close,
            refresh = refresh
        )
        AppDialog.Settings -> SettingsDialog(
            board = board,
            displayMode = displayMode,
            notation = notation,
            leftHanded = leftHanded,
            close = close,
            openChoice = { onDialogChange(AppDialog.Choice(it)) },
            toggleLeftHanded = onLeftHandedToggle,
            refresh = refresh
        )
        is AppDialog.Choice -> SettingChoiceDialog(
            setting = activeDialog.setting,
            close = close,
            changeDisplayMode = onDisplayModeChange,
            changeNotation = onNotationChange,
            refresh = refresh
        )
        AppDialog.Tuner -> TunerDialog(close)
        is AppDialog.ChordChoice -> ChordChoiceDialog(
            root = activeDialog.root,
            flat = flat,
            close = close,
            applyChord = { onChordChange(it) },
            refresh = refresh
        )
    }
}
