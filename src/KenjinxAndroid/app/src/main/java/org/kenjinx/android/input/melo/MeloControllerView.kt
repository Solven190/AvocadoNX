package org.kenjinx.android.input.melo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

// Edit gesture: one detector decides tap vs drag by movement only, so a
// slow press still taps and a drag moves from the first touch. The touch
// is claimed, so a button over a stick does not also move the stick.
@Composable
private fun Modifier.meloEditGesture(
    onTap: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit
): Modifier {
    val latestOnTap by rememberUpdatedState(onTap)
    val latestOnDragStart by rememberUpdatedState(onDragStart)
    val latestOnDrag by rememberUpdatedState(onDrag)
    val latestOnDragEnd by rememberUpdatedState(onDragEnd)
    return this.pointerInput(Unit) {
        val slop = viewConfiguration.touchSlop
        awaitEachGesture {
            val down = awaitFirstDown()
            if (down.isConsumed) return@awaitEachGesture
            down.consume()
            var accumulated = Offset.Zero
            var dragging = false
            try {
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id } ?: continue
                    if (event.type == PointerEventType.Cancel) {
                        // A system interruption commits a drag in progress
                        // rather than dropping it.
                        if (dragging) {
                            latestOnDragEnd()
                            dragging = false
                        }
                        break
                    }
                    if (change.isConsumed) {
                        if (dragging) {
                            latestOnDragEnd()
                            dragging = false
                        }
                        break
                    }
                    if (!change.pressed) {
                        change.consume()
                        if (dragging) latestOnDragEnd() else latestOnTap()
                        dragging = false
                        break
                    }
                    val delta = change.position - change.previousPosition
                    if (delta == Offset.Zero) continue
                    change.consume()
                    if (!dragging) {
                        accumulated += delta
                        if (accumulated.getDistance() > slop) {
                            dragging = true
                            latestOnDragStart()
                            latestOnDrag(accumulated)
                            accumulated = Offset.Zero
                        }
                    } else {
                        latestOnDrag(delta)
                    }
                }
            } finally {
                if (dragging) latestOnDragEnd()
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
    scale: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onDragStart: () -> Unit,
    onMove: (Offset) -> Unit,
    onEditEnd: () -> Unit,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val (baseW, baseH) = def.baseSizeDp()
    val elementScale = layout?.scale ?: 1f
    val sizeW = baseW * scale
    val sizeH = baseH * scale
    var dragOffset by remember(def.id) { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .requiredSize(sizeW.dp, sizeH.dp)
            // Stored offset plus the live drag, so the element follows the finger.
            .offset {
                val base = layout?.offset ?: MeloOffset()
                IntOffset(
                    with(density) { base.x.dp.toPx().toInt() } + dragOffset.x.toInt(),
                    with(density) { base.y.dp.toPx().toInt() } + dragOffset.y.toInt()
                )
            }
            .scale(elementScale * (if (isSelected) 1.06f else 1f))
            .alpha(if (layout?.hidden == true) 0.35f else 1f)
            .meloEditGesture(
                onTap = {
                    onSelect()
                    MeloHaptics.light(context)
                },
                onDragStart = { onDragStart() },
                onDrag = { dragAmount -> dragOffset += dragAmount },
                onDragEnd = {
                    onMove(dragOffset)
                    dragOffset = Offset.Zero
                    onEditEnd()
                }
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
    onDragStart: () -> Unit,
    onMove: (Offset) -> Unit,
    onEditEnd: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val frameDp = 160f * globalScale * layout.scale
    var dragOffset by remember(isRight) { mutableStateOf(Offset.Zero) }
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
            .meloEditGesture(
                onTap = {
                    onSelect()
                    MeloHaptics.light(context)
                },
                onDragStart = { onDragStart() },
                onDrag = { dragAmount -> dragOffset += dragAmount },
                onDragEnd = {
                    onMove(dragOffset)
                    dragOffset = Offset.Zero
                    onEditEnd()
                }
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
    inspectedButton: String? = null,
    inspectedJoystick: String? = null,
    onSelectButton: (String?) -> Unit = {},
    onSelectJoystick: (String?) -> Unit = {},
    onDragStartButton: (String) -> Unit = {},
    onDragStartJoystick: (String) -> Unit = {},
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
        // enough to fit, keeping the MeloNX proportions. Cap by height
        // too: a large scale can push the far cluster past the top edge
        // in landscape, and the portrait stack past the bottom edge.
        val nominalWidth = 320f * globalScale + 30f
        val widthFit = ((maxWidth.value - 32f) / nominalWidth).coerceIn(0.2f, 1f)
        val heightFit = if (isPortrait) {
            val minusPlus = if (stickButtons) 45f * globalScale + 32f else 35f * globalScale
            (maxHeight.value - 32f) / (180f * globalScale + 15f + 20f + minusPlus)
        } else {
            (maxHeight.value - 32f) / (180f * globalScale + 20f)
        }
        val fitScale = minOf(widthFit, heightFit).coerceIn(0.2f, 1f)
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
                    scale = scale,
                    isSelected = isSelected,
                    onSelect = {
                        onSelectButton(if (inspectedButton == def.id) null else def.id)
                    },
                    onDragStart = { onDragStartButton(def.id) },
                    onMove = { drag -> onButtonMoved(def.id, drag) },
                    onEditEnd = onEditEnd
                ) {
                    MeloButton(
                        def = def,
                        // The wrapper already scales visually by the
                        // element scale, so the button itself must not.
                        layout = layout?.copy(scale = 1f),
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
                        button(meloButtonDef("leftTrigger"), layout.buttons["leftTrigger"], selectedButton == "leftTrigger")
                        button(meloButtonDef("leftShoulder"), layout.buttons["leftShoulder"], selectedButton == "leftShoulder")
                    } else {
                        button(meloButtonDef("rightShoulder"), layout.buttons["rightShoulder"], selectedButton == "rightShoulder")
                        button(meloButtonDef("rightTrigger"), layout.buttons["rightTrigger"], selectedButton == "rightTrigger")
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
                    button(meloButtonDef("dPadUp"), layout.buttons["dPadUp"], selectedButton == "dPadUp", enabled = !hidden)
                    Row(
                        modifier = Modifier.width((45f * scale * 2 + 66f * fitScale).dp),
                        horizontalArrangement = Arrangement.spacedBy((22f * fitScale).dp, Alignment.CenterHorizontally)
                    ) {
                        button(meloButtonDef("dPadLeft"), layout.buttons["dPadLeft"], selectedButton == "dPadLeft", enabled = !hidden)
                        Spacer(Modifier.width((22f * fitScale).dp))
                        button(meloButtonDef("dPadRight"), layout.buttons["dPadRight"], selectedButton == "dPadRight", enabled = !hidden)
                    }
                    button(meloButtonDef("dPadDown"), layout.buttons["dPadDown"], selectedButton == "dPadDown", enabled = !hidden)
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
                    button(meloButtonDef("X"), layout.buttons["X"], selectedButton == "X", enabled = !hidden)
                    Row(
                        modifier = Modifier.width((45f * scale * 2 + 66f * fitScale).dp),
                        horizontalArrangement = Arrangement.spacedBy((22f * fitScale).dp, Alignment.CenterHorizontally)
                    ) {
                        button(meloButtonDef("Y"), layout.buttons["Y"], selectedButton == "Y", enabled = !hidden)
                        Spacer(Modifier.width((22f * fitScale).dp))
                        button(meloButtonDef("A"), layout.buttons["A"], selectedButton == "A", enabled = !hidden)
                    }
                    button(meloButtonDef("B"), layout.buttons["B"], selectedButton == "B", enabled = !hidden)
                }
            }
        }

        @Composable
        fun stickCluster(isRight: Boolean, stickLayout: MeloJoystickLayout, layout: MeloLayoutConfig, scale: Float) {
            val stickId = if (isRight) "rightJoystick" else "leftJoystick"
            val frameDp = 160f * scale * stickLayout.scale
            // Fixed 160dp layout slot (MeloNX: frame 160, the scale is
            // visual only); the scaled stick and cluster sit centred
            // inside it, so the cluster centre is scale-independent.
            Box(
                Modifier.size(160.dp),
                contentAlignment = Alignment.Center
            ) {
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
                            onSelectJoystick(if (inspectedJoystick == stickId) null else stickId)
                        },
                        onDragStart = { onDragStartJoystick(stickId) },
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
                            button(meloButtonDef("leftStick"), layout.buttons["leftStick"], selectedButton == "leftStick")
                        }
                    }
                    button(meloButtonDef("back"), layout.buttons["back"], selectedButton == "back")
                }
                Row(horizontalArrangement = Arrangement.spacedBy((8f * fitScale).dp), verticalAlignment = Alignment.CenterVertically) {
                    button(meloButtonDef("start"), layout.buttons["start"], selectedButton == "start")
                    if (stickButtons) {
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(meloButtonDef("rightStick"), layout.buttons["rightStick"], selectedButton == "rightStick")
                        }
                    }
                }
            }
        }

        @Composable
        fun centerButtons(layout: MeloLayoutConfig, scale: Float, modifier: Modifier = Modifier) {
            Column(
                modifier = modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy((8f * fitScale).dp)
            ) {
                if (stickButtons) {
                    Row(
                        modifier = Modifier.padding(top = (30f * fitScale).dp),
                        horizontalArrangement = Arrangement.spacedBy((50f * fitScale).dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(meloButtonDef("leftStick"), layout.buttons["leftStick"], selectedButton == "leftStick")
                        }
                        Spacer(Modifier.weight(1f))
                        Box(Modifier.padding((16f * fitScale).dp)) {
                            button(meloButtonDef("rightStick"), layout.buttons["rightStick"], selectedButton == "rightStick")
                        }
                    }
                }
                Row(
                    modifier = Modifier.padding(bottom = (20f * fitScale).dp),
                    horizontalArrangement = Arrangement.spacedBy((50f * fitScale).dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    button(meloButtonDef("back"), layout.buttons["back"], selectedButton == "back")
                    Spacer(Modifier.weight(1f))
                    button(meloButtonDef("start"), layout.buttons["start"], selectedButton == "start")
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((15f * fitScale).dp)
                        ) {
                            shoulderRow(left = true, layout = layout, scale = scale)
                            stickCluster(isRight = false, stickLayout = leftStickLayout, layout = layout, scale = scale)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy((15f * fitScale).dp)
                        ) {
                            shoulderRow(left = false, layout = layout, scale = scale)
                            stickCluster(isRight = true, stickLayout = rightStickLayout, layout = layout, scale = scale)
                        }
                    }
                    minusPlusRow(layout = layout, scale = scale)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((20f * fitScale).dp)
                    ) {
                        shoulderRow(left = true, layout = layout, scale = scale)
                        stickCluster(isRight = false, stickLayout = leftStickLayout, layout = layout, scale = scale)
                    }
                    Spacer(Modifier.weight(1f))
                    centerButtons(layout = layout, scale = scale, modifier = Modifier.weight(if (stickButtons) 3.0f else 1.7f))
                    Spacer(Modifier.weight(1f))
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy((20f * fitScale).dp)
                    ) {
                        shoulderRow(left = false, layout = layout, scale = scale)
                        stickCluster(isRight = true, stickLayout = rightStickLayout, layout = layout, scale = scale)
                    }
                }
            }
        }
    }
}
