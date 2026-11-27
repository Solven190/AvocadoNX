package org.kenjinx.android

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager

object AppLocale {
    const val SYSTEM_DEFAULT = ""
    const val PREF_KEY = "app_language"

    val supportedTags = listOf("en", "hi", "bn", "ur", "id", "fa", "vi", "nl", "ro", "cs", "sv")

    fun nameKey(tag: String): Int = when (tag) {
        "en" -> R.string.language_name_en
        "hi" -> R.string.language_name_hi
        "bn" -> R.string.language_name_bn
        "ur" -> R.string.language_name_ur
        "id" -> R.string.language_name_id
        "fa" -> R.string.language_name_fa
        "vi" -> R.string.language_name_vi
        "nl" -> R.string.language_name_nl
        "ro" -> R.string.language_name_ro
        "cs" -> R.string.language_name_cs
        "sv" -> R.string.language_name_sv
        else -> R.string.language_name_en
    }

    fun currentTag(context: Context): String =
        PreferenceManager.getDefaultSharedPreferences(context).getString(PREF_KEY, SYSTEM_DEFAULT) ?: SYSTEM_DEFAULT

    fun applySavedLocale(context: Context) {
        applyTag(currentTag(context))
    }

    fun setLocale(context: Context, tag: String) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(PREF_KEY, tag).apply()
        applyTag(tag)
    }

    private fun applyTag(tag: String) {
        AppCompatDelegate.setApplicationLocales(
            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList()
            else LocaleListCompat.forLanguageTags(tag)
        )
    }
}
