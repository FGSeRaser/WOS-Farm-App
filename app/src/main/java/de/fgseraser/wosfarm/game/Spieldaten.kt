package de.fgseraser.wosfarm.game

import de.fgseraser.wosfarm.tr

/**
 * Spieldaten für Whiteout Survival (Stand Dezember 2026, Community-Quellen).
 * Alle Tage sind ungefähr – jeder Staat läuft auf seiner eigenen Uhr, Updates können Termine verschieben.
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */

enum class Art(val symbol: String) { HELDEN("🦸"), HAUSTIERE("🐾"), FEUERKRISTALL("🔥"), EVENT("⚔️"), FUNKTION("✨") }

data class Meilenstein(val tag: Int, val art: Art, val titel: () -> String, val details: String = "")

object Zeitplan {
    val liste: List<Meilenstein> = listOf(
        Meilenstein(0, Art.HELDEN, { tr("Generation 1 Helden", "Generation 1 heroes") }, "Jeronimo, Natalia, Molly, Zinman · Sergey, Jessie, Patrick, Gina"),
        Meilenstein(0, Art.EVENT, { "Polar Terror" }),
        Meilenstein(14, Art.FUNKTION, { tr("Tundra-Gebiet für Allianzen", "Tundra territory for alliances") }),
        Meilenstein(39, Art.FUNKTION, { tr("Fruchtbares Land", "Fertile Land") }),
        Meilenstein(40, Art.HELDEN, { tr("Generation 2 Helden", "Generation 2 heroes") }, "Flint, Philly, Alonso"),
        Meilenstein(53, Art.EVENT, { tr("Sonnenfeuer-Burg (Präsident & Minister)", "Sunfire Castle (president & ministers)") }),
        Meilenstein(54, Art.HAUSTIERE, { tr("Haustiere Gen 1", "Pets gen 1") }, "Musk Ox, Arctic Wolf, Cave Hyena"),
        Meilenstein(60, Art.FEUERKRISTALL, { tr("Feuerkristall-Zeitalter: FC1–FC3", "Fire Crystal Age: FC1–FC3") }),
        Meilenstein(80, Art.EVENT, { "SvS & King of Icefield" }, "State of Power / KOI"),
        Meilenstein(90, Art.HAUSTIERE, { tr("Haustiere Gen 2", "Pets gen 2") }, "Titan Roc, Giant Tapir"),
        Meilenstein(120, Art.HELDEN, { tr("Generation 3 Helden", "Generation 3 heroes") }, "Greg, Logan, Mia"),
        Meilenstein(140, Art.HAUSTIERE, { tr("Haustiere Gen 3", "Pets gen 3") }, "Giant Elk, Snow Leopard"),
        Meilenstein(150, Art.FEUERKRISTALL, { tr("FC4–FC5 + Kristall-Labor", "FC4–FC5 + Crystal Laboratory") }),
        Meilenstein(180, Art.FUNKTION, { tr("Legendäre Häuptlingsausrüstung", "Legendary Chief Gear") }),
        Meilenstein(195, Art.HELDEN, { tr("Generation 4 Helden", "Generation 4 heroes") }, "Ahmose, Lynn, Reina"),
        Meilenstein(200, Art.HAUSTIERE, { tr("Haustiere Gen 4", "Pets gen 4") }, "Snow Ape, Cave Lion"),
        Meilenstein(220, Art.FUNKTION, { tr("Kriegsakademie + T11 Helios-Truppen", "War Academy + T11 Helios troops") }),
        Meilenstein(270, Art.HELDEN, { tr("Generation 5 Helden", "Generation 5 heroes") }, "Gwen, Hector, Norah"),
        Meilenstein(280, Art.HAUSTIERE, { tr("Haustiere Gen 5", "Pets gen 5") }, "Iron Rhino, Saber-tooth Tiger"),
        Meilenstein(315, Art.FEUERKRISTALL, { tr("FC6–FC8 + Veredelte Feuerkristalle", "FC6–FC8 + Refined Fire Crystals") }),
        Meilenstein(360, Art.HELDEN, { tr("Generation 6 Helden", "Generation 6 heroes") }, "Renee, Wayne, Wu Ming"),
        Meilenstein(370, Art.HAUSTIERE, { tr("Mammut-Update", "Mammoth update") }),
        Meilenstein(440, Art.HELDEN, { tr("Generation 7 Helden", "Generation 7 heroes") }, "Bradley, Edith, Gordon"),
        Meilenstein(500, Art.FEUERKRISTALL, { "FC9–FC10" }),
        Meilenstein(520, Art.HELDEN, { tr("Generation 8 Helden", "Generation 8 heroes") }, "Gatot, Hendrik, Sonya"),
        Meilenstein(600, Art.HELDEN, { tr("Generation 9 Helden", "Generation 9 heroes") }, "Fred, Magnus, Xura"),
        Meilenstein(690, Art.HELDEN, { tr("Generation 10 Helden", "Generation 10 heroes") }, "Blanchette, Freya, Gregory"),
        Meilenstein(800, Art.HELDEN, { tr("Generation 11 Helden", "Generation 11 heroes") }, "Eleonora, Lloyd, Rufus"),
        Meilenstein(870, Art.HELDEN, { tr("Generation 12 Helden", "Generation 12 heroes") }, "Ligeia, Karol, Hervor"),
        Meilenstein(951, Art.HELDEN, { tr("Generation 13 Helden", "Generation 13 heroes") }, "Gisela, Flora, Vulcanus"),
    )

    fun heldenGeneration(tag: Int): Int = liste.filter { it.art == Art.HELDEN && it.tag <= tag }.size

    /** Höchste FC-Stufe, die der Staat schon freigeschaltet hat. */
    fun fcFrei(tag: Int): Int = when {
        tag >= 500 -> 10
        tag >= 315 -> 8
        tag >= 150 -> 5
        tag >= 60 -> 3
        else -> 0
    }

    fun fcAbTag(stufe: Int): Int = when (stufe) {
        in 1..3 -> 60
        4, 5 -> 150
        in 6..8 -> 315
        else -> 500
    }
}

/** Ein Gebäude mit Feuerkristall-Kosten. Index 0 = Weg von Stufe 30 zu FC1, Index 9 = FC9 zu FC10. */
data class Gebaeude(val id: String, val name: () -> String, val fc: IntArray, val rfc: IntArray, val hinweis: (() -> String)? = null)

object FcKosten {
    // Ofen (Quelle: Ofen-Kostentabelle; Summe FC10 = 11.610 FC + 870 veredelte)
    val ofen = Gebaeude("ofen", { tr("Ofen", "Furnace") },
        intArrayOf(660, 790, 1190, 1400, 1675, 900, 1080, 1080, 1260, 1575),
        intArrayOf(0, 0, 0, 0, 0, 60, 90, 120, 180, 420))
    val botschaft = Gebaeude("botschaft", { tr("Botschaft", "Embassy") },
        intArrayOf(165, 195, 295, 350, 415, 225, 270, 270, 315, 391),
        intArrayOf(0, 0, 0, 0, 0, 13, 19, 31, 43, 103))
    private val lager = intArrayOf(295, 355, 535, 630, 750, 405, 486, 486, 567, 706)
    private val lagerR = intArrayOf(0, 0, 0, 0, 0, 25, 37, 54, 79, 187)
    val infanterie = Gebaeude("infanterie", { tr("Infanterielager", "Infantry Camp") }, lager, lagerR)
    val lanzen = Gebaeude("lanzen", { tr("Lanzenträgerlager", "Lancer Camp") }, lager, lagerR)
    val schuetzen = Gebaeude("schuetzen", { tr("Schützenlager", "Marksman Camp") }, lager, lagerR)
    val akademie = Gebaeude("akademie", { tr("Kriegsakademie", "War Academy") },
        intArrayOf(0, 355, 535, 630, 750, 405, 486, 486, 567, 706),
        intArrayOf(0, 0, 0, 0, 0, 25, 37, 54, 79, 187),
        { tr("Kommt ab ca. Tag 220, braucht FC5", "Arrives around day 220, needs FC5") })

    val alle = listOf(ofen, botschaft, infanterie, lanzen, schuetzen, akademie)

    /** Was der Ofen für die nächste Stufe voraussetzt (Ziel-FC -> Text). */
    fun voraussetzung(ziel: Int): String = when (ziel) {
        1 -> tr("Botschaft Stufe 30 + Forschungszentrum Stufe 30", "Embassy level 30 + Research Center level 30")
        2 -> tr("Botschaft FC1 + Lanzenträgerlager FC1", "Embassy FC1 + Lancer Camp FC1")
        3 -> tr("Botschaft FC2 + Infanterielager FC2", "Embassy FC2 + Infantry Camp FC2")
        4 -> tr("Botschaft FC3 + Schützenlager FC3", "Embassy FC3 + Marksman Camp FC3")
        5 -> tr("Botschaft FC4 + Lanzenträgerlager FC4", "Embassy FC4 + Lancer Camp FC4")
        6 -> tr("Botschaft FC5 + Infanterielager FC5", "Embassy FC5 + Infantry Camp FC5")
        7 -> tr("Botschaft FC6 + Schützenlager FC6", "Embassy FC6 + Marksman Camp FC6")
        8 -> tr("Botschaft FC7 + Lanzenträgerlager FC7", "Embassy FC7 + Lancer Camp FC7")
        9 -> tr("Botschaft FC8 + Infanterielager FC8", "Embassy FC8 + Infantry Camp FC8")
        10 -> tr("Botschaft FC9 + Schützenlager FC9", "Embassy FC9 + Marksman Camp FC9")
        else -> ""
    }

    /** Kosten von Stufe [von] (0 = Stufe 30) bis [bis] (1..10). */
    fun summe(g: Gebaeude, von: Int, bis: Int): Pair<Int, Int> {
        var f = 0; var r = 0
        for (i in von until bis) { f += g.fc[i]; r += g.rfc[i] }
        return f to r
    }

    fun stufenName(s: Int) = if (s == 0) tr("Stufe 30", "Level 30") else "FC$s"
}

/** Wiederkehrende Events mit Rhythmus und kurzem Tipp. */
data class Event(val name: String, val rhythmus: () -> String, val tipp: () -> String, val abTag: Int = 0)

object Events {
    val wiederkehrend = listOf(
        Event("Bear Hunt", { tr("ca. alle 2 Tage (Allianz legt die Zeit fest)", "about every 2 days (alliance sets the time)") },
            { tr("Falle vorher verstärken, beste Rally-Helden + viele Schützen", "Upgrade the trap first, best rally heroes + lots of marksmen") }),
        Event("Alliance Championship", { tr("jede Woche", "every week") },
            { tr("Starke Kampftruppen und gute Helden zählen", "Strong combat troops and good heroes matter") }),
        Event("Sunfire Castle", { tr("Samstag (ab Tag ~53)", "Saturday (from day ~53)") },
            { tr("Präsident wird gewählt – Minister-Plätze sichern", "Elects the president – secure minister spots") }, 53),
        Event("Foundry Battle", { tr("alle 2 Wochen, im Wechsel mit Frostfire Mine", "every 2 weeks, alternating with Frostfire Mine") },
            { tr("Für die Allianz anmelden, Legion vorher planen", "Sign up for the alliance, plan the legion early") }),
        Event("Frostfire Mine", { tr("alle 2 Wochen, im Wechsel mit Foundry", "every 2 weeks, alternating with Foundry") },
            { tr("Viele Feuerkristall-Belohnungen", "Lots of Fire Crystal rewards") }),
        Event("State of Power (SvS)", { tr("alle 4 Wochen (ab Tag ~80)", "every 4 weeks (from day ~80)") },
            { tr("Vorbereitungstage sammeln, Samstag Kampf – Dauer-Rally hilft!", "Collect on prep days, battle on Saturday – non-stop rally helps!") }, 80),
        Event("King of Icefield", { tr("alle 4 Wochen, ca. 2 Wochen nach SvS", "every 4 weeks, about 2 weeks after SvS") },
            { tr("7 Tage, jeden Tag eine andere Aufgabe", "7 days, a different task each day") }, 80),
        Event("Hall of Chiefs", { tr("junge Staaten statt King of Icefield", "young states instead of King of Icefield") },
            { tr("Speed-Ups für die passenden Tage sparen", "Save speed-ups for the matching days") }),
        Event("Canyon Clash", { tr("ca. monatlich, Kampf am Samstag", "about monthly, battle on Saturday") },
            { tr("3 Allianzen gegeneinander, Treibstoff gut einteilen", "3 alliances against each other, manage fuel well") }),
        Event("Alliance Showdown", { tr("ca. monatlich", "about monthly") },
            { tr("Ressourcen & Speed-Ups für die Tagesziele", "Resources & speed-ups for daily goals") }),
        Event("Alliance Mobilization", { tr("ca. monatlich", "about monthly") },
            { tr("Gute Quelle für Feuerkristalle", "Good source of Fire Crystals") }),
        Event("Crazy Joe", { tr("ca. monatlich", "about monthly") },
            { tr("Stadt mit Verstärkungen verteidigen, online sein", "Defend your city with reinforcements, be online") }),
    )

    /**
     * Typischer 4-Wochen-Rhythmus in älteren Staaten (Woche 1 nach SvS = Showdown + Foundry,
     * Woche 2 = King of Icefield, Woche 3 = Mobilization + Canyon + Foundry, Woche 4 = SvS).
     */
    fun wocheImZyklus(woche: Int, alterTage: Int): List<String> {
        val jung = alterTage < 80
        return when (((woche % 4) + 4) % 4) {
            0 -> listOf(if (jung) "Hall of Chiefs" else "Alliance Showdown", "Foundry Battle")
            1 -> listOf(if (jung) "Hall of Chiefs" else "King of Icefield", "Frostfire Mine")
            2 -> listOf("Alliance Mobilization", "Canyon Clash", "Foundry Battle")
            else -> listOf(if (jung) "Hall of Chiefs" else "State of Power (SvS)", "Frostfire Mine")
        }
    }
}
