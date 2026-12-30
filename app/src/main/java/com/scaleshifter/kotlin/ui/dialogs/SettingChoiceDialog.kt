package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.runtime.Composable

@Composable
internal fun SettingChoiceDialog(
    setting: Int,
    close: () -> Unit,
    changeDisplayMode: (String) -> Unit,
    changeNotation: (String) -> Unit,
    refresh: () -> Unit
) {
    val choices = if (setting == 0) {
        listOf("ALL", "SCALE", "NONE")
    } else {
        listOf("SHARP", "FLAT", "INTERVAL")
    }
    ListDialog(
        if (setting == 0) "Note display" else "Notation",
        choices.map(::settingLabel),
        close
    ) { index ->
        if (setting == 0) changeDisplayMode(choices[index])
        else changeNotation(choices[index])
        close()
        refresh()
    }
}
