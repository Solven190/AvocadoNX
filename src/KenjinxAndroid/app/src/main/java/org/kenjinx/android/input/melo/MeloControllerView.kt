package org.kenjinx.android.input.melo

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

// Temporary diagnostic logging
internal object MeloDiagLog {
    fun log(context: Context, msg: String) {
        runCatching {
            val dir = File(context.getExternalFilesDir(null), "Logs")
            dir.mkdirs()
            val time = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US).format(java.util.Date())
            File(dir, "melo-diag.log").appendText("$time $msg\n")
        }
    }
}

// Selection ring drawn around an element in edit mode
@Composable
private fun MeloSelectionRing(
    isSelected: Boolean,
    isCircular: Boolean,
    tint: Color,
    content: @Composable () -> Unit
) {
    Box(contentAlignment = Alignment.Center) {
        content()
        if (isSelected) {
            if (isCircular) {
                Box(
                    Modifier
                        .matchParentSize()
                        .border(2.5.dp, tint, CircleShape)
                )
            } else {
                Box(
                    Modifier
                        .matchParentSize()
                        .border(2.5.dp, tint, RoundedCornerShape(16.dp))
                )
            }
        }
    }
}

// Edit gesture: one detector decides tap or drag, like the source
@Composable
private fun Modifier.meloEditGesture(
    onTap: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onLog: (String) -> Unit = {}
): Modifier {
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    val latestOnLog by rememberUpdatedState(onLog)
    return pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(requireUnconsumed = false)
                val slop = awaitTouchSlopOrCancellation(down.id) { _, _ -> }
                if (slop == null) {
                    latestOnTap()
                } else {
                    latestOnDragStart()
                    var moves = 0
                    var total = Offset.Zero
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                            if (!change.pressed) break
                            val delta = change.position - change.previousPosition
                            if (delta != Offset.Zero) {
                                change.consume()
                                moves++
                                total += delta
                                latestOnDrag(delta)
                            }
                        }
                    } finally {
                        latestOnLog("DRAG-END moves=$moves total=${total.x},${total.y}")
                        latestOnDragEnd()
                    }
                }
            }
        }
    }
}

// Edit-mode wrapper for a button: tap to select, drag to move. The button
// itself renders disabled (no game input) underneath.
@Composable
private fun MeloEditableButton(
    def: MeloButtonDef,
    layout: MeloButtonLayout?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMove: (Offset) -> Unit,
    onEditEnd: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    var dragOffset by remember(def.id) { mutableStateOf(Offset.Zero) }
    var wrapperSize by remember(def.id) { mutableStateOf(IntSize.Zero) }
    Box(
        Modifier
            // Stored offset plus the live drag, so the element follows the finger.
            .offset {
                val base = layout?.offset ?: MeloOffset()
                IntOffset(
                    with(density) { base.x.dp.toPx().toInt() } + dragOffset.x.toInt(),
                    with(density) { base.y.dp.toPx().toInt() } + dragOffset.y.toInt()
                )
            }
            .scale(if (isSelected) 1.06f else 1f)
            .alpha(if (layout?.hidden == true) 0.35f else 1f)
            .onGloballyPositioned { wrapperSize = it.size }
            .meloEditGesture(
                onTap = {
                    MeloDiagLog.log(context, "TAP button=${def.id} trigger=${def.trigger} wrapper=${wrapperSize.width}x${wrapperSize.height}")
                    onSelect()
                    MeloHaptics.light(context)
                },
                onDragStart = {
                    MeloDiagLog.log(context, "DRAG-START button=${def.id} trigger=${def.trigger} wrapper=${wrapperSize.width}x${wrapperSize.height}")
                    onSelect()
                },
                onDrag = { dragAmount -> dragOffset += dragAmount },
                onDragEnd = {
                    onMove(dragOffset)
                    dragOffset = Offset.Zero
                    onEditEnd()
                },
                onLog = { msg -> MeloDiagLog.log(context, "button=${def.id} $msg") }
            ),
        contentAlignment = Alignment.Center
    ) {
        MeloSelectionRing(
            isSelected = isSelected,
            isCircular = !def.trigger,
            tint = Color.Blue
        ) {
            content()
        }
    }
}

// Edit-mode placeholder for a stick: dashed circle with a label. Drag to
// move, tap to select.
@Composable
private fun MeloEditableStick(
    isRight: Boolean,
    layout: MeloJoystickLayout,
    globalScale: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMove: (Offset) -> Unit,
    onEditEnd: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val frameDp = 160f * globalScale * layout.scale
    var dragOffset by remember(isRight) { mutableStateOf(Offset.Zero) }
    var wrapperSize by remember(isRight) { mutableStateOf(IntSize.Zero) }
    val stickId = if (isRight) "rightJoystick" else "leftJoystick"
    Box(
        Modifier
            .size(frameDp.dp)
            .offset {
                val base = layout.offset
                IntOffset(
                    with(density) { base.x.dp.toPx().toInt() } + dragOffset.x.toInt(),
                    with(density) { base.y.dp.toPx().toInt() } + dragOffset.y.toInt()
                )
            }
            .scale(if (isSelected) 1.04f else 1f)
            .alpha(if (layout.hidden) 0.35f else 1f)
            .onGloballyPositioned { wrapperSize = it.size }
            .meloEditGesture(
                onTap = {
                    MeloDiagLog.log(context, "TAP stick=$stickId wrapper=${wrapperSize.width}x${wrapperSize.height}")
                    onSelect()
                    MeloHaptics.light(context)
                },
                onDragStart = {
                    MeloDiagLog.log(context, "DRAG-START stick=$stickId wrapper=${wrapperSize.width}x${wrapperSize.height}")
                    onSelect()
                },
                onDrag = { dragAmount -> dragOffset += dragAmount },
                onDragEnd = {
                    onMove(dragOffset)
                    dragOffset = Offset.Zero
                    onEditEnd()
                },
                onLog = { msg -> MeloDiagLog.log(context, "stick=$stickId $msg") }
            ),
        contentAlignment = Alignment.Center
    ) {
        MeloSelectionRing(
            isSelected = isSelected,
            isCircular = true,
            tint = Color.Green
        ) {
            Box(
                Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.Gray.copy(alpha = 0.22f),
                        radius = size.minDimension / 2f
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.3f),
                        radius = size.minDimension / 2f,
                        style = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 6.dp.toPx()))
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BasicText(
                        text = if (isRight) "R" else "L",
                        style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                    )
                    BasicText(
                        text = if (isRight) "Right Stick" else "Left Stick",
                        style = TextStyle(color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }
    }
}

// The on-screen controller overlay. Structure follows the MeloNX
// ControllerView exactly: a bottom-anchored stack (Spacer on top, 16dp
// padding) with a portrait two-column layout and a landscape split-cluster
// layout, the D-pad / ABXY clusters overlaid on the sticks and fading out
// while a stick is in use. Orientation comes from the real layout size
// (BoxWithConstraints), not the configuration flag, because the activity
// handles configuration changes itself and the flag can go stale.
@Composable
fun MeloControllerView(
    modifier: Modifier = Modifier,
    layout: MeloLayoutConfig,
    globalScale: Float,
    opacity: Float,
    stickButtons: Boolean,
    slideEnabled: Boolean,
    dpadAsStick: Boolean,
    router: MeloTouchRouter,
    dpadPoint: MeloDpadPoint,
    onButtonPress: (MeloButtonDef) -> Unit,
    onButtonRelease: (MeloButtonDef) -> Unit,
    onStickPosition: (isRight: Boolean, x: Float, y: Float) -> Unit,
    onHapticSoft: () -> Unit,
    isEditing: Boolean = false,
    selectedButton: String? = null,
    selectedJoystick: String? = null,
    onSelectButton: (String?) -> Unit = {},
    onSelectJoystick: (String?) -> Unit = {},
    onButtonMoved: (String, Offset) -> Unit = { _, _ -> },
    onJoystickMoved: (String, Offset) -> Unit = { _, _ -> },
    onEditEnd: () -> Unit = {}
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .alpha(opacity)
    ) {
        val isPortrait = maxHeight > maxWidth
        // Fit the whole controller to the screen width. The MeloNX layout
        // is fixed-size, so a narrow screen or a large scale can push the
        // far cluster past the edge; shrink everything uniformly just
        // enough to fit, keeping the MeloNX proportions.
        val nominalWidth = 320f * globalScale + 30f
        val fitScale = ((maxWidth.value - 32f) / nominalWidth).coerceIn(0.2f, 1f)
        val scale = globalScale * fitScale
        var leftStickActive by remember { mutableStateOf(false) }
        var rightStickActive by remember { mutableStateOf(false) }

        val leftStickLayout = layout.joysticks["leftJoystick"] ?: MeloJoystickLayout()
        val rightStickLayout = layout.joysticks["rightJoystick"] ?: MeloJoystickLayout()

        @Composable
        fun button(def: MeloButtonDef, layout: MeloButtonLayout?, isSelected: Boolean, enabled: Boolean = true) {
            if (isEditing) {
                MeloEditableButton(
                    def = def,
                    layout = layout,
                    isSelected = isSelected,
                    onSelect = {
                        onSelectButton(if (isSelected) null else def.id)
                        onSelectJoystick(null)
                    },
                    onMove = { drag -> onButtonMoved(def.id, drag) },
                    onEditEnd = onEditEnd
                ) {
                    MeloButton(
                        def = def,
                        layout = layout,
                        globalScale = scale,
                        enabled = false,
                        slideEnabled = false,
                        dpadAsStick = false,
                        dpadPoint = dpadPoint,
                        router = router,
                        onPress = {},
                        onRelease = {},
                        onHapticSoft = {},
                        applyStoredOffset = false
                    )
                }
            } else {
                MeloButton(
                    def = def,
                    layout = layout,
                    globalScale = scale,
                    enabled = enabled,
                    slideEnabled = slideEnabled,
                    dpadAsStick = dpadAsStick,
                    dpadPoint = dpadPoint,
                    router = router,
                    onPress = onButtonPress,
                    onRelease = onButtonRelease,
                    onHapticSoft = onHapticSoft
                )
            }
        }

        @Composable
        fun shoulderRow(left: Boolean, layout: MeloLayoutConfig, scale: Float) {
            // MeloNX frames the shoulder row at 160x20 (the 40-tall triggers
            // overflow it); the 20-tall frame is what sets the vertical gap
            // to the stick cluster below.
            Box(
                Modifier
                    .width((160f * scale).dp)
                    .height((20f * scale).dp),
                contentAlignment = Alignment.Center
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((20f * fitScale).dp, Alignment.CenterHorizontally)) {
                    if (left) {
                        button(MeloButtonById.getValue("leftTrigger"), layout.buttons["leftTrigger"], selectedButton == "leftTrigger")
                        button(MeloButtonById.getValue("leftShoulder"), layout.buttons["leftShoulder"], selectedButton == "leftShoulder")
                    } else {
                        button(MeloButtonById.getValue("rightShoulder"), layout.buttons["rightShoulder"], selectedButton == "rightShoulder")
                        button(MeloButtonById.getValue("rightTrigger"), layout.buttons["rightTrigger"], selectedButton == "rightTrigger")
                    }
                }
            }
        }

        @Composable
        fun dpadCluster(layout: MeloLayoutConfig, scale: Float) {
            val hidden = !isEditing && leftStickActive && leftStickLayout.hide
            val targetAlpha = if (hidden) 0f else 1f
            val alpha by animateFloatAsState(targetValue = targetAlpha, animationSpec = tween(200), label = "dpadFade")
            Box(
                Modifier
                    .size((145f * scale).dp)
                    .alpha(alpha),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((7f * fitScale).dp, Alignment.CenterVertically)
                ) {
                    button(MeloButtonById.getValue("dPadUp"), layout.buttons["dPadUp"], selectedButton == "dPadUp", enabled = !hidden)
                    Row(horizontalArrangement = Arrangement.spacedBy((22f * fitScale).dp, Alignment.CenterHorizontally)) {
                        button(MeloButtonById.getValue("dPadLeft"), layout.buttons["dPadLeft"], selectedButton == "dPadLeft", enabled = !hidden)
                        Spacer(Modifier.width((22f * fitScale).dp))
                        button(MeloButtonById.getValue("dPadRight"), layout.buttons["dPadRight"], selectedButton == "dPadRight", enabled = !hidden)
                    }
                    button(MeloButtonById.getValue("dPadDown"), layout.buttons["dPadDown"], selectedButton == "dPadDown", enabled = !hidden)
                }
            }
        }

        @Composable
        fun abxyCluster(layout: MeloLayoutConfig, scale: Float) {
            val hidden = !isEditing && rightStickActive && rightStickLayout.hide
            val targetAlpha = if (hidden) 0f else 1f
            val alpha by animateFloatAsState(targetValue = targetAlpha, animationSpec = tween(200), label = "abxyFade")
            Box(
                Modifier
                    .size((145f * scale).dp)
                    .alpha(alpha),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((7f * fitScale).dp, Alignment.CenterVertically)
                ) {
                    button(MeloButtonById.getValue("X"), layout.buttons["X"], selectedButton == "X", enabled = !hidden)
                    Row(horizontalArrangement = Arrangement.spacedBy((22f * fitScale).dp, Alignment.CenterHorizontally)) {
                        button(MeloButtonById.getValue("Y"), layout.buttons["Y"], selectedButton == "Y", enabled = !hidden)
                        Spacer(Modifier.width((22f * fitScale).dp))
                        button(MeloButtonById.getValue("A"), layout.buttons["A"], selectedButton == "A", enabled = !hidden)
                    }
                    button(MeloButtonById.getValue("B"), layout.buttons["B"], selectedButton == "B", enabled = !hidden)
                }
            }
        }

        @Composable
        fun stickCluster(isRight: Boolean, stickLayout: MeloJoystickLayout, layout: MeloLayoutConfig, scale: Float) {
            val stickId = if (isRight) "rightJoystick" else "leftJoystick"
            val frameDp = 160f * scale * stickLayout.scale
            Box(
                Modifier.size(frameDp.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isEditing) {
                    MeloEditableStick(
                        isRight = isRight,
                        layout = stickLayout,
                        globalScale = scale,
                        isSelected = selectedJoystick == stickId,
                        onSelect = {
                            onSelectJoystick(if (selectedJoystick == stickId) null else stickId)
                            onSelectButton(null)
                        },
                        onMove = { drag -> onJoystickMoved(stickId, drag) },
                        onEditEnd = onEditEnd
                    )
                } else if (!stickLayout.hidden) {
                    MeloJoystick(
                        modifier = Modifier.fillMaxSize().offset {
                            IntOffset(
                                stickLayout.offset.x.dp.toPx().toInt(),
                                stickLayout.offset.y.dp.toPx().toInt()
                            )
                        },
                        alwaysShowBackground = stickLayout.background,
                        onPositionChanged = { x, y -> onStickPosition(isRight, x, y) },
                        onActiveChanged = { active ->
                            if (isRight) rightStickActive = active else leftStickActive = active
                        }
                    )
                }
                if (isRight) abxyCluster(layout, scale) else dpadCluster(layout, scale)
            }
        }

        @Composable
        fun minusPlusRow(layout: MeloLayoutConfig, scale: Float) {
            Row(
                horizontalArrangement = Arrangement.spacedBy((60f * fitScale).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy((8f * fitScale).dp), verticalAlignment = Alignment.CenterVertically) {
                    if (stickButtons) {
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(MeloButtonById.getValue("leftStick"), layout.buttons["leftStick"], selectedButton == "leftStick")
                        }
                    }
                    button(MeloButtonById.getValue("back"), layout.buttons["back"], selectedButton == "back")
                }
                Row(horizontalArrangement = Arrangement.spacedBy((8f * fitScale).dp), verticalAlignment = Alignment.CenterVertically) {
                    button(MeloButtonById.getValue("start"), layout.buttons["start"], selectedButton == "start")
                    if (stickButtons) {
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(MeloButtonById.getValue("rightStick"), layout.buttons["rightStick"], selectedButton == "rightStick")
                        }
                    }
                }
            }
        }

        @Composable
        fun centerButtons(layout: MeloLayoutConfig, scale: Float) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (stickButtons) {
                    Row(
                        modifier = Modifier.padding(top = (30f * fitScale).dp),
                        horizontalArrangement = Arrangement.spacedBy((50f * fitScale).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(MeloButtonById.getValue("leftStick"), layout.buttons["leftStick"], selectedButton == "leftStick")
                        }
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(MeloButtonById.getValue("rightStick"), layout.buttons["rightStick"], selectedButton == "rightStick")
                        }
                    }
                }
                Row(
                    modifier = Modifier.padding(bottom = (20f * fitScale).dp),
                    horizontalArrangement = Arrangement.spacedBy((50f * fitScale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    button(MeloButtonById.getValue("back"), layout.buttons["back"], selectedButton == "back")
                    button(MeloButtonById.getValue("start"), layout.buttons["start"], selectedButton == "start")
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            if (isPortrait) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy((20f * fitScale).dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy((30f * fitScale).dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy((15f * fitScale).dp)) {
                            shoulderRow(left = true, layout = layout, scale = scale)
                            stickCluster(isRight = false, stickLayout = leftStickLayout, layout = layout, scale = scale)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy((15f * fitScale).dp)) {
                            shoulderRow(left = false, layout = layout, scale = scale)
                            stickCluster(isRight = true, stickLayout = rightStickLayout, layout = layout, scale = scale)
                        }
                    }
                    minusPlusRow(layout = layout, scale = scale)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy((20f * fitScale).dp)) {
                        shoulderRow(left = true, layout = layout, scale = scale)
                        stickCluster(isRight = false, stickLayout = leftStickLayout, layout = layout, scale = scale)
                    }
                    Spacer(Modifier.weight(1f))
                    centerButtons(layout = layout, scale = scale)
                    Spacer(Modifier.weight(1f))
                    Column(verticalArrangement = Arrangement.spacedBy((20f * fitScale).dp)) {
                        shoulderRow(left = false, layout = layout, scale = scale)
                        stickCluster(isRight = true, stickLayout = rightStickLayout, layout = layout, scale = scale)
                    }
                }
            }
        }
    }
}
