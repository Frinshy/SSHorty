package de.frinshy.sshorty.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Spacing between the segments of a grouped list. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val GroupedListArrangement: Arrangement.Vertical
    get() = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)

/**
 * Colors for segmented list items on a `surfaceContainer` screen: the brighter item surface is
 * what makes neighbouring segments read as one card.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun groupedListItemColors(): ListItemColors =
    ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceBright)

/** Label above a group of list items. */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}
