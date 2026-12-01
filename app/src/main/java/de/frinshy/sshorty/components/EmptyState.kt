@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import de.frinshy.sshorty.R
import de.frinshy.sshorty.ui.theme.SSHortyTheme

/**
 * Full screen placeholder for an empty list: a large shaped icon, a title, a message and
 * optionally the action that fills the list.
 */
@Composable
fun EmptyState(
    @DrawableRes icon: Int,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(),
    shape: RoundedPolygon = MaterialShapes.Cookie9Sided,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        ShapedIcon(
            icon = icon,
            shape = shape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            size = 136.dp,
            iconSize = 56.dp
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmallEmphasized,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null) {
            val buttonHeight = ButtonDefaults.MediumContainerHeight
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shapes = ButtonDefaults.shapesFor(buttonHeight),
                modifier = Modifier.heightIn(buttonHeight),
                contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight, hasStartIcon = true)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.iconSizeFor(buttonHeight))
                )
                Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(buttonHeight)))
                Text(text = actionLabel, style = ButtonDefaults.textStyleFor(buttonHeight))
            }
        }
    }
}

@Preview
@Composable
private fun EmptyStatePreview() {
    SSHortyTheme {
        EmptyState(
            icon = R.drawable.ic_dns,
            title = "No servers yet",
            message = "Add a server to check its status and run snippets on it.",
            actionLabel = "Add server"
        )
    }
}
