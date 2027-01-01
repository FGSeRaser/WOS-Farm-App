package de.fgseraser.wosfarm.bot

import de.fgseraser.wosfarm.tr
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

/** Was der Bot machen soll. */
sealed class Auftrag(val titel: () -> String) {
    object Alles : Auftrag({ tr("Alles (Polar Terror + Dailys)", "Everything (Polar Terror + Dailies)") })
    object Polar : Auftrag({ tr("Polar Terror (Runden mit Pause)", "Polar Terror (rounds with breaks)") })
    object Dauer : Auftrag({ tr("Dauer-Rally (SvS)", "Non-stop rally (SvS)") })
    object Dailys : Auftrag({ tr("Dailys", "Dailies") })
    class EinSkript(val name: String) : Auftrag({ "📜 $name" })
}

/**
 * Steuert die Abläufe (wie ablauf.py beim PC-Bot) und schreibt das Log.
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */
object Bot {
    val log = MutableStateFlow<List<String>>(emptyList())
    val status = MutableStateFlow("")
    val laeuft = MutableStateFlow(false)
    val zaehler = MutableStateFlow(0)          // gestartete Rallys in diesem Lauf
    var letzterAuftrag: Auftrag = Auftrag.Polar
        private set

    private val stop = AtomicBoolean(false)
    private var faden: Thread? = null
    private val zeit = SimpleDateFormat("HH:mm:ss", Locale.US)

    fun log(text: String) {
        val zeile = "[${zeit.format(Date())}] $text"
        log.value = (log.value + zeile).takeLast(400)
        try {
            Ablage.logs.mkdirs()
            File(Ablage.logs, "bot_" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".log").appendText(zeile + "\n")
        } catch (_: Exception) {}
    }

    fun setStatus(text: String) { status.value = text }

    fun starte(auftrag: Auftrag): String? {
        val dienst = FarmService.instanz ?: return tr("Die Bedienungshilfe ist aus – erst einschalten.", "The accessibility service is off – turn it on first.")
        if (!Vision.bereit) return tr("Bilderkennung (OpenCV) konnte nicht starten.", "Image recognition (OpenCV) could not start.")
        if (laeuft.value) return tr("Es läuft schon etwas. Erst stoppen.", "Something is already running. Stop it first.")
        letzterAuftrag = auftrag
        stop.set(false)
        laeuft.value = true
        zaehler.value = 0
        log("▶️ ${auftrag.titel()} – ${dienst.breite}×${dienst.hoehe}")
        faden = Thread({
            val s = Skript(dienst, ::log, stop)
            try {
                spielBereit(s)
                when (auftrag) {
                    Auftrag.Alles -> alles(s)
                    Auftrag.Polar -> polarSchleife(s)
                    Auftrag.Dauer -> dauerRally(s)
                    Auftrag.Dailys -> dailys(s, dailySkripte())
                    is Auftrag.EinSkript -> einSkript(s, auftrag.name)
                }
            } catch (e: Gestoppt) {
                log("⏹️ " + tr("Gestoppt.", "Stopped."))
            } catch (e: BotFehler) {
                log("⚠️ ${e.message}")
            } catch (e: Throwable) {
                log("💥 ${tr("Fehler", "Error")}: $e")
            } finally {
                s.aufraeumen()
                laeuft.value = false
                setStatus(tr("Bereit.", "Ready."))
                Blase.aktualisiere()
            }
        }, "wosfarm-bot").apply { isDaemon = true; start() }
        Blase.aktualisiere()
        return null
    }

    fun stoppe() {
        if (laeuft.value) { stop.set(true); setStatus(tr("Stoppe …", "Stopping …")) }
    }

    // ---------- Hilfen ----------

    fun dailySkripte(): List<String> = Ablage.skriptNamen().filter { it.startsWith("daily_") }
        .sortedWith(compareBy({ Regex("^daily_(\\d+)").find(it)?.groupValues?.get(1)?.toIntOrNull() ?: 999 }, { it }))

    fun dailyTitel(name: String): String {
        val teile = name.split("_", limit = 3)
        return if (teile.size == 3) teile[2] else name.removePrefix("daily_")
    }

    private fun um(minuten: Double): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(System.currentTimeMillis() + (minuten * 60_000).toLong()))

    /** Nach einem Fehler: ein paar Mal zurück und auf die Weltkarte, damit der nächste Durchgang sauber startet. */
    private fun aufraeumen(s: Skript) {
        s.pauseMinuten = 0.0; s.anlass = ""
        repeat(2) { FarmService.instanz?.zurueck(); s.schlafe(0.7) }
        if (Ablage.skriptDatei("zur_weltkarte").exists()) s.starte("zur_weltkarte")
    }

    /**
     * Vor dem Start: warten, bis Whiteout Survival vorne ist und fertig geladen hat
     * (Stadt- oder Weltkarten-Knopf zu sehen). Stört ein Fenster (Angebot, Belohnung), wird es mit „Zurück“ geschlossen.
     */
    private fun spielBereit(s: Skript) {
        if (!Konfig.schalter("nur_im_spiel")) return
        val warSchonVorne = FarmService.vordergrund.value.isNotEmpty() && FarmService.spielVorne()
        if (!FarmService.spielVorne()) {
            setStatus("🎮 " + tr("Warte, bis Whiteout Survival offen ist …", "Waiting for Whiteout Survival to open …"))
            val ende = System.currentTimeMillis() + 120_000L
            while (!FarmService.spielVorne()) {
                if (System.currentTimeMillis() > ende) throw BotFehler(tr("Whiteout Survival wurde nicht geöffnet – gestoppt.", "Whiteout Survival was not opened – stopped."))
                s.schlafe(0.5, zufall = false)
            }
        }
        val marker = listOf("weltkarte_knopf", "stadt_knopf").filter { Vision.vorhanden(it) }
        if (marker.isEmpty()) { s.schlafe(if (warSchonVorne) 1.5 else 8.0, zufall = false); return }
        setStatus("🎮 " + tr("Warte, bis das Spiel geladen ist …", "Waiting for the game to load …"))
        val start = System.currentTimeMillis()
        val ende = start + ((if (warSchonVorne) 20.0 else Konfig.zahl("spiel_start_warten")) * 1000).toLong()
        var zurueck = 0
        while (true) {
            if (marker.any { s.suche(it, 0.0, pflicht = false) != null }) {
                if (!warSchonVorne) log("🎮 " + tr("Spiel ist bereit", "Game is ready"))
                return
            }
            if (System.currentTimeMillis() > ende) {
                log("ℹ️ " + tr("Stadt-/Weltkarten-Knopf nicht gesehen – ich fange trotzdem an.", "City/world map button not seen – starting anyway."))
                return
            }
            // Nach einer Weile: Angebots-/Belohnungsfenster mit Zurück wegklicken („Spiel beenden?“ -> Nein)
            val wartet = System.currentTimeMillis() - start
            if ((warSchonVorne || wartet > 20_000L) && zurueck < 4) {
                if (Vision.vorhanden("beenden_dialog") && s.suche("beenden_dialog", 0.0, pflicht = false) != null) {
                    s.befehl("tippe? beenden_nein", 0)
                } else {
                    zurueck++
                    FarmService.instanz?.zurueck()
                }
            }
            s.schlafe(2.0, zufall = false)
        }
    }

    private var zuletztGeheilt = 0L

    /** Schaut nach Verletzten und heilt (Skript heilen.txt). [sofort] = Zeit-Abstand ignorieren. */
    private fun heilenWennNoetig(s: Skript, sofort: Boolean = false) {
        if (!Konfig.schalter("heilen_an") || !Ablage.skriptDatei("heilen").exists() || !Vision.vorhanden("heilen_symbol")) return
        val abstand = (Konfig.zahl("heilen_alle_min") * 60_000).toLong()
        if (!sofort && System.currentTimeMillis() - zuletztGeheilt < abstand) return
        zuletztGeheilt = System.currentTimeMillis()
        neuerVersuch(s)
        setStatus("🩹 " + tr("Schaue nach Verletzten …", "Checking for wounded …"))
        when (s.starte("heilen")) {
            Ergebnis.OK -> if (s.zuletztGesucht == "heilen_knopf") log("🩹 " + tr("Verletzte geheilt", "Wounded healed"))
            Ergebnis.STOPP -> throw Gestoppt()
            else -> { log("⚠️ ${tr("Heilen", "Healing")}: ${s.grund}"); aufraeumen(s) }
        }
    }

    private fun neuerVersuch(s: Skript) { s.pauseMinuten = 0.0; s.grund = ""; s.anlass = ""; s.zuletztGesucht = "" }

    // ---------- Polar Terror ----------

    /**
     * Startet [ziel] Rallys nacheinander. Rückgabe: Anzahl gestartet, -1 = ganz stoppen, -2 = zu viele Fehler.
     * [dauer] = SvS-Modus: keine Höchstzahl an Versuchen, kurze Wartezeit bei vollen Märschen.
     */
    private fun polarRunde(s: Skript, ziel: Int, titel: String, beiAusdauerWarten: Boolean = true, dauer: Boolean = false): Int {
        var erfolg = 0; var versuche = 0; var fehlerInFolge = 0
        val maxVersuche = if (dauer) Int.MAX_VALUE else Konfig.ganz("polar_max_versuche")
        while (erfolg < ziel && versuche < maxVersuche) {
            versuche++
            heilenWennNoetig(s)
            neuerVersuch(s)
            setStatus("$titel · Rally ${erfolg + 1}${if (dauer) "" else "/$ziel"} · ${tr("Versuch", "try")} $versuche")
            val e = s.starte("polar_terror")
            when {
                e == Ergebnis.OK -> {
                    erfolg++; fehlerInFolge = 0; zaehler.value = zaehler.value + 1
                    log("✅ Rally ${if (dauer) "#${zaehler.value}" else "$erfolg/$ziel"} ${tr("gestartet", "started")}")
                }
                e == Ergebnis.STOPP -> { log("⏹️ ${s.grund}"); return -1 }
                s.pauseMinuten > 0 -> {
                    if (s.anlass == "keine_ausdauer" && (!beiAusdauerWarten || (dauer && Konfig.schalter("dauer_ausdauer_stopp")))) {
                        log("🔋 " + tr("Keine Ausdauer mehr – Polar Terror fertig ($erfolg).", "Out of stamina – Polar Terror done ($erfolg)."))
                        aufraeumen(s); return erfolg
                    }
                    // Keine Truppen/Märsche frei: oft liegen Verletzte im Lazarett -> erst heilen
                    if (s.anlass == "keine_marschplaetze") { val m = s.pauseMinuten; val a = s.anlass; val g = s.grund; heilenWennNoetig(s, sofort = true); s.pauseMinuten = m; s.anlass = a; s.grund = g }
                    // Dauer-Rally: volle Märsche = nur kurz warten, die nächste Rally soll schnell raus
                    val minuten = if (dauer && s.anlass == "keine_marschplaetze") Konfig.zahl("dauer_marsch_warten") else s.pauseMinuten
                    log("⏸️ ${s.grund} – ${tr("warte", "waiting")} ${"%.1f".format(minuten)} Min.")
                    aufraeumen(s)
                    setStatus(tr("Pause bis", "Paused until") + " ${um(minuten)}")
                    s.schlafe(minuten * 60, zufall = false)
                }
                e == Ergebnis.ABBRUCH -> {
                    // z. B. „schon belegt“: jemand anderes hat den Polar Terror markiert -> nächsten suchen
                    log("↩️ ${s.grund} – ${tr("suche den nächsten", "looking for the next one")}")
                    aufraeumen(s)
                }
                else -> {
                    fehlerInFolge++
                    log("⚠️ ${s.grund}")
                    s.fehlerFoto("polar_terror")
                    aufraeumen(s)
                    if (fehlerInFolge >= (if (dauer) 6 else 3)) {
                        log("⏹️ " + tr("$fehlerInFolge Fehler hintereinander beim Polar Terror. Bild neu aufnehmen oder Skript prüfen.",
                            "$fehlerInFolge errors in a row at Polar Terror. Re-capture the picture or check the script."))
                        return if (erfolg > 0) erfolg else -2
                    }
                }
            }
        }
        return erfolg
    }

    private fun polarSchleife(s: Skript) {
        var runde = 0; var gesamt = 0
        while (true) {
            runde++
            val ziel = Konfig.ganz("polar_pro_runde")
            log("❄️ ${tr("Runde", "Round")} $runde: $ziel Rallys")
            val erfolg = polarRunde(s, ziel, "${tr("Runde", "Round")} $runde")
            if (erfolg < 0) return
            gesamt += erfolg
            val pause = Random.nextDouble(Konfig.zahl("polar_pause_min"), maxOf(Konfig.zahl("polar_pause_min") + 0.01, Konfig.zahl("polar_pause_max")))
            log("☕ ${tr("Runde", "Round")} $runde ${tr("fertig", "done")} ($erfolg/$ziel, ${tr("insgesamt", "total")} $gesamt). Pause ${"%.1f".format(pause)} Min. – ${tr("weiter um", "next at")} ${um(pause)}")
            setStatus(tr("Pause bis", "Paused until") + " ${um(pause)}")
            s.schlafe(pause * 60, zufall = false)
        }
    }

    /** SvS: ohne Pause immer wieder eine neue Rally, belegte Polar Terror werden übersprungen. */
    private fun dauerRally(s: Skript) {
        log("⚔️ " + tr("Dauer-Rally läuft – Stopp beendet sie.", "Non-stop rally running – Stop ends it."))
        polarRunde(s, Int.MAX_VALUE, "SvS", beiAusdauerWarten = true, dauer = true)
        log("🏁 ${tr("Dauer-Rally beendet", "Non-stop rally ended")}: ${zaehler.value} Rallys")
    }

    // ---------- Dailys ----------

    private fun einDaily(s: Skript, name: String, nummer: String): Boolean {
        val titel = dailyTitel(name)
        for (versuch in 1..3) {
            neuerVersuch(s)
            setStatus("Daily $nummer: $titel" + if (versuch > 1) " · $versuch. ${tr("Versuch", "try")}" else "")
            val e = s.starte(name)
            if (e == Ergebnis.OK) { log("✅ $titel ${tr("erledigt", "done")}"); return true }
            if (e == Ergebnis.STOPP) throw Gestoppt()
            if (s.pauseMinuten > 0) {
                val m = s.pauseMinuten
                log("⏸️ $titel: ${s.grund} – ${tr("warte", "waiting")} ${"%.1f".format(m)} Min.")
                aufraeumen(s)
                setStatus("$titel · ${tr("weiter um", "next at")} ${um(m)}")
                s.schlafe(m * 60, zufall = false)
                continue
            }
            log("⚠️ $titel: ${s.grund}")
            s.fehlerFoto("${titel}_$versuch")
            aufraeumen(s)
            if (versuch >= 2) break
        }
        return false
    }

    private fun dailys(s: Skript, namen: List<String>): Pair<List<String>, List<String>> {
        val ok = ArrayList<String>(); val nicht = ArrayList<String>()
        namen.forEachIndexed { i, name -> if (einDaily(s, name, "${i + 1}/${namen.size}")) ok.add(dailyTitel(name)) else nicht.add(dailyTitel(name)) }
        log("🎉 Dailys: ✅ ${ok.size}" + if (nicht.isNotEmpty()) " · ⚠️ ${tr("nicht geklappt", "failed")}: ${nicht.joinToString()}" else "")
        return ok to nicht
    }

    private fun alles(s: Skript) {
        val ziel = Konfig.ganz("alles_polar_anzahl")
        if (ziel > 0) {
            log("❄️ Polar Terror: $ziel Rallys")
            s.starte("zur_weltkarte")
            val erfolg = polarRunde(s, ziel, "Polar Terror", beiAusdauerWarten = false)
            if (erfolg == -1) return
            log("❄️ Polar Terror ${tr("fertig", "done")}: ${maxOf(erfolg, 0)}/$ziel")
            val pause = Konfig.zahl("pause_nach_polar")
            if (pause > 0) {
                log("☕ ${tr("Warte", "Waiting")} ${"%.1f".format(pause)} Min. – ${tr("dann die Dailys", "then the dailies")} (${um(pause)})")
                setStatus(tr("Pause bis", "Paused until") + " ${um(pause)}")
                s.schlafe(pause * 60, zufall = false)
            }
        }
        dailys(s, dailySkripte())
        log("🏁 " + tr("Alles fertig.", "All done."))
    }

    private fun einSkript(s: Skript, name: String) {
        setStatus("📜 $name")
        val e = s.starte(name)
        when (e) {
            Ergebnis.OK -> log("✅ $name ${tr("fertig", "done")}")
            Ergebnis.FEHLER -> { log("⚠️ ${s.grund}"); s.fehlerFoto(name) }
            else -> log("↩️ $name: ${s.grund}")
        }
    }
}
