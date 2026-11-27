package org.kenjinx.android.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.TitleUpdateViewModel
import java.io.File

class TitleUpdateViews {
    companion object {
        @Composable
        fun Main(titleId: String, name: String, openDialog: MutableState<Boolean>, canClose: MutableState<Boolean>) {
            val viewModel = TitleUpdateViewModel(titleId)

            // Saved selection, applied once.
            var selectedIndex by remember {
                mutableIntStateOf(viewModel.data?.let { it.paths.indexOf(it.selected) + 1 } ?: 0)
            }

            val paths = remember { mutableStateListOf<String>() }
            viewModel.setPaths(paths, canClose)
            // Existing files only; the index each row reports is its index
            // in the full list, so the saved selection still lines up.
            val visiblePaths = paths.mapIndexed { index, path -> (index + 1) to path }
                .filter { File(it.second).exists() }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Title
                Text(
                    text = stringResource(R.string.updates_for_title, name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                // List (the "None" row is always present, so this list is
                // never empty)
                ManageListPanel(
                    isEmpty = false,
                    emptyIcon = Icons.Outlined.VideogameAsset,
                    emptyTitle = "",
                    emptyHint = "",
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedIndex = 0 }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (selectedIndex == 0),
                                onClick = { selectedIndex = 0 }
                            )
                            Text(
                                text = stringResource(R.string.update_none),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp)
                            )
                        }
                    }
                    items(visiblePaths, key = { it.first }) { (itemIndex, path) ->
                        val file = File(path)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedIndex = itemIndex }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = (selectedIndex == itemIndex),
                                onClick = { selectedIndex = itemIndex }
                            )
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp)
                            )
                        }
                    }
                }
                // Actions
                ManageDialogActions(
                    onAdd = { viewModel.add() },
                    addLabel = stringResource(R.string.action_add),
                    onSave = {
                        canClose.value = true
                        viewModel.save(selectedIndex, openDialog)
                    },
                    saveLabel = stringResource(R.string.common_save),
                    onRemove = {
                        viewModel.remove(selectedIndex)
                        // Back to None.
                        selectedIndex = 0
                    },
                    removeLabel = stringResource(R.string.action_remove),
                    removeEnabled = selectedIndex != 0,
                )
            }
        }
    }
}
