package de.fgseraser.wosfarm.bot

import de.fgseraser.wosfarm.tr

/** Die Bilder, die die mitgelieferten Skripte benutzen – mit kurzer Erklärung, was man ausschneiden soll. */
object BilderListe {
    private val liste: Map<String, Pair<String, String>> = linkedMapOf(
        "weltkarte_knopf" to ("Knopf unten rechts, der von der Stadt auf die Weltkarte wechselt" to "Bottom-right button that switches from city to world map"),
        "stadt_knopf" to ("Auf der Weltkarte der Knopf unten rechts zurück in die Stadt" to "On the world map, the bottom-right button back to the city"),
        "beenden_dialog" to ("Ein Stück Text vom Fenster „Spiel beenden?“" to "A piece of text from the 'Exit game?' window"),
        "beenden_nein" to ("Im Fenster „Spiel beenden?“ der Knopf Nein/Abbrechen" to "In the 'Exit game?' window the No/Cancel button"),
        "schliessen_x" to ("Das X zum Schließen eines Fensters" to "The X that closes a window"),
        "lupe" to ("Lupe/Suche auf der Weltkarte" to "Magnifier/search on the world map"),
        "polar_reiter" to ("Im Suchfenster das Symbol für Polar Terror" to "In the search window the Polar Terror icon"),
        "suchen_knopf" to ("Der Knopf „Suchen“ im Suchfenster" to "The 'Search' button in the search window"),
        "rally_knopf" to ("Nach dem Antippen des Polar Terror: der Knopf „Rally“" to "After tapping the Polar Terror: the 'Rally' button"),
        "rally_zeit" to ("Im Rally-Fenster die Rally-Zeit (z. B. 5 Min.) – optional" to "In the rally window the rally time (e.g. 5 min) – optional"),
        "rally_bestaetigen" to ("Im Rally-Fenster der Bestätigen-Knopf (falls es ihn gibt)" to "In the rally window the confirm button (if there is one)"),
        "marsch_knopf" to ("Bei der Truppenauswahl der Knopf „Marsch“" to "In troop selection the 'March/Deploy' button"),
        "schon_belegt" to ("Der Bildschirm/die Meldung: jemand anderes hat diesen Polar Terror schon markiert/belegt – ein eindeutiges Stück" to "The screen/message: someone else already marked/occupied this Polar Terror – a unique piece"),
        "keine_ausdauer" to ("Die Meldung „nicht genug Ausdauer“ – ein Stück vom Text" to "The 'not enough stamina' message – a piece of the text"),
        "keine_marschplaetze" to ("Die Meldung: keine Marsch-Plätze frei – ein Stück vom Text" to "The message: no free march slots – a piece of the text"),
        "heilen_symbol" to ("Weltkarte: das kleine Heilen-Zeichen, das bei Verletzten auftaucht – nur das Zeichen ausschneiden" to "World map: the small heal sign that shows up when troops are wounded – crop just the sign"),
        "heilen_knopf" to ("Im Heilen-Fenster der Knopf „Heilen“" to "In the heal window the 'Heal' button"),
        "hilfe_knopf" to ("Der Knopf für Allianz-Hilfe (Hände-Symbol)" to "The alliance help button (hands icon)"),
        "zurueck_pfeil" to ("Der blaue Zurück-Pfeil oben links" to "The blue back arrow top left"),
        "allianz_knopf" to ("Knopf „Allianz“ unten in der Leiste" to "'Alliance' button in the bottom bar"),
        "technologie_knopf" to ("Im Allianz-Menü der Knopf „Technologie“" to "In the alliance menu the 'Technology' button"),
        "lang_lebe_allianz" to ("In der Allianz-Technologie „Lang lebe unsere Allianz“" to "In alliance tech 'Long live our alliance'"),
        "beitragen_knopf" to ("Im Technologie-Fenster der Knopf „Beitragen“" to "In the tech window the 'Contribute' button"),
        "fenster_x" to ("Das blaue X, das das Beitragen-Fenster schließt" to "The blue X that closes the contribute window"),
        "geheimdienst_zeichen" to ("Weltkarte: das runde gelb-blaue Geheimdienst-Zeichen" to "World map: the round yellow-blue intel sign"),
        "geheimdienst_zurueck" to ("Im Geheimdienst der hellere Zurück-Pfeil oben links" to "In intel the lighter back arrow top left"),
        "alle_ausfuehren" to ("Im Geheimdienst unten links „Alle ausführen“" to "In intel bottom left 'Execute all'"),
        "alles_einfordern" to ("Im Geheimdienst „Alles einfordern“" to "In intel 'Claim all'"),
        "abenteuer_karte" to ("In der Stadt ganz links die Schatzkarte" to "In the city far left the treasure map"),
        "bestiengehege" to ("In der Stadt ganz links das Bestiengehege" to "In the city far left the beast cage"),
        "abenteuer_knopf" to ("Der Knopf „Abenteuer“" to "The 'Adventure' button"),
        "kiste_gold" to ("Abenteuer: goldene Kiste" to "Adventure: gold chest"),
        "kiste_lila" to ("Abenteuer: lila Kiste" to "Adventure: purple chest"),
        "kiste_blau" to ("Abenteuer: blaue Kiste" to "Adventure: blue chest"),
        "begleittier_knopf" to ("„Wähle Begleittier aus“" to "'Choose companion'"),
        "start_knopf" to ("Der Knopf „Start“ im Abenteuer" to "The 'Start' button in adventure"),
        "fleisch" to ("Suche: das Fleisch-Feld" to "Search: the meat tile"),
        "holz" to ("Suche: das Holz-Feld" to "Search: the wood tile"),
        "kohle" to ("Suche: das Kohle-Feld" to "Search: the coal tile"),
        "eisen" to ("Suche: das Eisen-Feld" to "Search: the iron tile"),
        "sammeln_knopf" to ("Der Knopf „Sammeln“ am Rohstoff-Feld" to "The 'Gather' button on the resource tile"),
        "einsetzen_knopf" to ("Bei der Truppenauswahl „Einsetzen“" to "In troop selection 'Deploy'"),
    )

    fun namen() = liste.keys.toList()
    fun beschreibung(name: String): String = liste[name]?.let { tr(it.first, it.second) }
        ?: if (name.startsWith("rec_")) tr("aus einer Aufnahme", "from a recording") else tr("eigenes Bild", "custom picture")
}
