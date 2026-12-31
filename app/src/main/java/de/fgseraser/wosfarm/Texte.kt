package de.fgseraser.wosfarm

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/** Ein gespeicherter Text (Rekrutierung, Allianz-Nachricht …). */
data class GespeicherterText(val titel: String, val text: String)

/**
 * Gespeicherte Texte – in der App bearbeiten, im Spiel über die Blase 💬 mit einem Tipp kopieren.
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */
object Texte {
    val liste = mutableStateListOf<GespeicherterText>()
    private const val PREFS = "texte"

    private fun vorlagen() = listOf(
        GespeicherterText(tr("Rekrutierung", "Recruiting"), tr(
            "⚔️ [TAG] sucht aktive Spieler! ⚔️\n✅ Bärenjagd jeden 2. Tag\n✅ SvS mit Plan\n✅ Hilfe für Neue\n🇩🇪 Deutsch · 🇬🇧 English ok\nSchreib mir einfach! ❄️",
            "⚔️ [TAG] is looking for active players! ⚔️\n✅ Bear Hunt every 2nd day\n✅ SvS with a plan\n✅ Help for new players\n🇬🇧 English · 🇩🇪 German ok\nJust message me! ❄️")),
        GespeicherterText(tr("Bärenjagd", "Bear Hunt"), tr(
            "🐻 Bärenjagd in 30 Minuten! Falle verstärken, beste Helden rein, viele Schützen. Alle mitmachen! 🔥",
            "🐻 Bear Hunt in 30 minutes! Upgrade the trap, best heroes, lots of marksmen. Everyone join! 🔥")),
        GespeicherterText(tr("SvS-Erinnerung", "SvS reminder"), tr(
            "⚔️ SvS-Vorbereitung: Speed-Ups, Kristalle und Splitter nur am passenden Tag benutzen! Heute zählt: ___",
            "⚔️ SvS prep: use speed-ups, crystals and shards only on the matching day! Today counts: ___")),
        GespeicherterText(tr("Allianz-Regeln", "Alliance rules"), tr(
            "📜 Regeln: 1) Täglich Allianz-Tech spenden 2) Bei Rallys mitmachen 3) Hilfe drücken 4) Respekt im Chat 🙏",
            "📜 Rules: 1) Donate alliance tech daily 2) Join rallies 3) Press help 4) Respect in chat 🙏")),
    )

    fun lade(ctx: Context) {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        liste.clear()
        val roh = p.getString("liste", null)
        if (roh == null) { liste.addAll(vorlagen()); speichere(ctx); return }
        try {
            val a = JSONArray(roh)
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); liste.add(GespeicherterText(o.optString("titel"), o.optString("text"))) }
        } catch (_: Exception) { liste.addAll(vorlagen()) }
    }

    fun speichere(ctx: Context) {
        val a = JSONArray()
        liste.forEach { a.put(JSONObject().put("titel", it.titel).put("text", it.text)) }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("liste", a.toString()).apply()
    }

    fun kopiere(ctx: Context, t: GespeicherterText) {
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(t.titel, t.text))
    }
}
