@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components.servers

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import de.frinshy.sshorty.R
import de.frinshy.sshorty.components.EmptyState
import de.frinshy.sshorty.components.common.ConfirmDeleteDialog
import de.frinshy.sshorty.components.common.FabClearance
import de.frinshy.sshorty.components.common.FormSheet
import de.frinshy.sshorty.components.common.groupedListItemColors
import de.frinshy.sshorty.components.common.withListGutter
import de.frinshy.sshorty.data.models.Server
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

    var showCreateSheet by remember { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<Server?>(null) }
    var deletingServer by remember { mutableStateOf<Server?>(null) }

    val listState = rememberLazyListState()
    val pullState = rememberPullToRefreshState()

    Box(modifier = modifier.fillMaxSize()) {
        if (data.servers.isEmpty()) {
            EmptyState(
                icon = R.drawable.ic_dns,
                title = "No servers yet",
                message = "Add a server to check its status and run snippets on it.",
                modifier = Modifier.padding(contentPadding)
            )
        } else {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = { viewModel.refreshAll() },
                state = pullState,
                modifier = Modifier.fillMaxSize(),
                indicator = {
                    PullToRefreshDefaults.LoadingIndicator(
                        state = pullState,
                        isRefreshing = isRefreshing,
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = contentPadding.withListGutter(extraBottom = FabClearance),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    itemsIndexed(
                        data.servers,
                        key = { _, server -> server.id.toString() }) { index, server ->
                        ServerItem(
                            server = server,
                            reachable = reachability[server.id],
                            index = index,
                            count = data.servers.size,
                            onClick = { editingServer = server },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showCreateSheet = true },
            expanded = !listState.canScrollBackward,
            icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null) },
            text = { Text("New server") },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(contentPadding)
                .padding(16.dp)
        )
    }

    if (showCreateSheet) {
        ServerSheet(
            onDismiss = { showCreateSheet = false },
            onConfirm = { server ->
                viewModel.addServer(server)
                showCreateSheet = false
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
            },
            onDelete = {
                deletingServer = server
                editingServer = null
            }
        )
    }

    deletingServer?.let { server ->
        ConfirmDeleteDialog(
            title = "Delete ${server.name}?",
            text = "Snippets that target this server will stop working.",
            onConfirm = {
                viewModel.deleteServer(server)
                deletingServer = null
            },
            onDismiss = { deletingServer = null }
        )
    }
}

@Composable
fun ServerSheet(
    server: Server? = null,
    onDismiss: () -> Unit,
    onConfirm: (Server) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var name by remember { mutableStateOf(server?.name ?: "") }
    var host by remember { mutableStateOf(server?.host ?: "") }
    var port by remember { mutableStateOf(server?.port?.toString() ?: "22") }
    var user by remember { mutableStateOf(server?.user ?: "") }
    var password by remember { mutableStateOf(server?.password ?: "") }
    var passwordVisible by remember { mutableStateOf(false) }

    FormSheet(
        title = if (server == null) "New server" else "Edit server",
        confirmLabel = if (server == null) "Add" else "Save",
        confirmEnabled = name.isNotBlank() && host.isNotBlank() && user.isNotBlank(),
        onConfirm = {
            onConfirm(
                (server ?: Server(name = "", host = "", user = "", password = "")).copy(
                    name = name,
                    host = host,
                    port = port.toIntOrNull() ?: 22,
                    user = user,
                    password = password
                )
            )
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = host,
                onValueChange = { host = it },
                label = { Text("Host") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
            )
            OutlinedTextField(
                value = port,
                onValueChange = { new -> port = new.filter { it.isDigit() }.take(5) },
                label = { Text("Port") },
                singleLine = true,
                modifier = Modifier.width(96.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }
        OutlinedTextField(
            value = user,
            onValueChange = { user = it },
            label = { Text("User") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            trailingIcon = {
                IconButton(
                    onClick = { passwordVisible = !passwordVisible },
                    shapes = IconButtonDefaults.shapes()
                ) {
                    Icon(
                        painterResource(if (passwordVisible) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                        contentDescription = if (passwordVisible) "Hide password" else "Show password"
                    )
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
    }
}

@Composable
private fun ServerItem(
    server: Server,
    reachable: Boolean?,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val badgeColor by animateColorAsState(
        when (reachable) {
            true -> colors.primaryContainer
            false -> colors.errorContainer
            null -> colors.surfaceContainerHighest
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "server-badge"
    )
    val badgeContentColor by animateColorAsState(
        when (reachable) {
            true -> colors.onPrimaryContainer
            false -> colors.onErrorContainer
            null -> colors.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "server-badge-content"
    )

    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        colors = groupedListItemColors(),
        modifier = modifier,
        leadingContent = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(badgeColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painterResource(R.drawable.ic_dns),
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        },
        supportingContent = {
            Text(
                text = "${server.user}@${server.host}:${server.port}",
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = {
            Text(
                text = when (reachable) {
                    true -> "Online"
                    false -> "Offline"
                    null -> "Checking…"
                },
                style = MaterialTheme.typography.labelLarge,
                color = when (reachable) {
                    true -> colors.primary
                    false -> colors.error
                    null -> colors.onSurfaceVariant
                }
            )
        },
    ) {
        Text(server.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Preview
@Composable
private fun ServerItemPreview() {
    ServerItem(
        server = Server(
            name = "Localhost",
            host = "127.0.0.1",
            port = 22,
            user = "root",
            password = "password"
        ),
        reachable = true,
        index = 0,
        count = 1,
        onClick = {},
    )
}
