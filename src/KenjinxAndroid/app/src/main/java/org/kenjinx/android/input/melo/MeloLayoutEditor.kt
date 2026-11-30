package org.kenjinx.android.input.melo

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.kenjinx.android.R

// Display name for an element id ("dPadUp" -> "D-Pad Up")
fun meloDisplayName(id: String): String {
    if (id.length == 1) return id.uppercase()
    if (id.startsWith("dPad")) {
        val rest = id.removePrefix("dPad")
        return "D-Pad" + if (rest.isEmpty()) "" else " " + rest
    }
    val words = mutableListOf<String>()
    var current = StringBuilder()
    for (ch in id) {
        if (ch.isUpperCase() && current.isNotEmpty()) {
            words.add(current.toString())
            current = StringBuilder()
        }
        current.append(ch)
    }
    if (current.isNotEmpty()) words.add(current.toString())
    return words.joinToString(" ") { word ->
        when (word.lowercase()) {
            "dpad", "d" -> "D-Pad"
            "pad" -> "Pad"
            else -> word.replaceFirstChar { it.uppercase() }
        }
    }.replace("D Pad", "D-Pad")
}

// Header tap: claims the touch so a button under the card cannot take it,
// then toggles on a clean lift.
@Composable
private fun Modifier.meloHeaderTap(onTap: () -> Unit): Modifier {
    val latestOnTap by rememberUpdatedState(onTap)
    return this.pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown()
            if (down.isConsumed) return@awaitEachGesture
            down.consume()
            var moved = Offset.Zero
            var tapped = false
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                if (change.isConsumed) break
                if (!change.pressed) {
                    change.consume()
                    tapped = moved.getDistance() <= slop
                    break
                }
                val delta = change.position - change.previousPosition
                if (delta == Offset.Zero) continue
                change.consume()
                moved += delta
            }
            if (tapped) latestOnTap()
        }
    }
}

// Full-screen layout editor: the controller in edit mode plus a toolbar and
// an inspector card. Editing here changes only the global layout, like the
// MeloNX editor; per-game layouts are created by copying or importing.
@Composable
fun MeloLayoutEditor(
    initialLayout: MeloLayoutConfig,
    gameId: String?,
    gameName: String?,
    globalScale: Float,
    onGlobalScaleChange: (Float) -> Unit,
    slideEnabled: Boolean,
    onSlideEnabledChange: (Boolean) -> Unit,
    dpadAsStick: Boolean,
    onDpadAsStickChange: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onHapticsEnabledChange: (Boolean) -> Unit,
    onDone: (MeloLayoutConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    // The drag delta arrives in pixels; the stored offset is in dp
    val density = LocalDensity.current
    var layout by remember { mutableStateOf(initialLayout) }
    var selectedButton by remember { mutableStateOf<String?>(null) }
    var selectedJoystick by remember { mutableStateOf<String?>(null) }
    // The inspector follows an explicit tap only; a drag selects the
    // ring without opening the individual editor.
    var inspectedButton by remember { mutableStateOf<String?>(null) }
    var inspectedJoystick by remember { mutableStateOf<String?>(null) }
    var showEditControls by remember { mutableStateOf(true) }
    var showOptions by remember { mutableStateOf(false) }
    var showResetAlert by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf<String?>(null) }

    val router = remember { MeloTouchRouter() }
    val dpadPoint = remember {
        MeloDpadPoint(onStick = { _, _ -> })
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
        }.getOrNull()
        val imported = text?.let { MeloLayoutStore.parseConfig(it) }
        if (imported != null) {
            layout = imported
            selectedButton = null
            selectedJoystick = null
            inspectedButton = null
            inspectedJoystick = null
        } else {
            importError = context.getString(R.string.melo_import_failed)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = MeloLayoutStore.toJson(layout)
        runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
        }
    }

    fun updateButton(id: String, transform: (MeloButtonLayout) -> MeloButtonLayout) {
        val current = layout.buttons[id] ?: MeloButtonLayout()
        val next = transform(current)
        layout = layout.copy(buttons = layout.buttons + (id to next))
    }

    fun updateJoystick(id: String, transform: (MeloJoystickLayout) -> MeloJoystickLayout) {
        val current = layout.joysticks[id] ?: MeloJoystickLayout()
        val next = transform(current)
        layout = layout.copy(joysticks = layout.joysticks + (id to next))
    }

    fun exportLayout() {
        exportLauncher.launch(MeloLayoutStore.exportFileName(gameId))
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f))
    ) {
        val isLandscape = maxWidth > maxHeight
        // The inspector starts collapsed in landscape: the full card
        // covers the centre buttons, so it opens only when asked.
        var inspectorExpanded by remember(isLandscape) { mutableStateOf(!isLandscape) }
        // Keep the inspector short enough that the bottom clusters stay
        // visible; in landscape it can show the whole controller card
        // without scrolling. It scrolls internally for the rest.
        val inspectorMaxHeight = if (isLandscape) maxHeight * 0.7f else maxHeight * 0.42f
        // In landscape the left cluster sits under a left-aligned card,
        // so centre the inspector where the screen is empty instead.
        // The editor always shows the stick buttons so they can be placed
        MeloControllerView(
            layout = layout,
            globalScale = globalScale,
            opacity = 1f,
            stickButtons = true,
            slideEnabled = false,
            dpadAsStick = false,
            router = router,
            dpadPoint = dpadPoint,
            onButtonPress = {},
            onButtonRelease = {},
            onStickPosition = { _, _, _ -> },
            onHapticSoft = {},
            isEditing = true,
            selectedButton = selectedButton,
            selectedJoystick = selectedJoystick,
            inspectedButton = inspectedButton,
            inspectedJoystick = inspectedJoystick,
            onSelectButton = {
                selectedButton = it
                selectedJoystick = null
                inspectedButton = it
                inspectedJoystick = null
                inspectorExpanded = it != null
            },
            onSelectJoystick = {
                selectedJoystick = it
                selectedButton = null
                inspectedJoystick = it
                inspectedButton = null
                inspectorExpanded = it != null
            },
            // A drag never selects: the ring and the individual editor
            // appear only on a direct tap.
            onDragStartButton = {
                selectedButton = null
                selectedJoystick = null
                inspectedButton = null
                inspectedJoystick = null
                inspectorExpanded = false
            },
            onDragStartJoystick = {
                selectedJoystick = null
                selectedButton = null
                inspectedButton = null
                inspectedJoystick = null
                inspectorExpanded = false
            },
            onButtonMoved = { id, drag ->
                updateButton(id) { current ->
                    with(density) {
                        current.copy(offset = MeloOffset(current.offset.x + drag.x.toDp().value, current.offset.y + drag.y.toDp().value))
                    }
                }
            },
            onJoystickMoved = { id, drag ->
                updateJoystick(id) { current ->
                    with(density) {
                        current.copy(offset = MeloOffset(current.offset.x + drag.x.toDp().value, current.offset.y + drag.y.toDp().value))
                    }
                }
            },
            onEditEnd = { MeloLayoutStore.save(context, layout, gameId) }
        )

        if (showEditControls) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            ) {
                // Toolbar
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                    ),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = { showEditControls = false }) {
                            Text(stringResource(R.string.melo_hide), maxLines = 1)
                        }
                        TextButton(onClick = { showOptions = true }) {
                            Text(stringResource(R.string.melo_options), maxLines = 1)
                        }
                        TextButton(
                            onClick = { showResetAlert = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF9500))
                        ) {
                            Text(stringResource(R.string.melo_reset_all), maxLines = 1)
                        }
                        Spacer(Modifier.weight(1f))
                        Button(onClick = {
                            onDone(layout)
                            onDismiss()
                        }) {
                            Text(stringResource(R.string.melo_done), maxLines = 1)
                        }
                    }
                }

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLandscape) Spacer(Modifier.weight(1f))
                    // Inspector
                    Card(
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .heightIn(max = inspectorMaxHeight),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                        ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.meloHeaderTap { inspectorExpanded = !inspectorExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val headerTitle = when {
                                    inspectedButton != null -> meloDisplayName(inspectedButton!!)
                                    inspectedJoystick != null -> meloDisplayName(inspectedJoystick!!)
                                    else -> stringResource(R.string.melo_whole_controller)
                                }
                                val headerValue = when {
                                    inspectedButton != null -> (layout.buttons[inspectedButton!!]?.scale ?: 1f)
                                    inspectedJoystick != null -> (layout.joysticks[inspectedJoystick!!]?.scale ?: 1f)
                                    else -> globalScale
                                }
                                Text(
                                    headerTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1
                                )
                                Text(
                                    "%.1f×".format(headerValue),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(onClick = { inspectorExpanded = !inspectorExpanded }) {
                                    Icon(
                                        imageVector = if (inspectorExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                        contentDescription = null
                                    )
                                }
                            }
                            if (inspectorExpanded) {
                                Column(
                                    Modifier.verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    when {
                                        inspectedButton != null -> {
                                            val id = inspectedButton!!
                                            val def = MeloButtonById[id]
                                            val current = layout.buttons[id] ?: MeloButtonLayout()
                                            Text(
                                                stringResource(R.string.melo_button_subtitle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TextButton(
                                                onClick = {
                                                    layout = layout.copy(buttons = layout.buttons - id)
                                                    selectedButton = null
                                                    inspectedButton = null
                                                },
                                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF9500))
                                            ) {
                                                Text(stringResource(R.string.action_reset))
                                            }
                                            MeloSliderRow(
                                                title = stringResource(R.string.melo_size),
                                                value = current.scale,
                                                onValueChange = { v ->
                                                    updateButton(id) { it.copy(scale = v) }
                                                }
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_hide_button),
                                                isOn = current.hidden,
                                                onCheckedChange = { v ->
                                                    updateButton(id) { it.copy(hidden = v) }
                                                }
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_toggle_hold),
                                                subtitle = stringResource(R.string.melo_toggle_hold_desc),
                                                isOn = current.toggle,
                                                onCheckedChange = { v ->
                                                    updateButton(id) { it.copy(toggle = v) }
                                                }
                                            )
                                            if (def?.isDpad() == true) {
                                                MeloToggleRow(
                                                    title = stringResource(R.string.melo_dpad_as_stick),
                                                    isOn = dpadAsStick,
                                                    onCheckedChange = onDpadAsStickChange
                                                )
                                            }
                                        }
                                        inspectedJoystick != null -> {
                                            val id = inspectedJoystick!!
                                            val current = layout.joysticks[id] ?: MeloJoystickLayout()
                                            Text(
                                                stringResource(R.string.melo_stick_subtitle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            TextButton(
                                                onClick = {
                                                    layout = layout.copy(joysticks = layout.joysticks - id)
                                                    selectedJoystick = null
                                                    inspectedJoystick = null
                                                },
                                                colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF9500))
                                            ) {
                                                Text(stringResource(R.string.action_reset))
                                            }
                                            MeloSliderRow(
                                                title = stringResource(R.string.melo_size),
                                                value = current.scale,
                                                onValueChange = { v ->
                                                    updateJoystick(id) { it.copy(scale = v) }
                                                }
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_hide_stick),
                                                isOn = current.hidden,
                                                onCheckedChange = { v ->
                                                    updateJoystick(id) { it.copy(hidden = v) }
                                                }
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_hide_buttons_underneath),
                                                subtitle = stringResource(R.string.melo_hide_buttons_underneath_desc),
                                                isOn = current.hide,
                                                onCheckedChange = { v ->
                                                    updateJoystick(id) { it.copy(hide = v) }
                                                }
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_always_show_background),
                                                isOn = current.background,
                                                onCheckedChange = { v ->
                                                    updateJoystick(id) { it.copy(background = v) }
                                                }
                                            )
                                        }
                                        else -> {
                                            Text(
                                                stringResource(R.string.melo_whole_controller_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            MeloSliderRow(
                                                title = stringResource(R.string.melo_controller_size),
                                                value = globalScale,
                                                valueRange = 0.1f..3.0f,
                                                onValueChange = onGlobalScaleChange
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_roll_between_buttons),
                                                subtitle = stringResource(R.string.melo_roll_between_buttons_desc),
                                                isOn = slideEnabled,
                                                onCheckedChange = onSlideEnabledChange
                                            )
                                            MeloToggleRow(
                                                title = stringResource(R.string.melo_haptics),
                                                isOn = hapticsEnabled,
                                                onCheckedChange = onHapticsEnabledChange
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    // Game badge
                    if (gameId != null) {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.75f)
                            ),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
                        ) {
                            Text(
                                gameName ?: gameId,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
            }
        } else {
            // Eye button to bring the chrome back
            IconButton(
                onClick = { showEditControls = true },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Visibility,
                    contentDescription = stringResource(R.string.melo_show_controls)
                )
            }
        }
    }

    // Options dialog
    if (showOptions) {
        AlertDialog(
            onDismissRequest = { showOptions = false },
            title = { Text(stringResource(R.string.melo_options)) },
            text = {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            showOptions = false
                            showCopyDialog = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.melo_copy_layout))
                    }
                    OutlinedButton(
                        onClick = {
                            showOptions = false
                            exportLayout()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.melo_export_layout))
                    }
                    OutlinedButton(
                        onClick = {
                            showOptions = false
                            importLauncher.launch("*/*")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.melo_import_layout))
                    }
                    OutlinedButton(
                        onClick = {
                            showOptions = false
                            layout = MeloLayoutConfig()
                            selectedButton = null
                            selectedJoystick = null
                            inspectedButton = null
                            inspectedJoystick = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.melo_reset_to_default))
                    }
                    if (gameId != null && MeloLayoutStore.hasCustomLayout(context, gameId)) {
                        OutlinedButton(
                            onClick = {
                                showOptions = false
                                MeloLayoutStore.reset(context, gameId)
                                layout = MeloLayoutStore.load(context, gameId)
                                selectedButton = null
                                selectedJoystick = null
                                inspectedButton = null
                                inspectedJoystick = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFF9500))
                        ) {
                            Text(stringResource(R.string.melo_delete_custom_layout))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showOptions = false }) {
                    Text(stringResource(R.string.melo_done))
                }
            }
        )
    }

    // Copy layout dialog
    if (showCopyDialog) {
        val available = remember { MeloLayoutStore.allGameLayouts(context) }
        AlertDialog(
            onDismissRequest = { showCopyDialog = false },
            title = { Text(stringResource(R.string.melo_copy_layout)) },
            text = {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            layout = MeloLayoutStore.load(context, null)
                            showCopyDialog = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.melo_default_layout))
                    }
                    for (other in available) {
                        if (other == gameId) continue
                        OutlinedButton(
                            onClick = {
                                layout = MeloLayoutStore.load(context, other)
                                showCopyDialog = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(other)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCopyDialog = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // Reset confirmation
    if (showResetAlert) {
        AlertDialog(
            onDismissRequest = { showResetAlert = false },
            title = { Text(stringResource(R.string.melo_reset_layout_title)) },
            text = { Text(stringResource(R.string.melo_reset_layout_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        layout = MeloLayoutConfig()
                        MeloLayoutStore.reset(context, gameId)
                        onGlobalScaleChange(MeloDefaultControllerScale)
                        selectedButton = null
                        selectedJoystick = null
                        inspectedButton = null
                        inspectedJoystick = null
                        showResetAlert = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF9500))
                ) {
                    Text(stringResource(R.string.action_reset))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetAlert = false }) {
                    Text(stringResource(R.string.common_cancel))
                }
            }
        )
    }

    // Import error
    if (importError != null) {
        AlertDialog(
            onDismissRequest = { importError = null },
            title = { Text(stringResource(R.string.melo_import_failed)) },
            text = { Text(importError ?: "") },
            confirmButton = {
                TextButton(onClick = { importError = null }) {
                    Text(stringResource(R.string.melo_done))
                }
            }
        )
    }
}

@Composable
private fun MeloSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float> = 0.5f..2.0f,
    onValueChange: (Float) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(
                "%.1f×".format(value),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(onClick = {
                val next = (value - 0.1f).coerceIn(valueRange.start, valueRange.endInclusive)
                onValueChange((next * 10).let { kotlin.math.round(it) / 10f })
                MeloHaptics.light(context)
            }) {
                Text("−", style = MaterialTheme.typography.titleMedium)
            }
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = ((valueRange.endInclusive - valueRange.start) / 0.1f).toInt() - 1,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                val next = (value + 0.1f).coerceIn(valueRange.start, valueRange.endInclusive)
                onValueChange((next * 10).let { kotlin.math.round(it) / 10f })
                MeloHaptics.light(context)
            }) {
                Text("+", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun MeloToggleRow(
    title: String,
    subtitle: String? = null,
    isOn: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = isOn, onCheckedChange = onCheckedChange)
    }
}

// Re-exported for the settings screen to reuse the same rows
@Composable
fun MeloSettingsSliderRow(
    title: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    MeloSliderRow(title = title, value = value, valueRange = valueRange, onValueChange = onValueChange)
}

@Composable
fun MeloSettingsToggleRow(
    title: String,
    subtitle: String? = null,
    isOn: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    MeloToggleRow(title = title, subtitle = subtitle, isOn = isOn, onCheckedChange = onCheckedChange)
}
