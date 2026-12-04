package org.kenjinx.android.input.melo

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import org.kenjinx.android.GamePadButtonInputId
import org.kenjinx.android.IGameController
import org.kenjinx.android.KenjinxNative
import org.kenjinx.android.viewmodels.MainViewModel
import org.kenjinx.android.viewmodels.QuickSettings

// Default on-screen controller. Pure Compose overlay, no RadialGamePad.
// Input goes through the same KenjinxNative gamepad calls as the other
// layouts; only the button ids are translated to this app's ordinals.
class GameControllerMelo(var activity: Activity) : IGameController {

    private val visibleState = mutableStateOf(true)
    var controllerId: Int = -1

    override val isVisible: Boolean
        get() = visibleState.value

    override fun setVisible(isVisible: Boolean) {
        visibleState.value = isVisible
        if (isVisible) connect()
    }

    override fun connect() {
        if (controllerId == -1)
            controllerId = KenjinxNative.inputConnectGamepad(0)
    }

    private fun ensureConnected() {
        if (controllerId == -1)
            controllerId = KenjinxNative.inputConnectGamepad(0)
    }

    fun pressButton(def: MeloButtonDef) {
        if (def.inputId == GamePadButtonInputId.None) return
        ensureConnected()
        KenjinxNative.inputSetButtonPressed(def.inputId.ordinal, controllerId)
    }

    fun releaseButton(def: MeloButtonDef) {
        if (def.inputId == GamePadButtonInputId.None) return
        ensureConnected()
        KenjinxNative.inputSetButtonReleased(def.inputId.ordinal, controllerId)
    }

    fun setStick(isRight: Boolean, x: Float, y: Float) {
        ensureConnected()
        KenjinxNative.inputSetStickAxis(if (isRight) 2 else 1, x, -y, controllerId)
    }

    companion object {
        @Composable
        fun Compose(viewModel: MainViewModel) {
            val context = LocalContext.current
            val controller = remember { GameControllerMelo(viewModel.activity) }

            LaunchedEffect(controller) {
                viewModel.setGameController(controller)
                controller.setVisible(QuickSettings.forGameplay(viewModel.activity).useVirtualController)
            }

            val qs = QuickSettings.forGameplay(viewModel.activity)
            val gameId = viewModel.loadGameModel.value?.titleId
            var layout by remember(gameId) { mutableStateOf(MeloLayoutStore.load(context, gameId)) }
            // Read the scale fresh every composition, so a size changed in
            // Settings applies as soon as the game view recomposes.
            val scale = qs.meloControllerScale
            val router = remember { MeloTouchRouter() }
            val dpadPoint = remember(controller) {
                MeloDpadPoint(onStick = { x, y -> controller.setStick(false, x, y) })
            }

            // Reload the layout and the scale when the controller becomes
            // visible, so edits saved from Settings apply without
            // restarting the game.
            LaunchedEffect(controller.isVisible) {
                if (controller.isVisible) {
                    layout = MeloLayoutStore.load(context, gameId)
                }
            }

            if (!controller.isVisible) return

            MeloControllerView(
                layout = layout,
                globalScale = scale,
                opacity = qs.meloControllerOpacity,
                stickButtons = qs.meloStickButtons,
                slideEnabled = qs.meloButtonSlide,
                dpadAsStick = qs.meloJoystickDpad,
                router = router,
                dpadPoint = dpadPoint,
                onButtonPress = { def -> controller.pressButton(def) },
                onButtonRelease = { def -> controller.releaseButton(def) },
                onStickPosition = { isRight, x, y -> controller.setStick(isRight, x, y) },
                onHapticSoft = { MeloHaptics.soft(context) }
            )
        }
    }
}
