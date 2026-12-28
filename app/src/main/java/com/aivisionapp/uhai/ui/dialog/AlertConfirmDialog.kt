package com.aivisionapp.uhai.ui.dialog

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aivisionapp.uhai.R

@Composable
fun AlertConfirmDialog(
    message: String?,
    onDismiss: () -> Unit,
    title: String = "",
    confirmText: String = stringResource(R.string.btn_ok)
) {
    if (message.isNullOrBlank()) return

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = title)
        },
        text = {
            Text(text = message)
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = confirmText)
            }
        }
    )
}