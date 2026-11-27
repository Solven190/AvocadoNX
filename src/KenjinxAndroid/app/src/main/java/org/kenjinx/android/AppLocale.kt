package org.kenjinx.android

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.preference.PreferenceManager
import java.util.Locale

object AppLocale {
    const val SYSTEM_DEFAULT = ""
    const val PREF_KEY = "app_language"

    val supportedTags = listOf("en", "hi", "bn", "ur", "ar", "id", "fa", "vi", "nl", "ro", "cs", "sv")

    fun nameKey(tag: String): Int = when (tag) {
        "en" -> R.string.language_name_en
        "hi" -> R.string.language_name_hi
        "bn" -> R.string.language_name_bn
        "ur" -> R.string.language_name_ur
        "ar" -> R.string.language_name_ar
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

    // Locale the resources use for a tag. Indonesian resources live in
    // values-in, so the BCP 47 tag "id" maps to Locale("in") here; the
    // AppCompat and framework calls below keep the BCP 47 tag.
    fun localeForTag(tag: String): Locale? = when (tag) {
        SYSTEM_DEFAULT -> null
        "id", "in" -> Locale("in")
        else -> Locale.forLanguageTag(tag)
    }

    // Context with the saved locale applied. Called from attachBaseContext,
    // so the locale sticks without any AppCompatActivity in the app:
    // AppCompatDelegate.setApplicationLocales alone never reaches the UI
    // here, because no activity registers an AppCompat delegate.
    fun wrapContext(context: Context): Context {
        val locale = localeForTag(currentTag(context)) ?: return context
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        return context.createConfigurationContext(config)
    }

    fun applySavedLocale(context: Context) {
        applyTag(currentTag(context))
    }

    fun setLocale(context: Context, tag: String) {
        if (tag == currentTag(context)) return
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(PREF_KEY, tag).commit()
        applyTag(tag)
        // The new locale only reaches the UI through a fresh process: the
        // activity is recreated from a wrapped base context.
        (context as? Activity)?.let { restartApp(it) }
    }

    private fun applyTag(tag: String) {
        AppCompatDelegate.setApplicationLocales(
            if (tag.isEmpty()) LocaleListCompat.getEmptyLocaleList()
            else LocaleListCompat.forLanguageTags(tag)
        )
    }

    // Same restart the app already uses for restart-needing settings, kept
    // here so it works on every API level (no RequiresApi gate).
    private fun restartApp(activity: Activity) {
        val launch = activity.packageManager.getLaunchIntentForPackage(activity.packageName)
        val restart = Intent.makeRestartActivityTask(launch?.component)
        if (restart.component != null) {
            activity.startActivity(restart)
            Runtime.getRuntime().exit(0)
        } else {
            activity.recreate()
        }
    }
}
