package de.frinshy.sshorty.components.snippets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.EmptyState
import de.frinshy.sshorty.data.models.Server
import de.frinshy.sshorty.data.models.Snippet
import kotlin.uuid.Uuid

@Composable
fun SnippetsScreen(
    modifier: Modifier = Modifier,
    viewModel: SnippetsViewModel = hiltViewModel()
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingSnippet by remember { mutableStateOf<Snippet?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        if (data.snippets.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_terminal,
                title = "No snippets yet",
                message = if (data.servers.isEmpty()) {
                    "Add a server first, then create snippets to run commands on it."
                } else {
                    "Tap the + button to create your first snippet."
                }
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(data.snippets) { snippet ->
                    val server = data.servers.find { it.id == snippet.serverId }
                    SnippetCard(
                        snippet = snippet,
                        serverName = server?.name ?: "Unknown Server",
                        onClick = { viewModel.executeSnippet(snippet) },
                        onEdit = { editingSnippet = snippet },
                        onDelete = { viewModel.deleteSnippet(snippet) }
                    )
                }
            }
        }

        if (data.servers.isNotEmpty()) {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(painterResource(R.drawable.ic_add), contentDescription = "Add snippet")
            }
        }
    }

    if (showCreateDialog && data.servers.isNotEmpty()) {
        SnippetDialog(
            servers = data.servers,
            onDismiss = { showCreateDialog = false },
            onConfirm = { snippet ->
                viewModel.addSnippet(snippet)
                showCreateDialog = false
            }
        )
    }

    editingSnippet?.let { snippet ->
        SnippetDialog(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnippetDialog(
    snippet: Snippet? = null,
    servers: List<Server>,
    onDismiss: () -> Unit,
    onConfirm: (Snippet) -> Unit
) {
    var name by remember { mutableStateOf(snippet?.name ?: "") }
    var description by remember { mutableStateOf(snippet?.description ?: "") }
    var command by remember { mutableStateOf(snippet?.command ?: "") }
    var serverId by remember { mutableStateOf(snippet?.serverId ?: servers.firstOrNull()?.id) }

    var expanded by remember { mutableStateOf(false) }
    val selectedServer = servers.find { it.id == serverId }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (snippet == null) "Create New Snippet" else "Edit Snippet") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedServer?.name ?: "Select Server",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Server") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        modifier = Modifier
                            .menuAnchor()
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

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Command") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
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
                enabled = name.isNotBlank() && command.isNotBlank() && serverId != null
            ) {
                Text(if (snippet == null) "Create" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SnippetCard(
    snippet: Snippet,
    serverName: String,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            headlineContent = {
                Text(
                    text = snippet.name,
                    style = MaterialTheme.typography.titleMedium
                )
            },
            supportingContent = {
                Column {
                    Text(
                        text = "Server: $serverName",
                        style = MaterialTheme.typography.bodySmall
                    )
                    snippet.description?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                }
            },
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_terminal),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingContent = {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = "Edit server",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = "Delete server",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )
    }
}

@Preview
@Composable
private fun SnippetCardPreview() {
    SnippetCard(
        snippet = Snippet(
            name = "Update System",
            description = "Runs apt update and upgrade",
            serverId = Uuid.random(),
            command = "sudo apt update && sudo apt upgrade -y"
        ),
        serverName = "Production Server",
        onClick = { },
        onEdit = { },
        onDelete = { },
    )
}
