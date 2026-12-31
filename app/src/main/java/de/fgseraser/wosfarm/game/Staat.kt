package de.fgseraser.wosfarm.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Dein Staat: Nummer, Start-Datum (daraus das Alter) und der nächste SvS (daraus der 4-Wochen-Rhythmus).
 * – von FGSeRaser
 */
object Staat {
    var nummer by mutableStateOf("")
        private set
    var start by mutableStateOf<LocalDate?>(null)
        private set
    var naechsterSvs by mutableStateOf<LocalDate?>(null)
        private set

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("staat", Context.MODE_PRIVATE)

    fun lade(ctx: Context) {
        val p = prefs(ctx)
        nummer = p.getString("nummer", "") ?: ""
        start = p.getLong("start", -1).takeIf { it >= 0 }?.let { LocalDate.ofEpochDay(it) }
        naechsterSvs = p.getLong("svs", -1).takeIf { it >= 0 }?.let { LocalDate.ofEpochDay(it) }
    }

    fun setzeNummer(ctx: Context, n: String) { nummer = n.filter { it.isDigit() }.take(5); prefs(ctx).edit().putString("nummer", nummer).apply() }
    fun setzeStart(ctx: Context, d: LocalDate?) { start = d; prefs(ctx).edit().putLong("start", d?.toEpochDay() ?: -1).apply() }
    fun setzeSvs(ctx: Context, d: LocalDate?) { naechsterSvs = d; prefs(ctx).edit().putLong("svs", d?.toEpochDay() ?: -1).apply() }

    /** Alter des Staats in Tagen (Tag 0 = Start). */
    fun alter(heute: LocalDate = LocalDate.now()): Int? = start?.let { ChronoUnit.DAYS.between(it, heute).toInt() }

    /** Woche im 4-Wochen-Zyklus (Montag bis Sonntag): 3 = SvS-Woche. Rechnet vom SvS-Kampftag aus. */
    fun zyklusWoche(tag: LocalDate): Int? {
        val svs = naechsterSvs ?: return null
        val montag = svs.minusDays((svs.dayOfWeek.value - 1).toLong())
        val wochen = Math.floorDiv(ChronoUnit.DAYS.between(montag, tag), 7L).toInt()
        return ((3 + wochen) % 4 + 4) % 4
    }

    fun montag(tag: LocalDate): LocalDate = tag.minusDays((tag.dayOfWeek.value - 1).toLong())

    /** Nächster SvS ab heute (rollt automatisch alle 4 Wochen weiter). */
    fun svsAb(heute: LocalDate = LocalDate.now()): LocalDate? {
        var d = naechsterSvs ?: return null
        while (d.isBefore(heute)) d = d.plusWeeks(4)
        while (d.minusWeeks(4).let { !it.isBefore(heute) }) d = d.minusWeeks(4)
        return d
    }
}
