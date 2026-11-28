package suwayomi.tachidesk.i18n

import io.javalin.http.Context
import java.util.Locale

object LocalizationHelper {
    private val supportedLocales = listOf(Locale.ENGLISH)

    fun ctxToLocale(
        ctx: Context,
        langParam: String? = null,
    ): Locale {
        langParam?.trim()?.takeIf { it.isNotBlank() }?.lowercase()?.let {
            val locale = Locale.forLanguageTag(it).takeIf { it in supportedLocales }
            if (locale != null) {
                return locale
            }
        }
        val headerLang: String? = ctx.header("Accept-Language")
        return if (headerLang == null || headerLang.isEmpty()) {
            Locale.getDefault()
        } else {
            Locale.lookup(Locale.LanguageRange.parse(headerLang), supportedLocales) ?: Locale.getDefault()
        }
    }
}
