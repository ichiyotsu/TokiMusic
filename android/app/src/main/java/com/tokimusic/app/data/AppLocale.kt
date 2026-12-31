package com.tokimusic.app.data

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import java.util.Locale

/**
 * App-specific language selection. Android 13+ retains the platform LocaleManager.
 * Android 12/12L persists an explicit choice and applies it to Activity resource
 * contexts, and [AppStrings] uses that same resource context for non-Compose strings.
 */
object AppLocale {
    const val ZH_CN = "zh-CN"
    const val ZH_TW = "zh-TW"
    const val EN = "en"
    const val JA = "ja"

    /** 设置页选项：tag → 该语言自身的名字（不随当前语言变化）。 */
    val OPTIONS: List<Pair<String, String>> = listOf(
        ZH_CN to "简体中文",
        ZH_TW to "繁體中文",
        EN to "English",
        JA to "日本語",
    )

    private const val LEGACY_PREFS = "toki_app_locale"
    private const val LEGACY_TAG = "language_tag"
    private fun legacyTag(context: Context): String? =
        context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            .getString(LEGACY_TAG, null)

    fun currentTag(context: Context): String =
        if (Build.VERSION.SDK_INT >= 33) PlatformLocales.currentTag(context)
        else legacyTag(context) ?: ZH_CN

    /**
     * Used by Activity.attachBaseContext and non-Compose string access.
     * A fresh resource context preserves the caller's current configuration;
     * an untouched default keeps the same system-locale behavior as Android 13+.
     */
    fun localizedContext(context: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return context
        val tag = legacyTag(context) ?: return context
        val locale = Locale.forLanguageTag(tag)
        val current = context.resources.configuration
        if (!current.locales.isEmpty && current.locales[0] == locale) return context
        val configuration = Configuration(current).apply { setLocale(locale) }
        return context.createConfigurationContext(configuration)
    }

    fun set(context: Context, tag: String) {
        val normalized = normalize(Locale.forLanguageTag(tag))
        if (Build.VERSION.SDK_INT >= 33) {
            PlatformLocales.set(context, normalized)
            return
        }
        if (legacyTag(context) == normalized) return
        context.getSharedPreferences(LEGACY_PREFS, Context.MODE_PRIVATE)
            .edit().putString(LEGACY_TAG, normalized).apply()
        // LocalContext may be themed; unwrap to the actual Activity and reattach
        // the chosen locale. Application callers still persist the choice.
        var current: Context? = context
        while (current is ContextWrapper) {
            if (current is Activity) {
                current.recreate()
                break
            }
            val next = current.baseContext
            if (next === current) break
            current = next
        }
    }

    // Isolate Android 13-only class references from API 31/32 class loading.
    @RequiresApi(33)
    private object PlatformLocales {
        fun currentTag(context: Context): String {
            val locales = context.getSystemService(LocaleManager::class.java)?.applicationLocales
            return if (locales == null || locales.isEmpty) ZH_CN else normalize(locales[0])
        }

        fun set(context: Context, tag: String) {
            context.getSystemService(LocaleManager::class.java)
                ?.applicationLocales = LocaleList.forLanguageTags(tag)
        }
    }

    /** 把系统返回的 Locale 归一到四个受支持 tag 之一（纯函数，可单测）。 */
    fun normalize(locale: Locale): String = when {
        locale.language == "zh" && (locale.script == "Hant" || locale.country == "TW" ||
            locale.country == "HK" || locale.country == "MO") -> ZH_TW
        locale.language == "zh" -> ZH_CN
        locale.language == "ja" -> JA
        locale.language == "en" -> EN
        else -> ZH_CN
    }
}
