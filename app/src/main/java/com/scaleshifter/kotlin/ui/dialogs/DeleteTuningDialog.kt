package com.scaleshifter.kotlin.ui.dialogs

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.scaleshifter.kotlin.models.Tuning
import com.scaleshifter.kotlin.persistence.Catalog

@Composable
internal fun DeleteTuningDialog(
    catalog: Catalog,
    close: () -> Unit,
    confirmDelete: (Tuning) -> Unit
) {
    val context = LocalContext.current
    val tunings = remember { catalog.tunings().filterNot { it.locked } }
    if (tunings.isEmpty()) {
        Toast.makeText(
            context,
            "No tunings available to delete",
            Toast.LENGTH_SHORT
        ).show()
        close()
    } else {
        ListDialog(
            "Delete tuning",
            tunings.map { "${it.display()}  ${it.description}" },
            close
        ) { index ->
            confirmDelete(tunings[index])
        }
    }
}
