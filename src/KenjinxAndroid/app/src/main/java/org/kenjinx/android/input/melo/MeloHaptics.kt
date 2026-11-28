package org.kenjinx.android.input.melo

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator

// Short ticks for the touch controls. Soft fires on a button press or a
// toggle flip; light fires on selecting an element and on the stick edge.
object MeloHaptics {
    fun soft(context: Context) {
        tick(context, VibrationEffect.EFFECT_CLICK)
    }

    fun light(context: Context) {
        tick(context, VibrationEffect.EFFECT_TICK)
    }

    private fun tick(context: Context, effectId: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val vibrator = context.getSystemService(Vibrator::class.java) ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            vibrator.vibrate(VibrationEffect.createPredefined(effectId))
        }
    }
}
