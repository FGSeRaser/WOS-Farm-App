package de.fgseraser.wosfarm.bot

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import de.fgseraser.wosfarm.tr
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

enum class Ergebnis { OK, ABBRUCH, STOPP, FEHLER }

class Gestoppt : Exception("gestoppt")

/**
 * Führt die Text-Skripte aus skripte/ (TXT-Dateien) aus – gleiche Sprache wie beim PC-Bot, plus:
 *
 *   klick bild 52.3 61.0 [sek]   Aufnahme-Schritt: Bild suchen und dort tippen; kommt es nicht,
 *                                an der aufgenommenen Stelle (Prozent) tippen. Mit [sek] = gedrückt halten.
 *   wische 50 70 50 30 [ms]      wischen, optional mit Dauer
 *   zoom_raus                    mit zwei Fingern rauszoomen
 *   log Text                     Text ins Log schreiben
 *
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */
class Skript(private val dienst: FarmService, private val log: (String) -> Unit, private val stop: AtomicBoolean) {
    var pauseMinuten = 0.0
    var grund = ""
    var anlass = ""
    var zuletztGesucht = ""
    private var schirm: Bildschirm? = null
    private val gewarnt = HashSet<String>()
    private val kalibriert = HashMap<String, Int>()

    val breite get() = dienst.breite
    val hoehe get() = dienst.hoehe

    // ---------- Hilfen ----------

    fun schlafe(sekunden: Double, zufall: Boolean = true) {
        var s = sekunden
        if (zufall) {
            val p = Konfig.zahl("zufall_zeit_prozent") / 100.0
            s *= Random.nextDouble(1 - p, 1 + p)
        }
        val ende = System.nanoTime() + (maxOf(0.0, s) * 1e9).toLong()
        while (true) {
            if (stop.get()) throw Gestoppt()
            val rest = (ende - System.nanoTime()) / 1e6
            if (rest <= 0) return
            Thread.sleep(minOf(250.0, rest).toLong().coerceAtLeast(1))
        }
    }

    fun screen(neu: Boolean = true): Bildschirm {
        if (neu || schirm == null) {
            if (stop.get()) throw Gestoppt()
            val alt = schirm
            schirm = Bildschirm(dienst.screenshot())
            alt?.freigeben(); alt?.bitmap?.recycle()
        }
        return schirm!!
    }

    fun suche(name: String, sekunden: Double, pflicht: Boolean = true): Treffer? {
        if (pflicht || zuletztGesucht.isEmpty()) zuletztGesucht = name
        if (!Vision.vorhanden(name)) {
            if (pflicht || name !in gewarnt) {
                log((if (pflicht) "⚠️ " else "ℹ️ ") + tr("Bild '$name' fehlt – unter 🖼 Bilder aufnehmen.", "Picture '$name' is missing – capture it under 🖼 Pictures.") +
                    if (pflicht) "" else tr(" (optional, wird übersprungen)", " (optional, skipped)"))
                gewarnt.add(name)
            }
            return null
        }
        val ende = System.nanoTime() + (sekunden * 1e9).toLong()
        while (true) {
            val s = screen()
            var t = Vision.finde(s, name)
            if (t == null && Konfig.faktor(name) == 0.0 && (kalibriert[name] ?: 0) < 3) {
                // Bild hat evtl. eine andere Größe als der Bildschirm -> Größen durchprobieren (max. 3x pro Lauf)
                kalibriert[name] = (kalibriert[name] ?: 0) + 1
                Vision.kalibriere(s, name)?.let { (f, treffer) ->
                    log("📐 " + tr("Bild '$name' passt mit Größe ×$f – gemerkt.", "Picture '$name' fits at size ×$f – saved."))
                    t = treffer
                }
            } else if (t != null && Konfig.faktor(name) == 0.0) {
                Konfig.setzeFaktor(name, 1.0)
            }
            if (t != null || System.nanoTime() >= ende) return t
            schlafe(0.6, zufall = false)
        }
    }

    private fun sucheEins(namen: List<String>, sekunden: Double): Pair<String, Treffer>? {
        val ende = System.nanoTime() + (sekunden * 1e9).toLong()
        while (true) {
            for (n in namen) suche(n, 0.0, pflicht = false)?.let { return n to it }
            if (System.nanoTime() >= ende) return null
            schlafe(0.6, zufall = false)
        }
    }

    private fun prozent(px: String, py: String) =
        (breite * px.replace(',', '.').toFloat() / 100f) to (hoehe * py.replace(',', '.').toFloat() / 100f)

    private fun tippe(t: Treffer) { dienst.tippe(t.x.toFloat(), t.y.toFloat()); schlafe(0.8) }

    /**
     * Sicherheit: nur tippen, wenn Whiteout Survival vorne ist. Sonst warten (z. B. Anruf, andere App,
     * unsere eigene App) – so landet nie ein Tipp woanders. Nach 15 Minuten wird abgebrochen.
     */
    fun warteAufSpiel() {
        if (!Konfig.schalter("nur_im_spiel") || FarmService.spielVorne()) return
        log("⏸ " + tr("Whiteout Survival ist nicht vorne – ich warte, bis das Spiel wieder offen ist …", "Whiteout Survival is not in front – waiting until the game is open again …"))
        Bot.setStatus("⏸ " + tr("Warte aufs Spiel …", "Waiting for the game …"))
        val ende = System.currentTimeMillis() + 15 * 60_000L
        while (!FarmService.spielVorne()) {
            if (System.currentTimeMillis() > ende) throw BotFehler(tr("Spiel war 15 Minuten nicht vorne – gestoppt.", "Game was not in front for 15 minutes – stopped."))
            schlafe(1.0, zufall = false)
        }
        log("▶ " + tr("Spiel ist wieder vorne – weiter", "Game is back – continuing"))
        schlafe(2.5, zufall = false)
    }

    /** Aufnahme-Schritt: Ausschnitt in der Nähe der aufgenommenen Stelle suchen, bis [sekunden] um sind. */
    private fun sucheNahe(name: String, x: Float, y: Float, sekunden: Double): Treffer? {
        val ende = System.nanoTime() + (sekunden * 1e9).toLong()
        val schwelle = Konfig.zahl("klick_schwelle")
        var bester = 0.0
        while (true) {
            val s = screen()
            // Prozent-Stelle in Pixel des Screenshots umrechnen (falls der Screenshot anders groß ist)
            val cx = (x * s.breite / breite).toInt(); val cy = (y * s.hoehe / hoehe).toInt()
            val (t, wert) = Vision.findeNahe(s, name, cx, cy, (s.breite * 0.18).toInt(), (s.hoehe * 0.12).toInt(), schwelle)
            if (wert > bester) bester = wert
            if (t != null) return t.copy(x = (t.x * breite / s.breite), y = (t.y * hoehe / s.hoehe))
            if (System.nanoTime() >= ende) {
                log("📍 " + tr("'$name' nicht erkannt (bester Wert ${"%.2f".format(bester)}) – tippe an der aufgenommenen Stelle",
                    "'$name' not recognized (best ${"%.2f".format(bester)}) – tapping the recorded spot"))
                return null
            }
            schlafe(0.5, zufall = false)
        }
    }

    // ---------- Ausführen ----------

    fun lade(name: String, werte: List<String> = emptyList()): List<Pair<Int, String>> {
        val datei = Ablage.skriptDatei(name.removeSuffix(".txt"))
        val zeilen = ArrayList<Pair<Int, String>>()
        datei.readLines(Charsets.UTF_8).forEachIndexed { i, line ->
            var text = line.substringBefore("#").trim()
            werte.forEachIndexed { k, w -> text = text.replace("$${k + 1}", w) }
            if (text.isNotEmpty()) zeilen.add(i + 1 to text)
        }
        return zeilen
    }

    fun starte(name: String, tiefe: Int = 0, werte: List<String> = emptyList()): Ergebnis {
        if (tiefe > 5) { grund = tr("zu viele 'rufe' ineinander", "too many nested 'rufe'"); return Ergebnis.FEHLER }
        val zeilen = try { lade(name, werte) } catch (e: Exception) {
            grund = tr("Skript $name.txt nicht gefunden", "script $name.txt not found"); return Ergebnis.FEHLER
        }
        for ((nummer, zeile) in zeilen) {
            val e = befehl(zeile, tiefe) ?: continue
            if (e == Ergebnis.FEHLER && !grund.startsWith(name)) grund = "$name.txt ${tr("Zeile", "line")} $nummer ($zeile): $grund"
            return e
        }
        return Ergebnis.OK
    }

    /** null = weiter, sonst Ende des Skripts mit diesem Ergebnis. */
    fun befehl(zeile: String, tiefe: Int): Ergebnis? {
        val teile = zeile.split(Regex("\\s+"))
        val cmd = teile[0].lowercase()
        val args = teile.drop(1)
        val optional = cmd.endsWith("?")
        val warten = if (optional) 1.5 else Konfig.zahl("warten_auf_bild")
        // alles außer Warten/Log/Ende braucht das Spiel vorne
        if (cmd !in setOf("warte", "log", "fertig", "abbrechen", "stopp", "pause", "rufe")) warteAufSpiel()

        when (cmd) {
            "wenn", "wenn_nicht" -> {
                val rest = zeile.substringAfter(" ", "")
                val bild = rest.substringBefore(":").trim()
                val aktion = rest.substringAfter(":", "").trim()
                schlafe(0.4, zufall = false)
                val sichtbar = suche(bild, 0.0, pflicht = false) != null
                if (sichtbar == (cmd == "wenn")) {
                    anlass = bild
                    return if (aktion.isNotEmpty()) befehl(aktion, tiefe) else null
                }
                return null
            }
            "wiederhole" -> {
                val rest = zeile.substringAfter(" ", "")
                val anzahl = rest.substringBefore(":").trim().toIntOrNull() ?: 1
                val aktion = rest.substringAfter(":", "").trim()
                repeat(anzahl) { befehl(aktion, tiefe)?.let { return it } }
                return null
            }
            "tippe", "tippe?", "erwarte" -> {
                val name = args.getOrNull(0) ?: return null
                var sek = if (cmd == "tippe?") 1.2 else Konfig.zahl("warten_auf_bild")
                args.getOrNull(1)?.toDoubleOrNull()?.let { sek = it }
                val t = suche(name, sek, pflicht = cmd != "tippe?")
                if (t == null) {
                    if (cmd == "tippe?") return null
                    grund = tr("'$name' nicht gefunden", "'$name' not found"); return Ergebnis.FEHLER
                }
                if (cmd != "erwarte") tippe(t)
                return null
            }
            "klick" -> {
                // klick bild x% y% [halten-sek] – Bild suchen, sonst an der aufgenommenen Stelle
                val name = args.getOrNull(0) ?: return null
                val halten = args.getOrNull(3)?.toDoubleOrNull() ?: 0.0
                val stelle = if (args.size >= 3) prozent(args[1], args[2]) else null
                val t = when {
                    !Vision.vorhanden(name) -> null
                    stelle != null -> sucheNahe(name, stelle.first, stelle.second, Konfig.zahl("klick_warten"))
                    else -> suche(name, Konfig.zahl("klick_warten"), pflicht = false)
                }
                val (x, y) = if (t != null) t.x.toFloat() to t.y.toFloat()
                else stelle ?: run { grund = tr("'$name' nicht gefunden", "'$name' not found"); return Ergebnis.FEHLER }
                if (halten > 0) dienst.halte(x, y, (halten * 1000).toLong()) else dienst.tippe(x, y)
                schlafe(0.8)
                return null
            }
            "warte" -> {
                val a = args.getOrNull(0) ?: "1"
                if ("-" in a) {
                    val (von, bis) = a.split("-").map { it.replace(',', '.').toDouble() }
                    schlafe(Random.nextDouble(von, maxOf(von + 0.01, bis)), zufall = false)
                } else schlafe(a.replace(',', '.').toDouble())
                return null
            }
            "mitte" -> { dienst.tippe(breite / 2f, hoehe / 2f); schlafe(0.8); return null }
            "punkt" -> {
                val (x, y) = prozent(args[0], args[1]); dienst.tippe(x, y); schlafe(0.8); return null
            }
            "wische" -> {
                val (x1, y1) = prozent(args[0], args[1]); val (x2, y2) = prozent(args[2], args[3])
                val ms = args.getOrNull(4)?.toLongOrNull() ?: Random.nextLong(300, 551)
                dienst.wische(x1, y1, x2, y2, ms); schlafe(0.8); return null
            }
            "zoom_raus" -> { dienst.zoomRaus(); schlafe(0.8); return null }
            "zurueck" -> { dienst.zurueck(); schlafe(0.8); return null }
            "rufe" -> {
                val e = starte(args[0], tiefe + 1, args.drop(1))
                return if (e == Ergebnis.OK) null else e
            }
            "tippe_eins", "tippe_eins?" -> {
                val g = sucheEins(args, warten)
                if (g == null) {
                    if (optional) return null
                    grund = tr("keins von ${args.joinToString()} gefunden", "none of ${args.joinToString()} found"); return Ergebnis.FEHLER
                }
                anlass = g.first; tippe(g.second); return null
            }
            "tippe_knopf", "tippe_knopf?" -> {
                val name = args[0]
                val farbe = args.getOrNull(1) ?: "blau"
                val bereich = args.getOrNull(2) ?: "unten"
                val sek = args.getOrNull(3)?.toDoubleOrNull() ?: warten
                val ende = System.nanoTime() + (sek * 1e9).toLong()
                var ziel: Pair<Treffer, String>? = null
                while (true) {
                    val t = suche(name, 0.0, pflicht = false)
                    if (t != null) { ziel = t to tr("Bild", "picture"); break }
                    val k = Vision.farbKnopf(screen(neu = false), farbe, bereich)
                    if (k != null) { ziel = k to tr("$farbe Knopf", "$farbe button"); break }
                    if (System.nanoTime() >= ende) break
                    schlafe(0.6, zufall = false)
                }
                if (ziel == null) {
                    log("ℹ️ " + tr("'$name' nicht gefunden (auch kein $farbe Knopf).", "'$name' not found (no $farbe button either)."))
                    if (optional) return null
                    grund = tr("'$name' nicht gefunden", "'$name' not found"); return Ergebnis.FEHLER
                }
                log("👉 $name: ${tr("per", "via")} ${ziel.second}")
                tippe(ziel.first); return null
            }
            "tippe_oft", "tippe_oft?", "halte", "halte?", "ziehe", "ziehe?" -> {
                val t = suche(args[0], warten, pflicht = !optional)
                if (t == null) {
                    if (optional) return null
                    grund = tr("'${args[0]}' nicht gefunden", "'${args[0]}' not found"); return Ergebnis.FEHLER
                }
                val x = t.x.toFloat(); val y = t.y.toFloat()
                when {
                    cmd.startsWith("tippe_oft") -> repeat(args.getOrNull(1)?.toIntOrNull() ?: 10) {
                        dienst.tippe(x, y); schlafe(Random.nextDouble(0.15, 0.35), zufall = false)
                    }
                    cmd.startsWith("halte") -> dienst.halte(x, y, ((args.getOrNull(1)?.toDoubleOrNull() ?: 2.0) * 1000).toLong())
                    else -> {
                        val dx = breite * (args.getOrNull(1)?.toFloatOrNull() ?: 0f) / 100f
                        val dy = hoehe * (args.getOrNull(2)?.toFloatOrNull() ?: 0f) / 100f
                        dienst.wische(x, y, (x + dx).coerceIn(2f, breite - 2f), (y + dy).coerceIn(2f, hoehe - 2f), Random.nextLong(500, 751))
                    }
                }
                schlafe(1.0); return null
            }
            "suche_karte" -> {
                // Karte spiralförmig absuchen
                val name = args[0]
                val maximal = args.getOrNull(1)?.toIntOrNull() ?: 20
                val sx = breite * 0.45f; val sy = hoehe * 0.30f
                val richtungen = listOf(1 to 0, 0 to -1, -1 to 0, 0 to 1)
                var laenge = 1; var r = 0; var gemacht = 0
                if (suche(name, 1.0) != null) return null
                while (gemacht < maximal) {
                    repeat(2) {
                        val (dx, dy) = richtungen[r % 4]
                        repeat(laenge) {
                            if (gemacht < maximal) {
                                val cx = breite / 2f; val cy = hoehe / 2f
                                dienst.wische(cx - dx * sx / 2, cy - dy * sy / 2, cx + dx * sx / 2, cy + dy * sy / 2, Random.nextLong(600, 801))
                                gemacht++
                                schlafe(0.8)
                                if (suche(name, 0.5, pflicht = false) != null) return null
                            }
                        }
                        r++
                    }
                    laenge++
                }
                grund = tr("'$name' auf der Karte nicht gefunden ($maximal× gewischt)", "'$name' not found on the map ($maximal swipes)")
                return Ergebnis.FEHLER
            }
            "wische_bis" -> {
                val namen = args[0].split("|")
                val maximal = args.getOrNull(5)?.toIntOrNull() ?: 5
                for (i in 0..maximal) {
                    val gefunden = namen.firstOrNull { n ->
                        suche(n, if (namen.size == 1) 0.6 else 0.3, pflicht = i == maximal && namen.size == 1) != null
                    }
                    if (gefunden != null) { anlass = gefunden; return null }
                    if (i == maximal) break
                    val (x1, y1) = prozent(args[1], args[2]); val (x2, y2) = prozent(args[3], args[4])
                    dienst.wische(x1, y1, x2, y2, Random.nextLong(300, 451))
                    schlafe(1.0)
                }
                grund = tr("'${args[0]}' auch nach $maximal× Wischen nicht gefunden", "'${args[0]}' not found after $maximal swipes")
                return Ergebnis.FEHLER
            }
            "fertig" -> return Ergebnis.OK
            "abbrechen" -> { grund = if (anlass.isNotEmpty()) tr("'$anlass' gesehen", "'$anlass' seen") else tr("abgebrochen", "cancelled"); return Ergebnis.ABBRUCH }
            "stopp" -> { grund = tr("Skript sagt stopp", "script says stop"); return Ergebnis.STOPP }
            "pause" -> {
                pauseMinuten = args.getOrNull(0)?.toDoubleOrNull() ?: Konfig.zahl("ausdauer_pause_min")
                grund = if (anlass.isNotEmpty()) tr("'$anlass' gesehen", "'$anlass' seen") else "Pause"
                return Ergebnis.ABBRUCH
            }
            "log" -> { log(zeile.substringAfter(" ", "")); return null }
        }
        grund = tr("unbekannter Befehl '$cmd'", "unknown command '$cmd'")
        return Ergebnis.FEHLER
    }

    /** Speichert, was das Handy beim Fehler zeigte – mit Rahmen um die ähnlichste Stelle und dem Wert. */
    fun fehlerFoto(titel: String) {
        val s = try { screen() } catch (e: Exception) { schirm } ?: return
        val bild = s.bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val name = zuletztGesucht
        var info = ""
        if (name.isNotEmpty() && Vision.vorhanden(name)) {
            Vision.bester(s, name)?.let { t ->
                val g = Vision.grenze(name)
                val farbe = if (t.score >= g) Color.GREEN else Color.RED
                val c = Canvas(bild)
                val p = Paint().apply { color = farbe; style = Paint.Style.STROKE; strokeWidth = 6f }
                c.drawRect((t.x - t.breite / 2).toFloat(), (t.y - t.hoehe / 2).toFloat(), (t.x + t.breite / 2).toFloat(), (t.y + t.hoehe / 2).toFloat(), p)
                p.style = Paint.Style.FILL; p.textSize = 44f
                c.drawText("$name ${"%.2f".format(t.score)}/${"%.2f".format(g)}", (t.x - t.breite / 2).toFloat().coerceAtLeast(5f), (t.y - t.hoehe / 2 - 14).toFloat().coerceAtLeast(50f), p)
                info = " – '$name' ${tr("ähnlichste Stelle", "closest match")} ${"%.2f".format(t.score)} (${tr("nötig", "needed")} ${"%.2f".format(g)})"
            }
        }
        Ablage.fehlerBilder.mkdirs()
        val sicher = titel.map { if (it.isLetterOrDigit() || it in "-_") it else '_' }.joinToString("").take(40)
        val datei = File(Ablage.fehlerBilder, SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date()) + "_$sicher.png")
        FileOutputStream(datei).use { bild.compress(Bitmap.CompressFormat.PNG, 90, it) }
        bild.recycle()
        log("📸 ${tr("Fehlerbild gespeichert", "error picture saved")}: ${datei.name}$info")
    }

    fun aufraeumen() { schirm?.freigeben(); schirm?.bitmap?.recycle(); schirm = null }

    companion object {
        /** Welche Bildnamen eine Zeile benutzt (für „fehlende Bilder“). */
        fun bilderInZeile(zeile: String): List<String> {
            if (zeile.isBlank()) return emptyList()
            val teile = zeile.split(Regex("\\s+"))
            val cmd = teile[0].lowercase(); val args = teile.drop(1)
            return when (cmd) {
                "wenn", "wenn_nicht" -> {
                    val rest = zeile.substringAfter(" ", "")
                    listOf(rest.substringBefore(":").trim()) + bilderInZeile(rest.substringAfter(":", "").trim())
                }
                "wiederhole" -> bilderInZeile(zeile.substringAfter(":", "").trim())
                "tippe", "tippe?", "erwarte", "klick", "tippe_knopf", "tippe_knopf?", "tippe_oft", "tippe_oft?",
                "halte", "halte?", "ziehe", "ziehe?", "suche_karte" -> listOfNotNull(args.getOrNull(0))
                "tippe_eins", "tippe_eins?" -> args
                "wische_bis" -> args.getOrNull(0)?.split("|") ?: emptyList()
                else -> emptyList()
            }.filter { it.isNotBlank() }
        }

        /** Kurzes Symbol für die Schrittliste. */
        fun symbol(zeile: String): String = when (zeile.trim().split(Regex("\\s+")).firstOrNull()?.lowercase()?.removeSuffix("?")) {
            "tippe", "klick", "tippe_eins", "tippe_knopf", "mitte", "punkt" -> "👆"
            "tippe_oft" -> "👆👆"
            "halte" -> "✊"
            "erwarte" -> "👀"
            "warte" -> "⏱"
            "wische", "wische_bis", "ziehe", "suche_karte" -> "↔️"
            "zoom_raus" -> "🔍"
            "zurueck" -> "↩️"
            "wenn", "wenn_nicht" -> "❓"
            "wiederhole" -> "🔁"
            "rufe" -> "📜"
            "fertig" -> "✅"
            "abbrechen", "stopp" -> "⛔"
            "pause" -> "⏸"
            "log" -> "📝"
            else -> if (zeile.trim().startsWith("#")) "💬" else "•"
        }
    }
}
