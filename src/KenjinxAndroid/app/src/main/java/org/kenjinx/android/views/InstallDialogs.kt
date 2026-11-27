package org.kenjinx.android.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.anggrayudi.storage.file.extension
import org.kenjinx.android.R
import org.kenjinx.android.viewmodels.FirmwareInstallState
import org.kenjinx.android.viewmodels.KeyInstallState
import org.kenjinx.android.viewmodels.SettingsViewModel
import org.kenjinx.android.widgets.SimpleAlertDialog

// Install dialogs, shared by Settings (System Files) and the welcome flow.
// Each dialog owns its install state; onInstalled fires once when the
// install reaches Done, so the caller can refresh its status display.
@Composable
fun KeyInstallDialog(
    settingsViewModel: SettingsViewModel,
    showDialog: MutableState<Boolean>,
    onInstalled: () -> Unit = {}
) {
    val installState = remember { mutableStateOf(KeyInstallState.File) }
    SimpleAlertDialog.Custom(
        showDialog = showDialog,
        onDismissRequest = {
            if (installState.value != KeyInstallState.Install) {
                showDialog.value = false
                settingsViewModel.clearKeySelection(installState)
                installState.value = KeyInstallState.File
            }
        }
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.dialog_key_installation_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                textAlign = TextAlign.Center
            )

            when (installState.value) {
                KeyInstallState.File -> {
                    Text(
                        text = stringResource(R.string.dialog_key_install_select_file),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                settingsViewModel.selectKey(
                                    installState
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dialog_select_file), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearKeySelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.common_cancel), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                KeyInstallState.Query -> {
                    Text(
                        text = stringResource(R.string.dialog_key_install_confirm),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                settingsViewModel.installKey(
                                    installState
                                )

                                if (installState.value == KeyInstallState.File) {
                                    showDialog.value = false
                                    settingsViewModel.clearKeySelection(installState)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dialog_yes), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearKeySelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dialog_no), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                KeyInstallState.Install -> {
                    Text(
                        text = stringResource(R.string.dialog_key_installing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    )
                }
                KeyInstallState.Done -> {
                    LaunchedEffect(Unit) { onInstalled() }
                    Text(
                        text = stringResource(R.string.dialog_key_installed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearKeySelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.common_close), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                KeyInstallState.Cancelled -> {
                    val file = settingsViewModel.selectedKeyFile
                    if (file != null) {
                        if (file.extension == "key") {
                            Text(
                                text = stringResource(R.string.error_unknown_check_logs),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, bottom = 8.dp),
                                textAlign = TextAlign.Start
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.error_file_type_not_supported),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, bottom = 8.dp),
                                textAlign = TextAlign.Start
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.error_file_type_not_supported),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, bottom = 8.dp),
                            textAlign = TextAlign.Start
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearKeySelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.common_close), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FirmwareInstallDialog(
    settingsViewModel: SettingsViewModel,
    showDialog: MutableState<Boolean>,
    onInstalled: () -> Unit = {}
) {
    val installState = remember { mutableStateOf(FirmwareInstallState.File) }
    SimpleAlertDialog.Custom(
        showDialog = showDialog,
        onDismissRequest = {
            if (installState.value != FirmwareInstallState.Install) {
                showDialog.value = false
                settingsViewModel.clearFirmwareSelection(installState)
                installState.value = FirmwareInstallState.File
            }
        }
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.dialog_firmware_installation_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                textAlign = TextAlign.Center
            )

            when (installState.value) {
                FirmwareInstallState.File -> {
                    Text(
                        text = stringResource(R.string.dialog_firmware_install_select_file),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                settingsViewModel.selectFirmware(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dialog_select_file), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearFirmwareSelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.common_cancel), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                FirmwareInstallState.Query -> {
                    Text(
                        text = stringResource(R.string.dialog_firmware_install_confirm, settingsViewModel.selectedFirmwareVersion),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                settingsViewModel.installFirmware(installState)

                                if (installState.value == FirmwareInstallState.File) {
                                    showDialog.value = false
                                    settingsViewModel.clearFirmwareSelection(installState)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dialog_yes), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearFirmwareSelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.dialog_no), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                FirmwareInstallState.Verifying -> {
                    Text(
                        text = stringResource(R.string.dialog_firmware_verifying),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    )
                }
                FirmwareInstallState.Install -> {
                    Text(
                        text = stringResource(R.string.installing_firmware, settingsViewModel.selectedFirmwareVersion),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    )
                }
                FirmwareInstallState.Done -> {
                    Text(
                        text = stringResource(R.string.dialog_firmware_installed, settingsViewModel.selectedFirmwareVersion),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, bottom = 8.dp),
                        textAlign = TextAlign.Start
                    )
                    LaunchedEffect(Unit) { onInstalled() }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearFirmwareSelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.common_close), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                FirmwareInstallState.Cancelled -> {
                    val file = settingsViewModel.selectedFirmwareFile
                    if (file != null) {
                        if (file.extension == "xci" || file.extension == "zip") {
                            if (settingsViewModel.selectedFirmwareVersion.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.error_firmware_version_not_found),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.error_unknown_check_logs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 8.dp, bottom = 8.dp),
                                    textAlign = TextAlign.Start
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.error_file_type_not_supported),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, bottom = 8.dp),
                                textAlign = TextAlign.Start
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.error_file_type_not_supported),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, bottom = 8.dp),
                            textAlign = TextAlign.Start
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                showDialog.value = false
                                settingsViewModel.clearFirmwareSelection(installState)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(text = stringResource(R.string.common_close), maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
