package com.eggfine.xgo

import android.app.LocaleManager
import android.content.Context
import android.os.LocaleList
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.eggfine.shadow.ui.ShadowDivider
import com.eggfine.shadow.ui.ShadowOptionRow
import com.eggfine.shadow.ui.ShadowSheet
import java.util.Locale

/** Keep in sync with res/xml/locales_config.xml. Android persists the app language. */
internal enum class AppLanguage(val tag: String?, val autonym: String?) {
    SYSTEM(null, null),
    CHINESE("zh-Hans", "简体中文"),
    ENGLISH("en", "English"),
    JAPANESE("ja", "日本語"),
    KOREAN("ko", "한국어"),
    GERMAN("de", "Deutsch"),
    FRENCH("fr", "Français"),
    ARABIC("ar", "العربية");

    fun applyTo(context: Context) {
        context.getSystemService(LocaleManager::class.java).applicationLocales =
            if (tag == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
    }

    companion object {
        fun current(context: Context): AppLanguage {
            val chosen = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (chosen.isEmpty) return SYSTEM
            return entries.firstOrNull { it.tag != null && Locale.forLanguageTag(it.tag).language == chosen[0].language }
                ?: SYSTEM
        }
    }
}

@Composable
internal fun LanguageSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val active = AppLanguage.current(context)
    ShadowSheet(stringResource(R.string.language), stringResource(R.string.close), onDismiss) {
        Column(Modifier.selectableGroup()) {
            AppLanguage.entries.forEachIndexed { i, language ->
                if (i > 0) ShadowDivider()
                ShadowOptionRow(
                    title = language.autonym ?: stringResource(R.string.follow_system),
                    selected = language == active,
                    onSelect = {
                        onDismiss()
                        if (active != language) language.applyTo(context)
                    },
                )
            }
        }
    }
}
