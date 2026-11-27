package org.kenjinx.android.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.kenjinx.android.MainActivity
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.VulkanDriverViewModel

class VulkanDriverViews {
    companion object {
        @Composable
        fun Main(activity: MainActivity, openDialog: MutableState<Boolean>) {
            val driverViewModel = VulkanDriverViewModel(activity)
            val isChanged = remember { mutableStateOf(false) }
            val refresh = remember { mutableStateOf(false) }
            val drivers = driverViewModel.getAvailableDrivers()
            val selectedDriver = remember { mutableIntStateOf(0) }

            if (refresh.value) {
                isChanged.value = true
                refresh.value = false
            }

            if (!isChanged.value) {
                selectedDriver.intValue =
                    drivers.indexOfFirst { it.driverPath == driverViewModel.selected } + 1
                isChanged.value = true
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Title
                Text(
                    text = stringResource(R.string.driver_list_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                // Actions
                ManageDialogActions(
                    onAdd = {
                        driverViewModel.add(refresh)
                        refresh.value = true
                        selectedDriver.intValue = 0
                        driverViewModel.selected = ""
                    },
                    addLabel = stringResource(R.string.action_add),
                    onSave = {
                        driverViewModel.saveSelected()
                        openDialog.value = false
                    },
                    saveLabel = stringResource(R.string.common_save),
                    onRemove = {
                        driverViewModel.removeSelected()
                        refresh.value = true
                    },
                    removeLabel = stringResource(R.string.action_remove),
                )
                // List (the "Default" row is always present)
                ManageListPanel(
                    isEmpty = drivers.isEmpty(),
                    emptyIcon = Icons.Outlined.Memory,
                    emptyTitle = stringResource(R.string.driver_empty),
                    emptyHint = stringResource(R.string.driver_empty_hint),
                ) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedDriver.intValue = 0
                                    isChanged.value = true
                                    driverViewModel.selected = ""
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedDriver.intValue == 0 || driverViewModel.selected.isEmpty(),
                                onClick = {
                                    selectedDriver.intValue = 0
                                    isChanged.value = true
                                    driverViewModel.selected = ""
                                }
                            )
                            Text(
                                text = stringResource(R.string.controller_layout_default),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp)
                            )
                        }
                    }
                    itemsIndexed(drivers, key = { _, driver -> driver.driverPath }) { index, driver ->
                        // Index in the list, starting at 1 (0 is Default).
                        val ind = index + 1
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedDriver.intValue = ind
                                    isChanged.value = true
                                    driverViewModel.selected = driver.driverPath
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedDriver.intValue == ind,
                                onClick = {
                                    selectedDriver.intValue = ind
                                    isChanged.value = true
                                    driverViewModel.selected = driver.driverPath
                                }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp)
                            ) {
                                Text(
                                    text = driver.libraryName,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = driver.driverVersion,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = driver.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
