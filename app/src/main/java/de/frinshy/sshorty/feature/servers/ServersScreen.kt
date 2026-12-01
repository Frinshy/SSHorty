package de.frinshy.sshorty.feature.servers

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import de.frinshy.sshorty.core.model.Server
import kotlin.uuid.Uuid

/**
 * @param createRequested the app-level "new" action was triggered while this screen is showing;
 *   acknowledged through [onCreateRequestConsumed].
 */
@Composable
fun ServersScreen(
    createRequested: Boolean,
    onCreateRequestConsumed: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
    viewModel: ServersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hasServers = (uiState as? ServersUiState.Success)?.servers?.isNotEmpty() == true
    LocalNetworkPermissionEffect(needed = hasServers, onGranted = viewModel::refresh)

    // Which server is open in a sheet or dialog is remembered by id, so it survives rotation and
    // always shows the latest saved version.
    var isCreating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(createRequested) {
        if (createRequested) {
            isCreating = true
            onCreateRequestConsumed()
        }
    }

    ServersContent(
        uiState = uiState,
        onServerClick = { editingId = it.id.toString() },
        onRefresh = viewModel::refresh,
        modifier = modifier,
        bottomBarSpace = bottomBarSpace,
    )

    val servers = (uiState as? ServersUiState.Success)?.servers.orEmpty().map { it.server }

    if (isCreating) {
        ServerEditorSheet(
            server = null,
            onSave = {
                viewModel.saveServer(it)
                isCreating = false
            },
            onDismiss = { isCreating = false },
        )
    }

    servers.find { it.id.toString() == editingId }?.let { server ->
        ServerEditorSheet(
            server = server,
            onSave = {
                viewModel.saveServer(it)
                editingId = null
            },
            onDismiss = { editingId = null },
            onDelete = {
                deletingId = editingId
                editingId = null
            },
        )
    }

    servers.find { it.id.toString() == deletingId }?.let { server ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.delete_dialog_title, server.name),
            text = stringResource(R.string.servers_delete_message),
            onConfirm = {
                viewModel.deleteServer(server.id)
                deletingId = null
            },
            onDismiss = { deletingId = null },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ServersContent(
    uiState: ServersUiState,
    onServerClick: (Server) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    bottomBarSpace: Dp = 0.dp,
) {
    TopLevelScaffold(
        title = stringResource(R.string.destination_servers),
        modifier = modifier,
        bottomBarSpace = bottomBarSpace,
    ) { contentPadding ->
        when (uiState) {
            ServersUiState.Loading -> Unit

            is ServersUiState.Success -> if (uiState.servers.isEmpty()) {
                EmptyState(
                    icon = R.drawable.ic_dns,
                    title = stringResource(R.string.servers_empty_title),
                    message = stringResource(R.string.servers_empty_message),
                    contentPadding = contentPadding,
                )
            } else {
                val pullState = rememberPullToRefreshState()
                PullToRefreshBox(
                    isRefreshing = uiState.isRefreshing,
                    onRefresh = onRefresh,
                    state = pullState,
                    modifier = Modifier.fillMaxSize(),
                    indicator = {
                        PullToRefreshDefaults.LoadingIndicator(
                            state = pullState,
                            isRefreshing = uiState.isRefreshing,
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    },
                ) {
                    ServerList(uiState.servers, onServerClick, contentPadding)
                }
            }
        }
    }
}

@Composable
private fun ServerList(
    servers: List<ServerListItem>,
    onServerClick: (Server) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = GroupedListArrangement,
    ) {
        itemsIndexed(servers, key = { _, item -> item.server.id.toString() }) { index, item ->
            ServerItem(
                item = item,
                index = index,
                count = servers.size,
                onClick = { onServerClick(item.server) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ServerItem(
    item: ServerListItem,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val colorSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val badgeColor by animateColorAsState(
        targetValue = when (item.status) {
            ServerStatus.Online -> colors.primaryContainer
            ServerStatus.Offline -> colors.errorContainer
            ServerStatus.Checking -> colors.surfaceContainerHighest
        },
        animationSpec = colorSpec,
        label = "server-badge",
    )
    val badgeContentColor by animateColorAsState(
        targetValue = when (item.status) {
            ServerStatus.Online -> colors.onPrimaryContainer
            ServerStatus.Offline -> colors.onErrorContainer
            ServerStatus.Checking -> colors.onSurfaceVariant
        },
        animationSpec = colorSpec,
        label = "server-badge-content",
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
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_dns),
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        supportingContent = {
            Text(
                text = item.server.address,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Text(
                text = stringResource(
                    when (item.status) {
                        ServerStatus.Online -> R.string.server_status_online
                        ServerStatus.Offline -> R.string.server_status_offline
                        ServerStatus.Checking -> R.string.server_status_checking
                    }
                ),
                style = MaterialTheme.typography.labelLarge,
                color = when (item.status) {
                    ServerStatus.Online -> colors.primary
                    ServerStatus.Offline -> colors.error
                    ServerStatus.Checking -> colors.onSurfaceVariant
                },
            )
        },
    ) {
        Text(item.server.name, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Preview
@Composable
private fun ServersContentPreview() {
    fun server(name: String, host: String) =
        Server(id = Uuid.random(), name = name, host = host, user = "root")
    SSHortyTheme {
        ServersContent(
            uiState = ServersUiState.Success(
                listOf(
                    ServerListItem(server("Homelab", "192.168.1.20"), ServerStatus.Online),
                    ServerListItem(server("Web", "example.com"), ServerStatus.Offline),
                    ServerListItem(server("Backup", "10.0.0.4"), ServerStatus.Checking),
                )
            ),
            onServerClick = {},
            onRefresh = {},
        )
    }
}

@Preview
@Composable
private fun ServersContentEmptyPreview() {
    SSHortyTheme {
        ServersContent(
            uiState = ServersUiState.Success(emptyList()),
            onServerClick = {},
            onRefresh = {},
        )
    }
}
