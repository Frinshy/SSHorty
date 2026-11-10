@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.snippets

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.EmptyState
import de.frinshy.sshorty.components.common.ConfirmDeleteDialog
import de.frinshy.sshorty.components.common.FabClearance
import de.frinshy.sshorty.components.common.FormSheet
import de.frinshy.sshorty.components.common.groupedListItemColors
import de.frinshy.sshorty.components.common.withListGutter
import de.frinshy.sshorty.data.models.Server
import de.frinshy.sshorty.data.models.Snippet
import kotlin.uuid.Uuid

@Composable
fun SnippetsScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: SnippetsViewModel = hiltViewModel()
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val running by viewModel.runningSnippets.collectAsStateWithLifecycle()
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingSnippet by remember { mutableStateOf<Snippet?>(null) }
    var deletingSnippet by remember { mutableStateOf<Snippet?>(null) }

    val listState = rememberLazyListState()

    Box(modifier = modifier.fillMaxSize()) {
        if (data.snippets.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_terminal,
                title = "No snippets yet",
                message = if (data.servers.isEmpty()) {
                    "Add a server first, then save the commands you run on it."
                } else {
                    "Save a command once, then run it with a single tap."
                },
                modifier = Modifier.padding(contentPadding)
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = contentPadding.withListGutter(extraBottom = FabClearance),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
            ) {
                itemsIndexed(
                    data.snippets,
                    key = { _, snippet -> snippet.id.toString() }) { index, snippet ->
                    val server = data.servers.find { it.id == snippet.serverId }
                    SnippetItem(
                        snippet = snippet,
                        serverName = server?.name ?: "Unknown server",
                        isRunning = snippet.id in running,
                        index = index,
                        count = data.snippets.size,
                        onRun = { viewModel.executeSnippet(snippet) },
                        onEdit = { editingSnippet = snippet },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        if (data.servers.isNotEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { showCreateSheet = true },
                expanded = !listState.canScrollBackward,
                icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
                text = { Text("New snippet") },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(contentPadding)
                    .padding(16.dp)
            )
        }
    }

    if (showCreateSheet && data.servers.isNotEmpty()) {
        SnippetSheet(
            servers = data.servers,
            onDismiss = { showCreateSheet = false },
            onConfirm = { snippet ->
                viewModel.addSnippet(snippet)
                showCreateSheet = false
            }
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
            },
            onDelete = {
                deletingSnippet = snippet
                editingSnippet = null
            }
        )
    }

    deletingSnippet?.let { snippet ->
        ConfirmDeleteDialog(
            title = "Delete ${snippet.name}?",
            text = "This snippet will be removed permanently.",
            onConfirm = {
                viewModel.deleteSnippet(snippet)
                deletingSnippet = null
            },
            onDismiss = { deletingSnippet = null }
        )
    }
}

@Composable
fun SnippetSheet(
    snippet: Snippet? = null,
    servers: List<Server>,
    onDismiss: () -> Unit,
    onConfirm: (Snippet) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(snippet?.name ?: "") }
    var description by remember { mutableStateOf(snippet?.description ?: "") }
    var command by remember { mutableStateOf(snippet?.command ?: "") }
    var serverId by remember { mutableStateOf(snippet?.serverId ?: servers.firstOrNull()?.id) }

    var expanded by remember { mutableStateOf(false) }
    val selectedServer = servers.find { it.id == serverId }

    FormSheet(
        title = if (snippet == null) "New snippet" else "Edit snippet",
        confirmLabel = if (snippet == null) "Add" else "Save",
        confirmEnabled = name.isNotBlank() && command.isNotBlank() && serverId != null,
        onConfirm = {
            serverId?.let { id ->
                onConfirm(
                    (snippet ?: Snippet(
                        name = "",
                        description = null,
                        serverId = id,
                        command = ""
                    )).copy(
                        name = name,
                        description = description.ifBlank { null },
                        serverId = id,
                        command = command
                    )
                )
            }
        },
        onDismiss = onDismiss,
        onDelete = onDelete,
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedServer?.name ?: "Select server",
                onValueChange = {},
                readOnly = true,
                label = { Text("Server") },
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
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = command,
            onValueChange = { command = it },
            label = { Text("Command") },
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )
    }
}

@Composable
private fun SnippetItem(
    snippet: Snippet,
    serverName: String,
    isRunning: Boolean,
    index: Int,
    count: Int,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        onClick = onEdit,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = groupedListItemColors(),
        modifier = modifier,
        overlineContent = { Text(serverName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            Column {
                snippet.description?.let {
                    Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = snippet.command,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        trailingContent = {
            // Running is the primary action, so it gets the one filled control in the row.
            AnimatedContent(
                targetState = isRunning,
                contentAlignment = Alignment.Center,
                label = "snippet-run"
            ) { running ->
                if (running) {
                    ContainedLoadingIndicator()
                } else {
                    FilledIconButton(onClick = onRun, shapes = IconButtonDefaults.shapes()) {
                        Icon(
                            painterResource(R.drawable.ic_play_arrow),
                            contentDescription = "Run ${snippet.name}"
                        )
                    }
                }
            }
        },
    ) {
        Text(snippet.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Preview
@Composable
private fun SnippetItemPreview() {
    SnippetItem(
        snippet = Snippet(
            name = "Update System",
            description = "Runs apt update and upgrade",
            serverId = Uuid.random(),
            command = "sudo apt update && sudo apt upgrade -y"
        ),
        serverName = "Production Server",
        isRunning = false,
        index = 0,
        count = 1,
        onRun = { },
        onEdit = { },
    )
}
