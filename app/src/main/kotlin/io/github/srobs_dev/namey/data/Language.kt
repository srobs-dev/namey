package io.github.srobs_dev.namey.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.core.content.edit
import io.github.srobs_dev.namey.R
import java.util.Locale

/** The languages of the app. [tag] is null for the phone's language. */
enum class Language(val tag: String?, @param:StringRes val title: Int) {
    SYSTEM(null, R.string.settings_language_system),
    SLOVAK("sk", R.string.language_sk),
    CZECH("cs", R.string.language_cs),
    ENGLISH("en", R.string.language_en),
    ;

    companion object {
        /**
         * The language chosen in the app. From Android 13 on, the phone keeps it and also offers it in its
         * own settings; before that the app keeps it and applies it itself.
         */
        fun current(context: Context): Language {
            val tag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.getSystemService(LocaleManager::class.java).applicationLocales
                    .takeUnless { it.isEmpty }?.get(0)?.language
            } else {
                preferences(context).getString(KEY, null)
            }
            return entries.find { it.tag != null && it.tag == tag } ?: SYSTEM
        }

        /** Android 13 and newer then restarts the open screens by itself; older ones need [apply]. */
        fun choose(context: Context, language: Language) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.getSystemService(LocaleManager::class.java).applicationLocales =
                    language.tag?.let { LocaleList.forLanguageTags(it) } ?: LocaleList.getEmptyLocaleList()
            } else {
                preferences(context).edit { if (language.tag == null) remove(KEY) else putString(KEY, language.tag) }
            }
        }

        /**
         * [context] in the language chosen in the app. Android 13 and newer do this by themselves, also for
         * widgets and notifications.
         */
        fun apply(context: Context): Context {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return context
            val tag = preferences(context).getString(KEY, null) ?: return context
            val configuration = Configuration(context.resources.configuration).apply {
                setLocales(LocaleList(Locale.forLanguageTag(tag)))
            }
            return context.createConfigurationContext(configuration)
        }

        private fun preferences(context: Context) =
            context.getSharedPreferences("settings", Context.MODE_PRIVATE)

        private const val KEY = "language"
    }
}
