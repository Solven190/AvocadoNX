package org.kenjinx.android.widgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.kenjinx.android.R
import org.kenjinx.android.ui.theme.glassPanel

@OptIn(ExperimentalMaterial3Api::class)
object SimpleAlertDialog {

    // Glass dialog panel
    @Composable
    private fun GlassDialogPanel(
        widthFraction: Float,
        content: @Composable () -> Unit
    ) {
        val screenWidth = LocalConfiguration.current.screenWidthDp
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width((screenWidth * widthFraction).dp)
                    .wrapContentHeight()
                    .padding(8.dp)
                    .glassPanel(RoundedCornerShape(24.dp), isPopup = true)
            ) {
                content()
            }
        }
    }

    // Dialog action button: fixed height, single-line label, never wraps
    // into a circle the way a tall wrapped button does.
    @Composable
    fun DialogButton(
        text: String,
        onClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        Button(
            onClick = onClick,
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            Text(
                text = text,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    @Composable
    fun Loading(
        showDialog: MutableState<Boolean>,
        title: String? = null,
        isDeterminate: Boolean = false,
        progress: Float = 0f,
        widthFraction: Float = 0.88f,
        onDismissRequest: (() -> Unit)? = null
    ) {
        val titleText = title ?: stringResource(R.string.dialog_loading)
        if (showDialog.value) {
            Dialog(
                onDismissRequest = {
                    onDismissRequest?.invoke() ?: run { showDialog.value = false }
                },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                GlassDialogPanel(widthFraction) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            textAlign = TextAlign.Center
                        )

                        if (isDeterminate) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                            )
                        } else {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun Confirmation(
        showDialog: MutableState<Boolean>,
        title: String,
        message: String,
        confirmText: String? = null,
        dismissText: String? = null,
        widthFraction: Float = 0.88f,
        onConfirm: () -> Unit,
        onDismiss: () -> Unit = { showDialog.value = false }
    ) {
        val confirm = confirmText ?: stringResource(R.string.dialog_yes)
        val dismiss = dismissText ?: stringResource(R.string.dialog_no)
        if (showDialog.value) {
            Dialog(
                onDismissRequest = {
                    showDialog.value = false
                    onDismiss()
                },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                GlassDialogPanel(widthFraction) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            textAlign = TextAlign.Start
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DialogButton(
                                text = dismiss,
                                onClick = {
                                    showDialog.value = false
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            DialogButton(
                                text = confirm,
                                onClick = {
                                    showDialog.value = false
                                    onConfirm()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    fun Custom(
        showDialog: MutableState<Boolean>,
        onDismissRequest: () -> Unit = { showDialog.value = false },
        properties: DialogProperties = DialogProperties(usePlatformDefaultWidth = false),
        widthFraction: Float = 0.88f,
        content: @Composable () -> Unit
    ) {
        if (showDialog.value) {
            Dialog(
                onDismissRequest = onDismissRequest,
                properties = properties
            ) {
                GlassDialogPanel(widthFraction) {
                    content()
                }
            }
        }
    }

    @Composable
    fun Progress(
        showDialog: MutableState<Boolean>,
        progressText: String,
        progressValue: Float
    ) {
        val isDeterminate = progressValue > -1

        Loading(
            showDialog = showDialog,
            title = progressText,
            isDeterminate = isDeterminate,
            progress = if (isDeterminate) progressValue else 0f,
            onDismissRequest = null
        )
    }
}
