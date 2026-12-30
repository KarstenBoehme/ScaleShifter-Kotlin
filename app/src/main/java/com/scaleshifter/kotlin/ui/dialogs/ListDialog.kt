package com.scaleshifter.kotlin.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scaleshifter.kotlin.ui.theme.TextPrimary

@Composable
internal fun ListDialog(
    title: String,
    items: List<String>,
    close: () -> Unit,
    closeLabel: String = "Cancel",
    neutral: (@Composable () -> Unit)? = null,
    onPick: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = close,
        title = { Text(title) },
        text = {
            LazyColumn {
                items(items.size) { index ->
                    Text(
                        items[index],
                        color = TextPrimary,
                        fontSize = 16.sp,
                        modifier = Modifier.fillMaxWidth()
                            .clickable { onPick(index) }
                            .padding(vertical = 12.dp)
                    )
                }
            }
        },
        confirmButton = { neutral?.invoke() },
        dismissButton = {
            TextButton(onClick = close) { Text(closeLabel) }
        }
    )
}
