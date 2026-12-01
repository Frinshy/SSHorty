@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.servers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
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
import de.frinshy.sshorty.ui.theme.SSHortyTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun ServersScreen(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    viewModel: ServersViewModel = hiltViewModel()
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val reachability by viewModel.serverReachability.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Poll only while the screen is visible, not in the background.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(30_000.milliseconds)
                viewModel.refreshQuietly()
            }
        }
    }

    LocalNetworkPermissionEffect(needed = data.servers.isNotEmpty(), onGranted = viewModel::refreshQuietly)

    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<Server?>(null) }

    PrimaryActionEffect(
        remember {
            PrimaryAction(R.drawable.ic_add, R.string.server_add) { showCreateDialog = true }
        }
    )

    Box(modifier = modifier.fillMaxSize()) {
        if (data.servers.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_dns,
                title = stringResource(R.string.servers_empty_title),
                message = stringResource(R.string.servers_empty_message),
                contentPadding = contentPadding,
                actionLabel = stringResource(R.string.server_add),
                onAction = { showCreateDialog = true }
            )
        } else {
            val pullState = rememberPullToRefreshState()
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refreshAll() },
                modifier = Modifier.fillMaxSize(),
                state = pullState,
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = segmentedListPadding(contentPadding),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(data.servers, key = { _, server -> server.id.toString() }) { index, server ->
                        ServerItem(
                            server = server,
                            reachable = reachability[server.id],
                            shapes = ListItemDefaults.segmentedShapes(index, data.servers.size),
                            onEdit = { editingServer = server },
                            onDelete = { viewModel.deleteServer(server) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ServerSheet(
            onDismiss = { showCreateDialog = false },
            onConfirm = { server ->
                viewModel.addServer(server)
                showCreateDialog = false
            }
        )
    }

    editingServer?.let { server ->
        ServerSheet(
            server = server,
            onDismiss = { editingServer = null },
            onConfirm = { updatedServer ->
                viewModel.updateServer(updatedServer)
                editingServer = null
            }
        )
    }
}

@Composable
fun ServerSheet(
    server: Server? = null,
    onDismiss: () -> Unit,
    onConfirm: (Server) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(server?.name ?: "") }
    var host by rememberSaveable { mutableStateOf(server?.host ?: "") }
    var port by rememberSaveable { mutableStateOf(server?.port?.toString() ?: "22") }
    var user by rememberSaveable { mutableStateOf(server?.user ?: "") }
    var password by rememberSaveable { mutableStateOf(server?.password ?: "") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    val next = KeyboardOptions(imeAction = ImeAction.Next)

    FormSheet(
        title = stringResource(
            if (server == null) R.string.server_dialog_create_title else R.string.server_dialog_edit_title
        ),
        confirmLabel = stringResource(if (server == null) R.string.action_create else R.string.action_save),
        confirmEnabled = name.isNotBlank() && host.isNotBlank() && user.isNotBlank(),
        onConfirm = {
            onConfirm(
                (server ?: Server(name = "", host = "", user = "", password = "")).copy(
                    name = name.trim(),
                    host = host.trim(),
                    port = port.toIntOrNull() ?: 22,
                    user = user.trim(),
                    password = password
                )
            )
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text(stringResource(R.string.server_field_host)) },
                singleLine = true,
                keyboardOptions = next.copy(keyboardType = KeyboardType.Uri),
                modifier = Modifier.weight(2f)
            )
            OutlinedTextField(
                value = port,
                onValueChange = { value -> port = value.filter(Char::isDigit).take(5) },
                label = { Text(stringResource(R.string.server_field_port)) },
                singleLine = true,
                keyboardOptions = next.copy(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = user,
            onValueChange = { user = it },
            label = { Text(stringResource(R.string.server_field_user)) },
            singleLine = true,
            keyboardOptions = next,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.server_field_password)) },
            singleLine = true,
            visualTransformation =
                if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        painter = painterResource(
                            if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                        ),
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.password_hide else R.string.password_show
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ServerItem(
    server: Server,
    reachable: Boolean?,
    shapes: ListItemShapes,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    SegmentedListItem(
        onClick = onEdit,
        shapes = shapes,
        modifier = modifier,
        colors = segmentedItemColors(),
        leadingContent = {
            when (reachable) {
                // Not checked yet.
                null -> LoadingIndicator(modifier = Modifier.size(40.dp))
                true -> ShapedIcon(
                    icon = R.drawable.ic_dns,
                    shape = MaterialShapes.Cookie9Sided,
                    containerColor = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer
                )

                false -> ShapedIcon(
                    icon = R.drawable.ic_dns,
                    shape = MaterialShapes.SoftBurst,
                    containerColor = colors.errorContainer,
                    contentColor = colors.onErrorContainer
                )
            }
        },
        trailingContent = {
            ItemActionsMenu(
                editLabel = stringResource(R.string.server_edit),
                deleteLabel = stringResource(R.string.server_delete),
                onEdit = onEdit,
                onDelete = onDelete
            )
        },
        supportingContent = {
            Column {
                Text(
                    text = "${server.user}@${server.host}:${server.port}",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(
                        when (reachable) {
                            true -> R.string.server_status_reachable
                            false -> R.string.server_status_unreachable
                            null -> R.string.server_status_unknown
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = when (reachable) {
                        true -> colors.primary
                        false -> colors.error
                        null -> colors.onSurfaceVariant
                    }
                )
            }
        }
    ) {
        Text(text = server.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private val previewServer = Server(
    name = "Localhost",
    host = "127.0.0.1",
    port = 22,
    user = "root",
    password = "password"
)

@Preview
@Composable
private fun ServerItemPreview() {
    SSHortyTheme {
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            listOf(true, false, null).forEachIndexed { index, reachable ->
                ServerItem(
                    server = previewServer,
                    reachable = reachable,
                    shapes = ListItemDefaults.segmentedShapes(index, 3),
                    onEdit = {},
                    onDelete = {}
                )
            }
        }
    }
}

@Preview
@Composable
private fun ServerSheetPreview() {
    SSHortyTheme {
        ServerSheet(server = previewServer, onDismiss = {}, onConfirm = {})
    }
}
