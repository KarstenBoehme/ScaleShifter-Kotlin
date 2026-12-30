package com.scaleshifter.kotlin.ui.dialogs

internal fun settingLabel(value: String) = when (value) {
    "ALL" -> "All notes"
    "SCALE" -> "Scale notes"
    "NONE" -> "No notes"
    "SHARP" -> "Sharps (♯)"
    "FLAT" -> "Flats (♭)"
    "INTERVAL" -> "Intervals"
    else -> value
}
