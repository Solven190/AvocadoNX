package org.kenjinx.android.cheats

import android.content.Context
import androidx.core.content.edit

class CheatPrefs(private val context: Context) {
    private fun key(titleId: String) = "cheats_$titleId"
    private val prefs get() = context.getSharedPreferences("cheats", Context.MODE_PRIVATE)

    // Stored keys are section names. Legacy keys embed the build ID ("<16 hex>-<name>").
    private fun stripBuildIdPrefix(stored: String): String {
        return if (stored.length > 17 && stored[16] == '-' && isBuildIdStem(stored.substring(0, 16))) {
            stored.substring(17)
        } else {
            stored
        }
    }

    fun getEnabled(titleId: String): MutableSet<String> {
        return prefs.getStringSet(key(titleId), emptySet())
            ?.map { stripBuildIdPrefix(it) }?.toMutableSet() ?: mutableSetOf()
    }

    fun setEnabled(titleId: String, keys: Set<String>) {
        prefs.edit { putStringSet(key(titleId), keys.map { stripBuildIdPrefix(it) }.toSet()) }
    }
}
