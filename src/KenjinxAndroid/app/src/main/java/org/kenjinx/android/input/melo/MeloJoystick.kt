package org.kenjinx.android.input.melo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Analog stick. Same behaviour as the MeloNX stick: a drag anywhere in the
// frame moves the knob, the output is dead-zoned and sensitivity-scaled, and
// the knob springs back to the centre on release.
@Composable
fun MeloJoystick(
    modifier: Modifier = Modifier,
    alwaysShowBackground: Boolean,
    onPositionChanged: (Float, Float) -> Unit,
    onActiveChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val knobOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val knobScale = remember { Animatable(1f) }
    val ringScale = remember { Animatable(1f) }
    val backgroundAlpha = remember { Animatable(if (alwaysShowBackground) 1f else 0f) }
    var framePx by remember { mutableStateOf(0f) }
    var activePointerId by remember { mutableStateOf<PointerId?>(null) }
    var didHitEdge by remember { mutableStateOf(false) }
    val alwaysShowBackgroundState = rememberUpdatedState(alwaysShowBackground)
    // Keep the background in step with the setting while the stick is idle.
    LaunchedEffect(alwaysShowBackground) {
        if (activePointerId == null) {
            backgroundAlpha.animateTo(if (alwaysShowBackground) 1f else 0f, tween(150, easing = FastOutSlowInEasing))
        }
    }

    fun extendedRadiusPx(): Float {
        val boundary = if (framePx > 0f) framePx else 160f * density.density
        val knob = boundary * 0.2f
        return (boundary - knob) / 2f + knob / 2f
    }

    fun normalized(offset: Offset): Pair<Float, Float> {
        val radius = extendedRadiusPx()
        val rx = offset.x / radius
        val ry = offset.y / radius
        val magnitude = hypot(rx, ry)
        if (magnitude <= 0.08f) return 0f to 0f
        val scale = (magnitude - 0.08f) / (1f - 0.08f) / magnitude
        val x = (rx * scale * 1.2f).coerceIn(-1f, 1f)
        val y = (ry * scale * 1.2f).coerceIn(-1f, 1f)
        return x to y
    }

    fun clampOffset(raw: Offset): Offset {
        val radius = extendedRadiusPx()
        val distance = hypot(raw.x, raw.y)
        if (distance < radius) {
            didHitEdge = false
            return raw
        }
        val angle = atan2(raw.y, raw.x)
        if (!didHitEdge) {
            didHitEdge = true
            MeloHaptics.light(context)
        }
        return Offset(cos(angle) * radius, sin(angle) * radius)
    }

    fun beginTracking(center: Offset, position: Offset) {
        scope.launch { knobOffset.stop() }
        scope.launch { knobScale.animateTo(1.12f, tween(150, easing = FastOutSlowInEasing)) }
        scope.launch { ringScale.animateTo(1.08f, tween(150, easing = FastOutSlowInEasing)) }
        if (!alwaysShowBackgroundState.value) {
            scope.launch { backgroundAlpha.animateTo(1f, tween(150, easing = FastOutSlowInEasing)) }
        }
        didHitEdge = false
        val raw = position - center
        val clamped = clampOffset(raw)
        scope.launch { knobOffset.snapTo(clamped) }
        val (x, y) = normalized(clamped)
        onPositionChanged(x, y)
        onActiveChanged(true)
    }

    fun endTracking() {
        activePointerId = null
        scope.launch { knobScale.animateTo(1f, tween(150, easing = FastOutSlowInEasing)) }
        scope.launch { ringScale.animateTo(1f, tween(150, easing = FastOutSlowInEasing)) }
        if (!alwaysShowBackgroundState.value) {
            scope.launch { backgroundAlpha.animateTo(0f, tween(150, easing = FastOutSlowInEasing)) }
        }
        onPositionChanged(0f, 0f)
        onActiveChanged(false)
        scope.launch {
            knobOffset.animateTo(Offset.Zero, spring(dampingRatio = 0.69f, stiffness = 467f))
        }
    }

    // Centre the stick if it leaves the composition while held.
    DisposableEffect(Unit) {
        onDispose { endTracking() }
    }

    val knobDp = with(density) { (framePx * 0.20f).toDp() }

    Box(
        modifier = modifier
            .onSizeChanged { framePx = it.width.toFloat() }
            .pointerInput(Unit) {
                try {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val center = Offset(size.width / 2f, size.height / 2f)
                            when (event.type) {
                                PointerEventType.Press -> {
                                    if (activePointerId == null) {
                                        // Only a finger actually inside this
                                        // stick's frame: the event can also carry
                                        // a finger held on the other stick, and
                                        // taking it would steal that stick.
                                        val change = event.changes.firstOrNull { c ->
                                            c.pressed && !c.previousPressed &&
                                                c.position.x in 0f..size.width.toFloat() &&
                                                c.position.y in 0f..size.height.toFloat()
                                        }
                                        if (change != null) {
                                            activePointerId = change.id
                                            change.consume()
                                            beginTracking(center, change.position)
                                        }
                                    }
                                }
                                PointerEventType.Move -> {
                                    val id = activePointerId ?: continue
                                    val change = event.changes.firstOrNull { it.id == id } ?: continue
                                    if (!change.pressed) continue
                                    change.consume()
                                    val raw = change.position - center
                                    val clamped = clampOffset(raw)
                                    scope.launch { knobOffset.snapTo(clamped) }
                                    val (x, y) = normalized(clamped)
                                    onPositionChanged(x, y)
                                }
                                PointerEventType.Release -> {
                                    val id = activePointerId ?: continue
                                    val change = event.changes.firstOrNull { it.id == id } ?: continue
                                    // Only our own finger lifting ends the
                                    // stick: a Release event also carries the
                                    // fingers still held, and releasing on
                                    // their behalf is what made the stick slip
                                    // the moment a second finger touched.
                                    if (change.pressed) continue
                                    change.consume()
                                    endTracking()
                                }
                                else -> {}
                            }
                        }
                    }
                } finally {
                    endTracking()
                }
            }
    ) {
        // Background circle, visible while the stick is touched
        Box(
            Modifier
                .fillMaxSize()
                .alpha(backgroundAlpha.value)
                .background(Color.White.copy(alpha = 0.3f), CircleShape)
        )
        // Knob ring
        Box(
            Modifier
                .align(Alignment.Center)
                .offset {
                    IntOffset(knobOffset.value.x.toInt(), knobOffset.value.y.toInt())
                }
                .size(knobDp * 1.25f)
                .scale(ringScale.value)
                .background(Color.White.copy(alpha = 0.15f), CircleShape)
        )
        // Knob
        Box(
            Modifier
                .align(Alignment.Center)
                .offset {
                    IntOffset(knobOffset.value.x.toInt(), knobOffset.value.y.toInt())
                }
                .size(knobDp)
                .scale(knobScale.value)
                .shadow(4.dp, CircleShape)
                .background(Color(0.76f, 0.76f, 0.76f), CircleShape)
                .border(2.dp, Color.Black.copy(alpha = 0.40f), CircleShape)
        )
    }
}
