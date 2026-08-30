package com.ttop.audiodeck.ui.component.compose

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.core.model.player.PlayerColorScheme

@Composable
fun ConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    playerColorScheme: PlayerColorScheme,
    title: String? = null,
    icon: Painter? = null
) {
    AlertDialog(
        containerColor = playerColorScheme.surface,
        iconContentColor = playerColorScheme.primary,
        titleContentColor = playerColorScheme.primary,
        textContentColor = playerColorScheme.primary,
        onDismissRequest = onDismiss,
        icon = {
            icon?.let {
                Icon(
                    tint = playerColorScheme.primary,
                    painter = it,
                    contentDescription = null
                )
            }
        },
        title = {
            title?.let { Text(it) }
        },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary,
                    disabledContentColor = playerColorScheme.surface,
                )
            ) {
                Text(confirmButton)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary,
                    disabledContentColor = playerColorScheme.surface,
                )
            ) {
                Text(dismissButton)
            }
        }
    )
}

@Composable
fun InputDialog(
    onConfirm: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
    message: String,
    checkBoxPrompt: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    playerColorScheme: PlayerColorScheme,
    title: String? = null,
    icon: Painter? = null,
    inputHint: String? = null,
    inputPrefill: String = "",
    inputMaxLength: Int = Int.MAX_VALUE,
    initialChecked: Boolean = false,
) {
    var isChecked by remember { mutableStateOf(initialChecked) }

    InputDialog(
        onConfirm = { onConfirm(it, isChecked) },
        onDismiss = onDismiss,
        message = message,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        playerColorScheme = playerColorScheme,
        title = title,
        icon = icon,
        inputHint = inputHint,
        inputPrefill = inputPrefill,
        inputMaxLength = inputMaxLength,
        additionalContent = {
            DialogCheckBox(
                text = checkBoxPrompt,
                isChecked = isChecked,
                playerColorScheme = playerColorScheme,
                onValueChange = { isChecked = it }
            )
        }
    )
}

@Composable
fun InputDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    message: String? = null,
    playerColorScheme: PlayerColorScheme,
    title: String? = null,
    icon: Painter? = null,
    inputHint: String? = null,
    inputPrefill: String = "",
    inputMaxLength: Int = Int.MAX_VALUE,
    additionalContent: @Composable (ColumnScope.() -> Unit)? = null
) {
    val inputState = rememberTextFieldState(initialText = inputPrefill)

    val inputLength = inputState.text.length
    val isOverMaxLength = inputLength > inputMaxLength
    val isInputValid = !isOverMaxLength && inputState.text.isNotBlank()

    AlertDialog(
        containerColor = playerColorScheme.surface,
        iconContentColor = playerColorScheme.primary,
        titleContentColor = playerColorScheme.primary,
        textContentColor = playerColorScheme.primary,
        onDismissRequest = onDismiss,
        icon = {
            icon?.let {
                Icon(
                    tint = playerColorScheme.primary,
                    painter = it,
                    contentDescription = null
                )
            }
        },
        title = {
            title?.let { Text(it) }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (!message.isNullOrEmpty()) {
                    Text(
                        text = message,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                }

                OutlinedTextField(
                    state = inputState,
                    label = inputHint?.let { { Text(it) } },
                    isError = isOverMaxLength,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = playerColorScheme.primary,
                        focusedTextColor = playerColorScheme.primary,
                        focusedLabelColor = playerColorScheme.primary,
                        focusedPrefixColor = playerColorScheme.primary,
                        focusedSuffixColor = playerColorScheme.primary,
                        unfocusedBorderColor = playerColorScheme.primary,
                        unfocusedTextColor = playerColorScheme.primary,
                        unfocusedLabelColor = playerColorScheme.primary,
                        unfocusedPrefixColor = playerColorScheme.primary,
                        unfocusedSuffixColor = playerColorScheme.primary,
                    ),
                    suffix = {
                        if (inputMaxLength < Int.MAX_VALUE) {
                            Text("$inputLength/$inputMaxLength")
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                additionalContent?.invoke(this)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(inputState.text.toString()) },
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary,
                    disabledContentColor = playerColorScheme.surface,
                ),
                enabled = isInputValid
            ) {
                Text(confirmButton)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonColors(
                    containerColor = playerColorScheme.primary,
                    contentColor = playerColorScheme.surface,
                    disabledContainerColor = playerColorScheme.primary,
                    disabledContentColor = playerColorScheme.surface,
                ),
            ) {
                Text(dismissButton)
            }
        }
    )
}