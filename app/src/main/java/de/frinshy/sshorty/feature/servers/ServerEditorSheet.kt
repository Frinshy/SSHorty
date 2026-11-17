package de.frinshy.sshorty.feature.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.then
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.text.isDigitsOnly
import de.frinshy.sshorty.R
import de.frinshy.sshorty.core.designsystem.component.FormSheet
import de.frinshy.sshorty.core.model.DEFAULT_SSH_PORT
import de.frinshy.sshorty.core.model.MAX_PORT
import de.frinshy.sshorty.core.model.Server

/** Creates a server when [server] is null, otherwise edits it. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ServerEditorSheet(
    server: Server?,
    onSave: (Server) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val name = rememberTextFieldState(server?.name.orEmpty())
    val host = rememberTextFieldState(server?.host.orEmpty())
    val port = rememberTextFieldState((server?.port ?: DEFAULT_SSH_PORT).toString())
    val user = rememberTextFieldState(server?.user.orEmpty())
    val password = rememberTextFieldState(server?.password.orEmpty())
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val portNumber = port.text.toString().toIntOrNull()?.takeIf { it in 1..MAX_PORT }
    val isValid = name.text.isNotBlank() && host.text.isNotBlank() && user.text.isNotBlank() &&
            portNumber != null

    FormSheet(
        title = stringResource(if (server == null) R.string.server_new else R.string.server_edit),
        confirmLabel = stringResource(if (server == null) R.string.action_add else R.string.action_save),
        confirmEnabled = isValid,
        onConfirm = {
            if (portNumber != null) {
                val edited = Server(
                    name = name.text.trim().toString(),
                    host = host.text.trim().toString(),
                    port = portNumber,
                    user = user.text.trim().toString(),
                    password = password.text.toString(),
                )
                onSave(if (server == null) edited else edited.copy(id = server.id))
            }
        },
        onDismiss = onDismiss,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            state = name,
            label = { Text(stringResource(R.string.field_name)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                state = host,
                label = { Text(stringResource(R.string.field_host)) },
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                state = port,
                label = { Text(stringResource(R.string.field_port)) },
                isError = portNumber == null,
                inputTransformation = DigitsOnly.then(InputTransformation.maxLength(5)),
                lineLimits = TextFieldLineLimits.SingleLine,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.width(96.dp),
            )
        }
        OutlinedTextField(
            state = user,
            label = { Text(stringResource(R.string.field_user)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedSecureTextField(
            state = password,
            label = { Text(stringResource(R.string.field_password)) },
            textObfuscationMode = if (passwordVisible) {
                TextObfuscationMode.Visible
            } else {
                TextObfuscationMode.RevealLastTyped
            },
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painterResource(
                            if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                        ),
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.password_hide else R.string.password_show
                        ),
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Rejects any edit that would leave something other than digits in the field. */
private val DigitsOnly = InputTransformation {
    if (!asCharSequence().isDigitsOnly()) revertAllChanges()
}
