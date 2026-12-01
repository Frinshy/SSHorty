@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package de.frinshy.sshorty.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.frinshy.sshorty.R
import kotlinx.coroutines.launch

/**
 * Bottom sheet hosting a create / edit form: a title, the form's fields ([content]) and a
 * cancel / confirm button pair. Both callbacks fire after the sheet has animated out.
 */
@Composable
fun FormSheet(
    title: String,
    confirmLabel: String,
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    fun closeThen(action: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { sheetState.hide() }.invokeOnCompletion { action() }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        // The fields scroll while the buttons stay pinned, so they remain reachable above the keyboard.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    modifier = Modifier.padding(bottom = 4.dp)
                )

                content()
            }

            val buttonHeight = ButtonDefaults.MediumContainerHeight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { closeThen(onDismiss) },
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(buttonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                ) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = ButtonDefaults.textStyleFor(buttonHeight)
                    )
                }
                Button(
                    onClick = { closeThen(onConfirm) },
                    shapes = ButtonDefaults.shapesFor(buttonHeight),
                    enabled = confirmEnabled,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(buttonHeight),
                    contentPadding = ButtonDefaults.contentPaddingFor(buttonHeight)
                ) {
                    Text(
                        text = confirmLabel,
                        style = ButtonDefaults.textStyleFor(buttonHeight)
                    )
                }
            }
        }
    }
}
