@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.snippets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.EmptyState
import de.frinshy.sshorty.components.FormSheet
import de.frinshy.sshorty.components.ItemActionsMenu
import de.frinshy.sshorty.components.LocalNetworkPermissionEffect
import de.frinshy.sshorty.components.ShapedIcon
import de.frinshy.sshorty.components.navigation.PrimaryAction
import de.frinshy.sshorty.components.navigation.PrimaryActionEffect
import de.frinshy.sshorty.components.segmentedItemColors
import de.frinshy.sshorty.components.segmentedListPadding
import de.frinshy.sshorty.data.models.Server
import de.frinshy.sshorty.data.models.Snippet
import de.frinshy.sshorty.ui.theme.SSHortyTheme
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

@Composable
fun SnippetsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SnippetsViewModel = hiltViewModel()
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingSnippet by remember { mutableStateOf<Snippet?>(null) }
    var confirmingSnippet by remember { mutableStateOf<Snippet?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(viewModel, resources) {
        viewModel.results.collect { result ->
            val message = when (result) {
                is SnippetRunResult.Finished -> resources.getString(
                    R.string.snippet_run_finished, result.snippetName, result.exitCode
                )

                is SnippetRunResult.Failed -> resources.getString(
                    R.string.snippet_run_failed,
                    result.snippetName,
                    result.message ?: resources.getString(R.string.snippet_run_unknown_error)
                )

                is SnippetRunResult.ServerMissing -> resources.getString(
                    R.string.snippet_run_server_missing, result.snippetName
                )
            }
            // Don't hold back later results while this one is on screen.
            launch { snackbarHostState.showSnackbar(message) }
        }
    }

    // Snippets need a server to run on, so only offer "add" once one exists.
    val hasServers = data.servers.isNotEmpty()
    LocalNetworkPermissionEffect(needed = hasServers)
    PrimaryActionEffect(
        remember(hasServers) {
            if (hasServers) {
                PrimaryAction(R.drawable.ic_add, R.string.snippet_add) { showCreateDialog = true }
            } else {
                null
            }
        }
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (data.snippets.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_terminal,
                title = stringResource(R.string.snippets_empty_title),
                message = stringResource(
                    if (hasServers) R.string.snippets_empty_message
                    else R.string.snippets_empty_message_no_servers
                ),
                contentPadding = contentPadding,
                shape = MaterialShapes.Cookie4Sided,
                actionLabel = if (hasServers) stringResource(R.string.snippet_add) else null,
                onAction = { showCreateDialog = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = segmentedListPadding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                itemsIndexed(data.snippets, key = { _, snippet -> snippet.id.toString() }) { index, snippet ->
                    val server = data.servers.find { it.id == snippet.serverId }
                    SnippetItem(
                        snippet = snippet,
                        serverName = server?.name ?: stringResource(R.string.snippet_unknown_server),
                        running = snippet.id in running,
                        shapes = ListItemDefaults.segmentedShapes(index, data.snippets.size),
                        onRun = {
                            if (snippet.confirmBeforeRun) confirmingSnippet = snippet
                            else viewModel.executeSnippet(snippet)
                        },
                        onEdit = { editingSnippet = snippet },
                        onDelete = { viewModel.deleteSnippet(snippet) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(contentPadding)
        )
    }

    if (showCreateDialog && hasServers) {
        SnippetSheet(
            servers = data.servers,
            onDismiss = { showCreateDialog = false },
            onConfirm = { snippet ->
                viewModel.addSnippet(snippet)
                showCreateDialog = false
            }
        )
    }

    confirmingSnippet?.let { snippet ->
        RunConfirmDialog(
            snippet = snippet,
            serverName = data.servers.find { it.id == snippet.serverId }?.name
                ?: stringResource(R.string.snippet_unknown_server),
            onConfirm = {
                viewModel.executeSnippet(snippet)
                confirmingSnippet = null
            },
            onDismiss = { confirmingSnippet = null }
        )
    }

    editingSnippet?.let { snippet ->
        SnippetSheet(
            snippet = snippet,
            servers = data.servers,
            onDismiss = { editingSnippet = null },
            onConfirm = { updatedSnippet ->
                viewModel.updateSnippet(updatedSnippet)
                editingSnippet = null
            }
        )
    }
}

@Composable
fun SnippetSheet(
    snippet: Snippet? = null,
    servers: List<Server>,
    onDismiss: () -> Unit,
    onConfirm: (Snippet) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(snippet?.name ?: "") }
    var description by rememberSaveable { mutableStateOf(snippet?.description ?: "") }
    var command by rememberSaveable { mutableStateOf(snippet?.command ?: "") }
    var serverId by remember { mutableStateOf(snippet?.serverId ?: servers.firstOrNull()?.id) }
    var confirmBeforeRun by rememberSaveable { mutableStateOf(snippet?.confirmBeforeRun ?: true) }

    var expanded by remember { mutableStateOf(false) }
    val selectedServer = servers.find { it.id == serverId }
    val next = KeyboardOptions(imeAction = ImeAction.Next)

    FormSheet(
        title = stringResource(
            if (snippet == null) R.string.snippet_dialog_create_title else R.string.snippet_dialog_edit_title
        ),
        confirmLabel = stringResource(if (snippet == null) R.string.action_create else R.string.action_save),
        confirmEnabled = name.isNotBlank() && command.isNotBlank() && selectedServer != null,
        onConfirm = {
            serverId?.let { id ->
                onConfirm(
                    (snippet ?: Snippet(name = "", description = null, serverId = id, command = "")).copy(
                        name = name.trim(),
                        description = description.trim().ifBlank { null },
                        serverId = id,
                        command = command,
                        confirmBeforeRun = confirmBeforeRun
                    )
                )
            }
        },
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(stringResource(R.string.field_name)) },
            singleLine = true,
            keyboardOptions = next,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(R.string.snippet_field_description)) },
            singleLine = true,
            keyboardOptions = next,
            modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedServer?.name ?: stringResource(R.string.snippet_select_server),
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text(stringResource(R.string.snippet_field_server)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                servers.forEach { server ->
                    DropdownMenuItem(
                        text = { Text(server.name) },
                        onClick = {
                            serverId = server.id
                            expanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                    )
                }
            }
        }

        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            label = { Text(stringResource(R.string.snippet_field_command)) },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = confirmBeforeRun,
                    role = Role.Switch,
                    onValueChange = { confirmBeforeRun = it }
                )
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.snippet_field_confirm),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = stringResource(R.string.snippet_field_confirm_summary),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = confirmBeforeRun, onCheckedChange = null)
        }
    }
}

/** Asks before running a snippet, showing the command and the server it runs on. */
@Composable
private fun RunConfirmDialog(
    snippet: Snippet,
    serverName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(painter = painterResource(R.drawable.ic_terminal), contentDescription = null)
        },
        title = { Text(stringResource(R.string.snippet_run_confirm_title, snippet.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.snippet_run_confirm_message, serverName))
                Text(
                    text = snippet.command,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.shapes.medium
                        )
                        .padding(12.dp)
                )
            }
        },
        confirmButton = {
            Button(onClick = onConfirm, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.action_run))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun SnippetItem(
    snippet: Snippet,
    serverName: String,
    running: Boolean,
    shapes: ListItemShapes,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = onRun,
        shapes = shapes,
        modifier = modifier,
        enabled = !running,
        colors = segmentedItemColors(),
        leadingContent = {
            if (running) {
                LoadingIndicator(modifier = Modifier.size(40.dp))
            } else {
                ShapedIcon(
                    icon = R.drawable.ic_terminal,
                    shape = MaterialShapes.Cookie4Sided,
                    containerColor = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer
                )
            }
        },
        trailingContent = {
            ItemActionsMenu(
                editLabel = stringResource(R.string.snippet_edit),
                deleteLabel = stringResource(R.string.snippet_delete),
                onEdit = onEdit,
                onDelete = onDelete
            )
        },
        overlineContent = { Text(text = serverName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                snippet.description?.let {
                    Text(text = it, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = snippet.command,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    ) {
        Text(text = snippet.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Preview
@Composable
private fun SnippetItemPreview() {
    SSHortyTheme {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            listOf(false, true).forEachIndexed { index, running ->
                SnippetItem(
                    snippet = Snippet(
                        name = "Update system",
                        description = "Runs apt update and upgrade",
                        serverId = Uuid.random(),
                        command = "sudo apt update && sudo apt upgrade -y"
                    ),
                    serverName = "Production server",
                    running = running,
                    shapes = ListItemDefaults.segmentedShapes(index, 2),
                    onRun = {},
                    onEdit = {},
                    onDelete = {}
                )
            }
        }
    }
}
