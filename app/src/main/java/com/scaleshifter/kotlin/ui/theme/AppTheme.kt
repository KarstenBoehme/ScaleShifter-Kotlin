package com.scaleshifter.kotlin.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

@Composable
internal fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Mint,
            onPrimary = Canvas,
            background = Canvas,
            surface = Surface,
            onSurface = TextPrimary,
            onBackground = TextPrimary,
            tertiary = Coral
        ),
        content = content
    )
}
