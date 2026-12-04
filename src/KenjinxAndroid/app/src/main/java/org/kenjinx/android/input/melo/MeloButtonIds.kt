package org.kenjinx.android.input.melo

import android.util.Log
import org.kenjinx.android.GamePadButtonInputId

// D-pad direction for the four D-pad buttons
enum class MeloDpadDirection { Up, Down, Left, Right }

// How the button glyph is drawn
enum class MeloButtonKind { Letter, Dpad, Trigger, Minus, Plus, StickPress }

// One on-screen button: its MeloNX id (used as the layout key), how it looks,
// and which emulated input it drives. The guide (Home) button is not on the
// pad in MeloNX either; it only opens the in-game menu.
data class MeloButtonDef(
    val id: String,
    val kind: MeloButtonKind,
    val label: String,
    val small: Boolean,
    val trigger: Boolean,
    val dpadDirection: MeloDpadDirection?,
    val inputId: GamePadButtonInputId
)

// The 16 pad buttons, in the MeloNX button order
val MeloButtons: List<MeloButtonDef> = listOf(
    MeloButtonDef("A", MeloButtonKind.Letter, "A", small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.A),
    MeloButtonDef("B", MeloButtonKind.Letter, "B", small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.B),
    MeloButtonDef("X", MeloButtonKind.Letter, "X", small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.X),
    MeloButtonDef("Y", MeloButtonKind.Letter, "Y", small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.Y),
    MeloButtonDef("back", MeloButtonKind.Minus, "−", small = true, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.Minus),
    MeloButtonDef("start", MeloButtonKind.Plus, "+", small = true, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.Plus),
    MeloButtonDef("leftStick", MeloButtonKind.StickPress, "L3", small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.LeftStickButton),
    MeloButtonDef("rightStick", MeloButtonKind.StickPress, "R3", small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.RightStickButton),
    MeloButtonDef("leftShoulder", MeloButtonKind.Trigger, "L", small = false, trigger = true, dpadDirection = null, inputId = GamePadButtonInputId.LeftShoulder),
    MeloButtonDef("rightShoulder", MeloButtonKind.Trigger, "R", small = false, trigger = true, dpadDirection = null, inputId = GamePadButtonInputId.RightShoulder),
    MeloButtonDef("dPadUp", MeloButtonKind.Dpad, "", small = false, trigger = false, dpadDirection = MeloDpadDirection.Up, inputId = GamePadButtonInputId.DpadUp),
    MeloButtonDef("dPadDown", MeloButtonKind.Dpad, "", small = false, trigger = false, dpadDirection = MeloDpadDirection.Down, inputId = GamePadButtonInputId.DpadDown),
    MeloButtonDef("dPadLeft", MeloButtonKind.Dpad, "", small = false, trigger = false, dpadDirection = MeloDpadDirection.Left, inputId = GamePadButtonInputId.DpadLeft),
    MeloButtonDef("dPadRight", MeloButtonKind.Dpad, "", small = false, trigger = false, dpadDirection = MeloDpadDirection.Right, inputId = GamePadButtonInputId.DpadRight),
    MeloButtonDef("leftTrigger", MeloButtonKind.Trigger, "ZL", small = false, trigger = true, dpadDirection = null, inputId = GamePadButtonInputId.LeftTrigger),
    MeloButtonDef("rightTrigger", MeloButtonKind.Trigger, "ZR", small = false, trigger = true, dpadDirection = null, inputId = GamePadButtonInputId.RightTrigger)
)

val MeloButtonById: Map<String, MeloButtonDef> = MeloButtons.associateBy { it.id }

// Fail-soft lookup: a missing id returns a plain button instead of
// throwing, so a future button added to the view without a map entry
// cannot crash the controller on launch. The fallback drives no input.
fun meloButtonDef(id: String): MeloButtonDef {
    val known = MeloButtonById[id]
    if (known == null) {
        Log.w("MeloButton", "Unknown Melo button id: $id")
    }
    return known ?: MeloButtonDef(id, MeloButtonKind.Letter, id, small = false, trigger = false, dpadDirection = null, inputId = GamePadButtonInputId.None)
}

fun MeloButtonDef.isDpad(): Boolean = dpadDirection != null

// Base button size in dp, before the global and per-element scale
fun MeloButtonDef.baseSizeDp(): Pair<Float, Float> = when {
    trigger -> 70f to 40f
    small -> 35f to 35f
    else -> 45f to 45f
}
