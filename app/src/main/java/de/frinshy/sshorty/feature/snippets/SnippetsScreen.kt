package de.frinshy.sshorty.feature.snippets

import android.content.res.Resources
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.frinshy.sshorty.R
import de.frinshy.sshorty.core.permission.LocalNetworkPermissionEffect
import de.frinshy.sshorty.core.designsystem.component.ConfirmDeleteDialog
import de.frinshy.sshorty.core.designsystem.component.EmptyState
import de.frinshy.sshorty.core.designsystem.component.GroupedListArrangement
import de.frinshy.sshorty.core.designsystem.component.TopLevelScaffold
import de.frinshy.sshorty.core.designsystem.component.groupedListItemColors
import de.frinshy.sshorty.core.designsystem.theme.SSHortyTheme
import de.frinshy.sshorty.core.model.CommandExit
import de.frinshy.sshorty.core.model.Server
import de.frinshy.sshorty.core.model.Snippet
import de.frinshy.sshorty.core.ssh.SshFailure
import kotlin.uuid.Uuid

/**
 * @param createRequested the app-level "new" action was triggered while this screen is showing;
 *   acknowledged through [onCreateRequestConsumed].
 * @param onAddServer the user wants to create a server, because snippets need one to run on.
 */
@Composable
fun SnippetsScreen(
    createRequested: Boolean,
    onCreateRequestConsumed: () -> Unit,
    onAddServer: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
    viewModel: SnippetsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val success = uiState as? SnippetsUiState.Success
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current

    var isCreating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmingId by rememberSaveable { mutableStateOf<String?>(null) }
    var shownResult by remember { mutableStateOf<SnippetRunResult?>(null) }

    val hasServers = success?.servers?.isNotEmpty() == true
    LocalNetworkPermissionEffect(needed = hasServers)
    var showNeedsServerHint by remember { mutableStateOf(false) }
    LaunchedEffect(createRequested, success != null) {
        // Wait until the data has loaded, so we know whether there is a server to run on.
        if (!createRequested || success == null) return@LaunchedEffect
        if (hasServers) isCreating = true else showNeedsServerHint = true
        onCreateRequestConsumed()
    }

    val currentOnAddServer by rememberUpdatedState(onAddServer)
    LaunchedEffect(showNeedsServerHint) {
        if (!showNeedsServerHint) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = resources.getString(R.string.snippets_need_server),
            actionLabel = resources.getString(R.string.snippets_add_server),
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) currentOnAddServer()
        showNeedsServerHint = false
    }

    // Announce finished runs one at a time; a result stays queued until it has been shown.
    val pendingResult = success?.runResults?.firstOrNull()
    LaunchedEffect(pendingResult?.id) {
        val result = pendingResult ?: return@LaunchedEffect
        haptics.performHapticFeedback(
            if (result.isSuccess) HapticFeedbackType.Confirm else HapticFeedbackType.Reject
        )
        val snackbarResult = snackbarHostState.showSnackbar(
            message = result.summary(resources),
            actionLabel = if (result.hasDetails) resources.getString(R.string.run_show_output) else null,
            duration = if (result.isSuccess) SnackbarDuration.Short else SnackbarDuration.Long,
        )
        if (snackbarResult == SnackbarResult.ActionPerformed) shownResult = result
        viewModel.onRunResultShown(result.id)
    }

    SnippetsContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onRun = { snippet ->
            if (snippet.confirmBeforeRun) confirmingId = snippet.id.toString()
            else viewModel.runSnippet(snippet.id)
        },
        onEdit = { editingId = it.id.toString() },
        onAddServer = onAddServer,
        modifier = modifier,
        bottomBarSpace = bottomBarSpace,
    )

    val servers = success?.servers.orEmpty()
    val snippets = success?.snippets.orEmpty().map { it.snippet }

    if (isCreating && hasServers) {
        SnippetEditorSheet(
            snippet = null,
            servers = servers,
            onSave = {
                viewModel.saveSnippet(it)
                isCreating = false
            },
            onDismiss = { isCreating = false },
        )
    }

    snippets.find { it.id.toString() == editingId }?.let { snippet ->
        SnippetEditorSheet(
            snippet = snippet,
            servers = servers,
            onSave = {
                viewModel.saveSnippet(it)
                editingId = null
            },
            onDismiss = { editingId = null },
            onDelete = {
                deletingId = editingId
                editingId = null
            },
        )
    }

    snippets.find { it.id.toString() == deletingId }?.let { snippet ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_dialog_title, snippet.name),
            text = stringResource(R.string.snippets_delete_message),
            onConfirm = {
                viewModel.deleteSnippet(snippet.id)
                deletingId = null
            },
            onDismiss = { deletingId = null },
        )
    }

    success?.snippets.orEmpty().find { it.snippet.id.toString() == confirmingId }?.let { item ->
        RunConfirmDialog(
            snippet = item.snippet,
            serverName = item.server?.name ?: stringResource(R.string.snippet_server_removed),
            onConfirm = {
                viewModel.runSnippet(item.snippet.id)
                confirmingId = null
            },
            onDismiss = { confirmingId = null },
        )
    }

    shownResult?.let { result ->
        RunOutputSheet(
            result = result,
            summary = result.summary(resources),
            onDismiss = { shownResult = null },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SnippetsContent(
    uiState: SnippetsUiState,
    snackbarHostState: SnackbarHostState,
    onRun: (Snippet) -> Unit,
    onEdit: (Snippet) -> Unit,
    onAddServer: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
) {
    TopLevelScaffold(
        title = stringResource(R.string.destination_snippets),
        modifier = modifier,
        bottomBarSpace = bottomBarSpace,
        snackbarHostState = snackbarHostState,
    ) { contentPadding ->
        when (uiState) {
            SnippetsUiState.Loading -> Unit

            is SnippetsUiState.Success -> when {
                uiState.snippets.isNotEmpty() ->
                    SnippetList(uiState.snippets, onRun, onEdit, contentPadding)

                uiState.servers.isEmpty() -> EmptyState(
                    icon = R.drawable.ic_terminal,
                    title = stringResource(R.string.snippets_empty_title),
                    message = stringResource(R.string.snippets_empty_message_no_servers),
                    contentPadding = contentPadding,
                    action = {
                        Button(onClick = onAddServer, shapes = ButtonDefaults.shapes()) {
                            Text(stringResource(R.string.snippets_add_server))
                        }
                    },
                )

                else -> EmptyState(
                    icon = R.drawable.ic_terminal,
                    title = stringResource(R.string.snippets_empty_title),
                    message = stringResource(R.string.snippets_empty_message),
                    contentPadding = contentPadding,
                )
            }
        }
    }
}

@Composable
private fun SnippetList(
    snippets: List<SnippetListItem>,
    onRun: (Snippet) -> Unit,
    onEdit: (Snippet) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = GroupedListArrangement,
    ) {
        itemsIndexed(snippets, key = { _, item -> item.snippet.id.toString() }) { index, item ->
            SnippetItem(
                item = item,
                index = index,
                count = snippets.size,
                onRun = { onRun(item.snippet) },
                onEdit = { onEdit(item.snippet) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SnippetItem(
    item: SnippetListItem,
    index: Int,
    count: Int,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snippet = item.snippet
    SegmentedListItem(
        onClick = onEdit,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = groupedListItemColors(),
        modifier = modifier,
        overlineContent = {
            Text(
                text = item.server?.name ?: stringResource(R.string.snippet_server_removed),
                color = if (item.server == null) MaterialTheme.colorScheme.error else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column {
                snippet.description?.let {
                    Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = snippet.command,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            // Running is the primary action, so it gets the one filled control in the row.
            AnimatedContent(
                targetState = item.isRunning,
                contentAlignment = Alignment.Center,
                label = "snippet-run",
            ) { running ->
                if (running) {
                    ContainedLoadingIndicator()
                } else {
                    FilledIconButton(
                        onClick = onRun,
                        enabled = item.server != null,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_play_arrow),
                            contentDescription = stringResource(R.string.snippet_run, snippet.name),
                        )
                    }
                }
            }
        },
    ) {
        Text(snippet.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val SnippetRunResult.isSuccess: Boolean
    get() = (outcome as? SnippetRunOutcome.Finished)?.result?.isSuccess == true

/** Whether there is anything more to read than the one-line summary. */
private val SnippetRunResult.hasDetails: Boolean
    get() = when (outcome) {
        is SnippetRunOutcome.Finished ->
            outcome.result.stdout.isNotBlank() || outcome.result.stderr.isNotBlank()

        is SnippetRunOutcome.Failed -> !outcome.detail.isNullOrBlank()
    }

private fun SnippetRunResult.summary(resources: Resources): String = when (outcome) {
    is SnippetRunOutcome.Finished -> when (val exit = outcome.result.exit) {
        is CommandExit.Code -> if (exit.code == 0L) {
            resources.getString(R.string.run_succeeded, snippetName)
        } else {
            resources.getString(R.string.run_exit_code, snippetName, exit.code)
        }

        is CommandExit.Signal -> resources.getString(R.string.run_signal, snippetName, exit.signal)
        CommandExit.Unknown -> resources.getString(R.string.run_exit_unknown, snippetName)
    }

    is SnippetRunOutcome.Failed -> resources.getString(
        when (outcome.failure) {
            SshFailure.Connection -> R.string.run_failed_connection
            SshFailure.Authentication -> R.string.run_failed_authentication
            SshFailure.Rejected -> R.string.run_failed_rejected
        },
        serverName,
    )
}

@Preview
@Composable
private fun SnippetsContentPreview() {
    val server = Server(name = "Homelab", host = "192.168.1.20", user = "root")
    fun snippet(name: String, command: String, description: String? = null) =
        Snippet(
            id = Uuid.random(),
            name = name,
            description = description,
            serverId = server.id,
            command = command
        )
    SSHortyTheme {
        SnippetsContent(
            uiState = SnippetsUiState.Success(
                snippets = listOf(
                    SnippetListItem(
                        snippet(
                            "Update",
                            "sudo apt update && sudo apt upgrade -y",
                            "Upgrade all packages"
                        ), server, false
                    ),
                    SnippetListItem(
                        snippet("Restart nginx", "systemctl restart nginx"),
                        server,
                        true
                    ),
                    SnippetListItem(snippet("Disk usage", "df -h"), null, false),
                ),
                servers = listOf(server),
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onRun = {},
            onEdit = {},
            onAddServer = {},
        )
    }
}

@Preview
@Composable
private fun SnippetsContentEmptyPreview() {
    SSHortyTheme {
        SnippetsContent(
            uiState = SnippetsUiState.Success(emptyList(), emptyList()),
            snackbarHostState = remember { SnackbarHostState() },
            onRun = {},
            onEdit = {},
            onAddServer = {},
        )
    }
}
