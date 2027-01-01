package de.fgseraser.wosfarm.bot

import org.json.JSONObject

/** Einstellungen des Bots in config.json – dieselben Namen wie beim PC-Bot. – von FGSeRaser */
object Konfig {
    private val STANDARD = mapOf<String, Any>(
        "treffer_schwelle" to 0.85,     // wie genau ein Bild passen muss (0..1)
        "warten_auf_bild" to 8.0,       // Sekunden, die "tippe" auf ein Bild wartet
        "klick_warten" to 5.0,          // Aufnahme-Schritte: so lange aufs Bild warten, dann feste Stelle
        "klick_schwelle" to 0.72,       // Aufnahme-Schritte: so genau muss der Ausschnitt passen (in der Nähe der Stelle)
        "nur_im_spiel" to true,         // nur tippen, wenn Whiteout Survival vorne ist (sonst warten)
        "spiel_start_warten" to 60.0,   // so lange nach dem Öffnen aufs Spiel (Ladebildschirm) warten
        "polar_pro_runde" to 5,
        "polar_pause_min" to 5.0,
        "polar_pause_max" to 10.0,
        "polar_max_versuche" to 15,
        "ausdauer_pause_min" to 30.0,
        "zufall_tippen_px" to 6,
        "zufall_zeit_prozent" to 25,
        "alles_polar_anzahl" to 5,
        "pause_nach_polar" to 5.0,
        "dauer_marsch_warten" to 1.0,   // Dauer-Rally: alle Märsche unterwegs -> so viele Minuten warten
        "dauer_ausdauer_stopp" to false, // Dauer-Rally: bei leerer Ausdauer stoppen statt warten
        "heilen_an" to true,            // zwischen den Rallys automatisch heilen (Skript heilen.txt)
        "heilen_alle_min" to 2.0        // so oft nachsehen, ob das Heilen-Zeichen auf der Karte ist
    )
    private var daten = JSONObject()

    @Synchronized
    fun lade() {
        daten = try {
            if (Ablage.config.exists()) JSONObject(Ablage.config.readText()) else JSONObject()
        } catch (e: Exception) { JSONObject() }
        for ((k, v) in STANDARD) if (!daten.has(k)) daten.put(k, v)
        if (!daten.has("bild_faktoren")) daten.put("bild_faktoren", JSONObject())
        if (!daten.has("bild_schwellen")) daten.put("bild_schwellen", JSONObject())
    }

    @Synchronized
    fun speichere() {
        try { Ablage.config.writeText(daten.toString(2)) } catch (_: Exception) {}
    }

    /** config.json vom PC übernehmen – Gerät/ADB-Einträge braucht das Handy nicht. */
    @Synchronized
    fun uebernehme(text: String) {
        val neu = try { JSONObject(text) } catch (e: Exception) { return }
        for (k in neu.keys()) if (k !in setOf("adb_pfad", "geraet", "wlan_adresse")) daten.put(k, neu.get(k))
        speichere()
    }

    fun zahl(k: String): Double = synchronized(this) { daten.optDouble(k, (STANDARD[k] as? Number)?.toDouble() ?: 0.0) }
    fun ganz(k: String): Int = zahl(k).toInt()
    fun schalter(k: String): Boolean = synchronized(this) { daten.optBoolean(k, STANDARD[k] as? Boolean ?: false) }

    @Synchronized
    fun setze(k: String, v: Any) { daten.put(k, v); speichere() }

    fun faktor(bild: String): Double = synchronized(this) { daten.optJSONObject("bild_faktoren")?.optDouble(bild, 0.0) ?: 0.0 }
    fun faktorGlobal(): Double = synchronized(this) { daten.optDouble("faktor_global", 0.0) }

    @Synchronized
    fun merkeFaktor(bild: String, f: Double) {
        daten.optJSONObject("bild_faktoren")?.put(bild, Math.round(f * 1000) / 1000.0)
        daten.put("faktor_global", Math.round(f * 1000) / 1000.0)
        speichere()
    }

    /** Nur für dieses Bild merken (z. B. selbst aufgenommen = 1.0), die globale Größe bleibt. */
    @Synchronized
    fun setzeFaktor(bild: String, f: Double) { daten.optJSONObject("bild_faktoren")?.put(bild, f); speichere() }

    @Synchronized
    fun vergissFaktor(bild: String) { daten.optJSONObject("bild_faktoren")?.remove(bild); speichere() }

    fun schwelle(bild: String): Double = synchronized(this) {
        val eigene = daten.optJSONObject("bild_schwellen")
        if (eigene != null && eigene.has(bild)) eigene.optDouble(bild) else zahl("treffer_schwelle")
    }
}
