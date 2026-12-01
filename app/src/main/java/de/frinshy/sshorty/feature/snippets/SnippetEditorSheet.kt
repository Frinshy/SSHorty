package de.frinshy.sshorty.feature.snippets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import de.frinshy.sshorty.R
import de.frinshy.sshorty.core.designsystem.component.FormSheet
import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.model.Snippet

/** Creates a snippet when [snippet] is null, otherwise edits it. */
@Composable
fun SnippetEditorSheet(
    snippet: Snippet?,
    servers: List<Server>,
    onSave: (Snippet) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val name = rememberTextFieldState(snippet?.name.orEmpty())
    val description = rememberTextFieldState(snippet?.description.orEmpty())
    val command = rememberTextFieldState(snippet?.command.orEmpty())
    var serverId by rememberSaveable {
        mutableStateOf((snippet?.serverId ?: servers.firstOrNull()?.id)?.toString())
    }
    var confirmBeforeRun by rememberSaveable { mutableStateOf(snippet?.confirmBeforeRun ?: true) }
    // Null when nothing is chosen yet, or when the snippet's server has since been deleted.
    val selectedServer = servers.find { it.id.toString() == serverId }

    FormSheet(
        title = stringResource(if (snippet == null) R.string.snippet_new else R.string.snippet_edit),
        confirmLabel = stringResource(if (snippet == null) R.string.action_add else R.string.action_save),
        confirmEnabled = name.text.isNotBlank() && command.text.isNotBlank() && selectedServer != null,
        onConfirm = {
            if (selectedServer != null) {
                val edited = Snippet(
                    name = name.text.trim().toString(),
                    description = description.text.trim().toString().ifEmpty { null },
                    serverId = selectedServer.id,
                    command = command.text.toString(),
                    confirmBeforeRun = confirmBeforeRun,
                )
                onSave(if (snippet == null) edited else edited.copy(id = snippet.id))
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
        OutlinedTextField(
            state = description,
            label = { Text(stringResource(R.string.field_description)) },
            lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Next,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        ServerDropdown(
            servers = servers,
            selected = selectedServer,
            onSelect = { serverId = it.id.toString() },
        )
        OutlinedTextField(
            state = command,
            label = { Text(stringResource(R.string.field_command)) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 3),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        ConfirmBeforeRunSwitch(checked = confirmBeforeRun, onCheckedChange = { confirmBeforeRun = it })
    }
}

/** "Ask before running": the whole row toggles, the Switch only shows the state. */
@Composable
private fun ConfirmBeforeRunSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.field_confirm_before_run), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = stringResource(R.string.field_confirm_before_run_summary),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerDropdown(
    servers: List<Server>,
    selected: Server?,
    onSelect: (Server) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selected?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            isError = selected == null,
            label = { Text(stringResource(R.string.field_server)) },
            placeholder = { Text(stringResource(R.string.snippet_select_server)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            servers.forEach { server ->
                DropdownMenuItem(
                    text = { Text(server.name) },
                    onClick = {
                        onSelect(server)
                        expanded = false
                    },
                )
            }
        }
    }
}
