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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.ttop.audiodeck.ui.screen.player.PlayerViewModel

@Composable
fun ConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    message: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    playerViewModel: PlayerViewModel,
    title: String? = null,
    icon: Painter? = null
) {
    AlertDialog(
        containerColor = playerViewModel.colorScheme.surface,
        iconContentColor = Color(playerViewModel.colorScheme.primaryColor),
        titleContentColor = Color(playerViewModel.colorScheme.primaryColor),
        textContentColor = Color(playerViewModel.colorScheme.primaryColor),
        onDismissRequest = onDismiss,
        icon = {
            icon?.let {
                Icon(
                    tint = Color(playerViewModel.colorScheme.primaryColor),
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
                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                    contentColor = playerViewModel.colorScheme.surface,
                    disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                    disabledContentColor = playerViewModel.colorScheme.surface,
                )
            ) {
                Text(confirmButton)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                colors = ButtonColors(
                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                    contentColor = playerViewModel.colorScheme.surface,
                    disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                    disabledContentColor = playerViewModel.colorScheme.surface,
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
    playerViewModel: PlayerViewModel,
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
        playerViewModel = playerViewModel,
        title = title,
        icon = icon,
        inputHint = inputHint,
        inputPrefill = inputPrefill,
        inputMaxLength = inputMaxLength,
        additionalContent = {
            DialogCheckBox(
                text = checkBoxPrompt,
                isChecked = isChecked,
                onValueChange = { isChecked = it }
            )
        }
    )
}

@Composable
fun InputDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
    message: String,
    confirmButton: String,
    dismissButton: String = stringResource(android.R.string.cancel),
    playerViewModel: PlayerViewModel,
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
        containerColor = playerViewModel.colorScheme.surface,
        iconContentColor = Color(playerViewModel.colorScheme.primaryColor),
        titleContentColor = Color(playerViewModel.colorScheme.primaryColor),
        textContentColor = Color(playerViewModel.colorScheme.primaryColor),
        onDismissRequest = onDismiss,
        icon = {
            icon?.let {
                Icon(
                    tint = Color(playerViewModel.colorScheme.primaryColor),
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
                Text(
                    text = message,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    state = inputState,
                    label = inputHint?.let { { Text(it) } },
                    isError = isOverMaxLength,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(playerViewModel.colorScheme.primaryColor),
                        focusedTextColor = Color(playerViewModel.colorScheme.primaryColor),
                        focusedLabelColor = Color(playerViewModel.colorScheme.primaryColor),
                        focusedPrefixColor = Color(playerViewModel.colorScheme.primaryColor),
                        focusedSuffixColor = Color(playerViewModel.colorScheme.primaryColor),
                        unfocusedBorderColor = Color(playerViewModel.colorScheme.primaryColor),
                        unfocusedTextColor = Color(playerViewModel.colorScheme.primaryColor),
                        unfocusedLabelColor = Color(playerViewModel.colorScheme.primaryColor),
                        unfocusedPrefixColor = Color(playerViewModel.colorScheme.primaryColor),
                        unfocusedSuffixColor = Color(playerViewModel.colorScheme.primaryColor),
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
                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                    contentColor = playerViewModel.colorScheme.surface,
                    disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                    disabledContentColor = playerViewModel.colorScheme.surface,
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
                    containerColor = Color(playerViewModel.colorScheme.primaryColor),
                    contentColor = playerViewModel.colorScheme.surface,
                    disabledContainerColor = Color(playerViewModel.colorScheme.primaryColor),
                    disabledContentColor = playerViewModel.colorScheme.surface,
                ),
            ) {
                Text(dismissButton)
            }
        }
    )
}