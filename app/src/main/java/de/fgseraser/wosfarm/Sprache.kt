package de.fgseraser.wosfarm

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/** Deutsch / Englisch. Jeder Text steht direkt im Code: tr("Deutsch", "English"). */
object Sprache {
    var deutsch by mutableStateOf(true)
        private set
    private const val PREFS = "einstellungen"

    fun init(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        deutsch = if (p.contains("sprache")) p.getString("sprache", "de") == "de"
        else Locale.getDefault().language == "de"
    }

    fun setze(ctx: Context, de: Boolean) {
        deutsch = de
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("sprache", if (de) "de" else "en").apply()
    }
}

fun tr(de: String, en: String): String = if (Sprache.deutsch) de else en
