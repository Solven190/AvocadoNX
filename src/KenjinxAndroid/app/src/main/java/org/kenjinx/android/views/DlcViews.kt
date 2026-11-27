package org.kenjinx.android.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.DlcItem
import org.kenjinx.android.viewmodels.DlcViewModel

class DlcViews {
    companion object {
        @Composable
        fun Main(titleId: String, name: String, openDialog: MutableState<Boolean>, canClose: MutableState<Boolean>) {
            val viewModel = DlcViewModel(titleId)
            val dlcItems = remember { SnapshotStateList<DlcItem>() }
            viewModel.setDlcItems(dlcItems, canClose)

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Title
                Text(
                    text = stringResource(R.string.dlc_for_title, name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                // Actions
                ManageDialogActions(
                    onAdd = { viewModel.add() },
                    addLabel = stringResource(R.string.action_add),
                    onSave = {
                        canClose.value = true
                        viewModel.save(openDialog)
                    },
                    saveLabel = stringResource(R.string.common_save),
                )
                // List
                ManageListPanel(
                    isEmpty = dlcItems.isEmpty(),
                    emptyIcon = Icons.Outlined.VideogameAsset,
                    emptyTitle = stringResource(R.string.dlc_empty),
                    emptyHint = stringResource(R.string.dlc_empty_hint),
                ) {
                    items(dlcItems, key = { it.containerPath }) { dlcItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dlcItem.isEnabled.value = !dlcItem.isEnabled.value }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = dlcItem.isEnabled.value,
                                onCheckedChange = { dlcItem.isEnabled.value = it }
                            )
                            Text(
                                text = dlcItem.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp)
                            )
                            IconButton(
                                onClick = { viewModel.remove(dlcItem) }
                            ) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = stringResource(R.string.action_remove),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
