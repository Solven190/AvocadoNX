package org.kenjinx.android.input.melo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.max

// Central touch router. Owns the press for each active pointer and, while a
// finger slides, moves the press to the nearest eligible button under it.
class MeloTouchRouter {
    private class Target(
        val id: String,
        var bounds: Rect,
        var isCircular: Boolean,
        var acceptsSlide: Boolean,
        var slideable: Boolean,
        var onPress: () -> Unit,
        var onRelease: () -> Unit
    )

    private val targets = mutableMapOf<String, Target>()
    private val owners = mutableMapOf<PointerId, String>()
    private val tracked = mutableSetOf<PointerId>()
    private val pressCounts = mutableMapOf<String, Int>()

    fun register(
        id: String,
        bounds: Rect,
        isCircular: Boolean,
        acceptsSlide: Boolean,
        slideable: Boolean,
        onPress: () -> Unit,
        onRelease: () -> Unit
    ) {
        val existing = targets[id]
        if (existing != null) {
            existing.bounds = bounds
            existing.isCircular = isCircular
            existing.acceptsSlide = acceptsSlide
            existing.slideable = slideable
            existing.onPress = onPress
            existing.onRelease = onRelease
        } else {
            targets[id] = Target(id, bounds, isCircular, acceptsSlide, slideable, onPress, onRelease)
        }
    }

    fun unregister(id: String) {
        releaseAllFor(id)
        targets.remove(id)
    }

    // Release every pointer owned by this button and clear the count.
    // Safe to call when nothing is owned.
    fun releaseAllFor(id: String) {
        val owned = owners.filter { it.value == id }.keys.toList()
        if (owned.isEmpty()) return
        for (pointer in owned) {
            owners.remove(pointer)
            tracked.remove(pointer)
        }
        pressCounts.remove(id)
        targets[id]?.onRelease?.invoke()
    }

    fun press(pointerId: PointerId, id: String) {
        val current = owners[pointerId]
        if (current == id) return
        if (current != null) releaseOwned(current)
        owners[pointerId] = id
        tracked.add(pointerId)
        val count = (pressCounts[id] ?: 0) + 1
        pressCounts[id] = count
        if (count == 1) targets[id]?.onPress?.invoke()
    }

    fun move(pointerId: PointerId, positionInRoot: Offset, slideEnabled: Boolean) {
        if (!slideEnabled || !tracked.contains(pointerId)) return
        val current = owners[pointerId]
        val next = targetAt(positionInRoot)
        if (next == current) return
        if (current != null) {
            releaseOwned(current)
            owners.remove(pointerId)
        }
        if (next != null) {
            owners[pointerId] = next
            val count = (pressCounts[next] ?: 0) + 1
            pressCounts[next] = count
            if (count == 1) targets[next]?.onPress?.invoke()
        }
    }

    fun release(pointerId: PointerId) {
        tracked.remove(pointerId)
        val owner = owners.remove(pointerId) ?: return
        releaseOwned(owner)
    }

    private fun releaseOwned(owner: String) {
        val count = (pressCounts[owner] ?: 0) - 1
        if (count <= 0) {
            pressCounts.remove(owner)
            targets[owner]?.onRelease?.invoke()
        } else {
            pressCounts[owner] = count
        }
    }

    fun owns(pointerId: PointerId): Boolean = tracked.contains(pointerId)

    private fun targetAt(position: Offset): String? {
        var best: String? = null
        var bestScore = Float.MAX_VALUE
        for ((id, target) in targets) {
            if (!target.slideable) continue
            val b = target.bounds
            if (b.width <= 0f || b.height <= 0f) continue
            val nx = (position.x - b.center.x) / (b.width / 2f)
            val ny = (position.y - b.center.y) / (b.height / 2f)
            val score = if (target.isCircular) hypot(nx, ny) else max(kotlin.math.abs(nx), kotlin.math.abs(ny))
            if (score <= 1f && score < bestScore) {
                bestScore = score
                best = id
            }
        }
        return best
    }
}

// Tracks the D-pad buttons currently held while D-pad-as-stick is on and
// emits the resulting left-stick vector at full deflection.
class MeloDpadPoint(
    private val onStick: (Float, Float) -> Unit
) {
    private val pressed = mutableSetOf<MeloDpadDirection>()

    fun pressed(direction: MeloDpadDirection) {
        pressed.add(direction)
        recompute()
    }

    fun released(direction: MeloDpadDirection) {
        pressed.remove(direction)
        recompute()
    }

    fun contains(direction: MeloDpadDirection): Boolean = pressed.contains(direction)

    private fun recompute() {
        val y = when {
            pressed.contains(MeloDpadDirection.Up) -> -1f
            pressed.contains(MeloDpadDirection.Down) -> 1f
            else -> 0f
        }
        val x = when {
            pressed.contains(MeloDpadDirection.Left) -> -1f
            pressed.contains(MeloDpadDirection.Right) -> 1f
            else -> 0f
        }
        onStick(x, y)
    }
}

// The glyph drawn on a button. Matches the MeloNX reference: a light disc
// behind a dark glyph (the reference buttons are near-white with dark
// letters and triangles, not dark discs with white glyphs). Font padding
// is off so a single glyph sits exactly on the disc centre.
@Composable
private fun MeloButtonIcon(def: MeloButtonDef, sizeDp: Float) {
    val dark = Color.Black.copy(alpha = 0.75f)
    val noPadding = PlatformTextStyle(includeFontPadding = false)
    when (def.kind) {
        MeloButtonKind.Letter -> {
            BasicText(
                text = def.label,
                style = TextStyle(color = dark, fontSize = (sizeDp * 0.6f).sp, fontWeight = FontWeight.Bold, platformStyle = noPadding)
            )
        }
        MeloButtonKind.Minus -> {
            BasicText(
                text = def.label,
                style = TextStyle(color = dark, fontSize = (sizeDp * 0.62f).sp, fontWeight = FontWeight.Bold, platformStyle = noPadding)
            )
        }
        MeloButtonKind.Plus -> {
            BasicText(
                text = def.label,
                style = TextStyle(color = dark, fontSize = (sizeDp * 0.62f).sp, fontWeight = FontWeight.Bold, platformStyle = noPadding)
            )
        }
        MeloButtonKind.Dpad -> {
            // Reference triangles are short and wide at the base, not long
            // and narrow: Up/Down are wider than tall, Left/Right taller
            // than wide. A long triangle pokes out of the disc.
            val (tw, th) = when (def.dpadDirection) {
                MeloDpadDirection.Up, MeloDpadDirection.Down -> 0.36f to 0.32f
                MeloDpadDirection.Left, MeloDpadDirection.Right -> 0.32f to 0.36f
                null -> 0.36f to 0.36f
            }
            Canvas(Modifier.size((sizeDp * tw).dp, (sizeDp * th).dp)) {
                val w = size.width
                val h = size.height
                val path = Path().apply {
                    when (def.dpadDirection) {
                        MeloDpadDirection.Up -> {
                            moveTo(w / 2f, 0f); lineTo(w, h); lineTo(0f, h); close()
                        }
                        MeloDpadDirection.Down -> {
                            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w / 2f, h); close()
                        }
                        MeloDpadDirection.Left -> {
                            moveTo(w, 0f); lineTo(w, h); lineTo(0f, h / 2f); close()
                        }
                        MeloDpadDirection.Right -> {
                            moveTo(0f, 0f); lineTo(w, h / 2f); lineTo(0f, h); close()
                        }
                        null -> {}
                    }
                }
                drawPath(path, dark)
            }
        }
        MeloButtonKind.Trigger -> {
            BasicText(
                text = def.label,
                style = TextStyle(color = dark, fontSize = (sizeDp * 0.55f).sp, fontWeight = FontWeight.Bold, platformStyle = noPadding)
            )
        }
        MeloButtonKind.StickPress -> {
            // The stick-press label, so the button reads L3 / R3
            BasicText(
                text = def.label,
                style = TextStyle(color = dark, fontSize = (sizeDp * 0.40f).sp, fontWeight = FontWeight.Bold, platformStyle = noPadding)
            )
        }
    }
}

// Arched trigger outline: ZL/ZR arch on top, L/R arch on bottom.
private fun meloTriggerPath(w: Float, h: Float, inset: Float, r: Float, topArch: Boolean): Path {
    val left = inset
    val top = inset
    val right = w - inset
    val bottom = h - inset
    val k = r * 4f / 3f
    return Path().apply {
        if (topArch) {
            moveTo(left, bottom - r)
            quadraticTo(left, bottom, left + r, bottom)
            lineTo(right - r, bottom)
            quadraticTo(right, bottom, right, bottom - r)
            lineTo(right, top + r)
            cubicTo(right, top + r - k, left, top + r - k, left, top + r)
            lineTo(left, bottom - r)
            close()
        } else {
            moveTo(left, top + r)
            quadraticTo(left, top, left + r, top)
            lineTo(right - r, top)
            quadraticTo(right, top, right, top + r)
            lineTo(right, bottom - r)
            cubicTo(right, bottom - r + k, left, bottom - r + k, left, bottom - r)
            lineTo(left, top + r)
            close()
        }
    }
}

// One on-screen button. Handles its own touch (circular hit-test for round
// buttons), toggle latching, slide/roll via the shared router, and the
// D-pad-as-stick routing. Rendering matches MeloNX: a light disc behind a
// dark glyph, dimmer while pressed. The touch layer is 1.25x the button,
// like MeloNX where the touch view is 1.25x, so the whole disc is tappable.
@Composable
fun MeloButton(
    def: MeloButtonDef,
    modifier: Modifier = Modifier,
    layout: MeloButtonLayout?,
    globalScale: Float,
    enabled: Boolean,
    slideEnabled: Boolean,
    dpadAsStick: Boolean,
    dpadPoint: MeloDpadPoint,
    router: MeloTouchRouter,
    onPress: (MeloButtonDef) -> Unit,
    onRelease: (MeloButtonDef) -> Unit,
    onHapticSoft: () -> Unit,
    applyStoredOffset: Boolean = true
) {
    val (baseW, baseH) = def.baseSizeDp()
    val elementScale = layout?.scale ?: 1f
    val sizeW = baseW * globalScale
    val sizeH = baseH * globalScale
    val isToggle = layout?.toggle ?: false
    val isHidden = layout?.hidden ?: false
    val enabledState = rememberUpdatedState(enabled)

    var isPressed by remember(def.id) { mutableStateOf(false) }
    var toggleState by remember(def.id) { mutableStateOf(false) }
    var positionInRoot by remember(def.id) { mutableStateOf(Offset.Zero) }
    var boundsInRoot by remember(def.id) { mutableStateOf(Rect.Zero) }

    fun sendPress() {
        if (dpadAsStick && def.isDpad() && def.dpadDirection != null) {
            dpadPoint.pressed(def.dpadDirection)
        } else {
            onPress(def)
        }
    }

    fun sendRelease() {
        if (def.isDpad() && def.dpadDirection != null && dpadPoint.contains(def.dpadDirection)) {
            dpadPoint.released(def.dpadDirection)
        } else {
            onRelease(def)
        }
    }

    fun handlePress() {
        if (isToggle || toggleState) {
            toggleState = !toggleState
            isPressed = toggleState
            if (toggleState) sendPress() else sendRelease()
            onHapticSoft()
        } else {
            if (isPressed) return
            isPressed = true
            sendPress()
            onHapticSoft()
        }
    }

    fun handleRelease() {
        if (toggleState || !isPressed) return
        isPressed = false
        sendRelease()
    }

    // Release any held press if the button leaves the composition
    androidx.compose.runtime.DisposableEffect(def.id) {
        onDispose {
            if (isPressed) {
                toggleState = false
                isPressed = false
                sendRelease()
            }
            router.unregister(def.id)
        }
    }

    val isCircular = !def.trigger
    val acceptsSlide = slideEnabled && !isToggle
    // Register the button with the router on every composition, so a
    // Settings toggle or the cluster fade reaches the router even when
    // the button does not move.
    SideEffect {
        router.register(
            id = def.id,
            bounds = boundsInRoot,
            isCircular = isCircular,
            acceptsSlide = acceptsSlide,
            slideable = enabled && !isHidden && acceptsSlide,
            onPress = { handlePress() },
            onRelease = { handleRelease() }
        )
    }
    // The stored offset is in dp (MeloNX points); IntOffset takes pixels
    val density = LocalDensity.current

    // Layout footprint is the 1.0x button size; the touch + visual layer
    // inside is 1.25x and centred, so the whole disc is tappable without
    // changing the spacing (MeloNX: layout frame 1.0x, touch view 1.25x).
    // requiredSize keeps the natural size inside tight parents.
    Box(
        modifier = modifier
            .requiredSize(sizeW.dp, sizeH.dp)
            .scale(elementScale)
            .offset {
                // In edit mode the wrapper applies the combined
                // saved + drag offset, so the stored offset must not
                // be applied a second time here.
                if (!applyStoredOffset) {
                    androidx.compose.ui.unit.IntOffset.Zero
                } else {
                    val off = layout?.offset ?: MeloOffset()
                    androidx.compose.ui.unit.IntOffset(
                        with(density) { off.x.dp.toPx().toInt() },
                        with(density) { off.y.dp.toPx().toInt() }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .requiredSize((sizeW * 1.25f).dp, (sizeH * 1.25f).dp)
                .alpha(if (isHidden) 0f else 1f)
                .onGloballyPositioned { coords ->
                    // Play mode only: in edit mode the router is unused, and
                    // updating this state on every drag frame would thrash
                    // the editor.
                    if (!enabled) return@onGloballyPositioned
                    positionInRoot = coords.positionInRoot()
                    boundsInRoot = coords.boundsInRoot()
                }
                .pointerInput(def.id, slideEnabled, isToggle, dpadAsStick) {
                    awaitPointerEventScope {
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Press -> {
                                        if (!enabledState.value) continue
                                        // Only the finger that just went down: an
                                        // event can also carry a finger already
                                        // held on another button, and taking it
                                        // would steal that button's press.
                                        for (change in event.changes) {
                                            if (!change.pressed || change.previousPressed) continue
                                            // Circular hit-test: taps in the corners do not count
                                            if (isCircular) {
                                                val nx = (change.position.x - size.width / 2f) / (size.width / 2f)
                                                val ny = (change.position.y - size.height / 2f) / (size.height / 2f)
                                                if (hypot(nx, ny) > 1f) continue
                                            }
                                            change.consume()
                                            router.press(change.id, def.id)
                                        }
                                    }
                                    PointerEventType.Move -> {
                                        for (change in event.changes) {
                                            if (!change.pressed) continue
                                            if (!router.owns(change.id)) continue
                                            val rootPos = positionInRoot + change.position
                                            router.move(change.id, rootPos, slideEnabled)
                                            change.consume()
                                        }
                                    }
                                    PointerEventType.Release -> {
                                        for (change in event.changes) {
                                            // Only a finger that actually lifted
                                            // releases: a Release event also
                                            // carries the fingers still held,
                                            // and releasing them is what made a
                                            // held button drop when a second
                                            // finger touched.
                                            if (change.pressed) continue
                                            if (!router.owns(change.id)) continue
                                            router.release(change.id)
                                            change.consume()
                                        }
                                    }
                                    PointerEventType.Cancel -> {
                                        for (change in event.changes) {
                                            if (!router.owns(change.id)) continue
                                            router.release(change.id)
                                            change.consume()
                                        }
                                    }
                                    else -> {}
                                }
                            }
                        } finally {
                            router.releaseAllFor(def.id)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            // Disc, light like the reference, with a dark outline like the
            // reference buttons. Stick-press is a filled disc; the dot
            // comes from the glyph below.
            val disc = Color.White.copy(alpha = 0.9f)
            val triggerDisc = Color(0.77f, 0.77f, 0.77f)
            val outline = Color.Black.copy(alpha = 0.40f)
            when {
                def.trigger -> {
                    // Arched like the reference: ZL/ZR arch on top, L/R on bottom.
                    Canvas(Modifier.size((sizeW * 1.25f * 0.77f).dp, (sizeH * 1.25f).dp)) {
                        val strokePx = 2.dp.toPx()
                        val r = 14.dp.toPx()
                        val path = meloTriggerPath(size.width, size.height, strokePx / 2f, r, def.label == "ZL" || def.label == "ZR")
                        drawPath(path, triggerDisc)
                        drawPath(path, outline, style = Stroke(width = strokePx))
                    }
                }
                def.kind == MeloButtonKind.StickPress -> {
                    Box(Modifier.fillMaxSize().background(disc, CircleShape).border(2.dp, outline, CircleShape))
                }
                else -> {
                    Box(Modifier.fillMaxSize().background(disc, CircleShape).border(2.dp, outline, CircleShape))
                }
            }
            // Glyph, dimmer while pressed
            Box(
                Modifier.alpha(if (isPressed) 0.6f else 0.8f),
                contentAlignment = Alignment.Center
            ) {
                MeloButtonIcon(def, if (def.trigger) sizeH else sizeW)
            }
        }
    }
}
