package de.fgseraser.wosfarm.game

import de.fgseraser.wosfarm.tr

/**
 * Das Wissen der App: Guides in eigenen Worten, zusammengetragen aus Community-Quellen (Stand Dez. 2026).
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */
sealed class Block {
    class Text(val de: String, val en: String) : Block()
    class Punkte(val liste: List<Pair<String, String>>) : Block()
    class Tabelle(val kopf: List<String>, val zeilen: List<List<String>>) : Block()
    class Zwischen(val de: String, val en: String) : Block()
}

data class Kapitel(val symbol: String, val de: String, val en: String, val bloecke: List<Block>) {
    val titel get() = tr(de, en)
    /** Für die Suche: aller Text in der aktuellen Sprache. */
    fun volltext(): String = (listOf(titel) + bloecke.flatMap { b ->
        when (b) {
            is Block.Text -> listOf(tr(b.de, b.en))
            is Block.Zwischen -> listOf(tr(b.de, b.en))
            is Block.Punkte -> b.liste.map { tr(it.first, it.second) }
            is Block.Tabelle -> b.kopf + b.zeilen.flatten()
        }
    }).joinToString(" ").lowercase()
}

private fun p(de: String, en: String) = de to en

object Wissen {
    /** Als Getter, damit die Tabellen-Köpfe beim Sprachwechsel neu übersetzt werden. */
    val kapitel: List<Kapitel> get() = listOf(

        Kapitel("🚀", "Grundregeln für jeden Account", "Ground rules for every account", listOf(
            Block.Punkte(listOf(
                p("Der Ofen ist das Wichtigste – fast kein Gebäude darf höher sein als er. Andere Gebäude nur so weit, wie der nächste Ofen-Level es verlangt.",
                    "The Furnace comes first – almost no building can be higher. Upgrade other buildings only as far as the next Furnace level needs."),
                p("Ab Tag 1 in eine aktive Allianz: Hilfe verkürzt Bau und Forschung, dazu Rallys, Geschenke, Gebiet und Shop.",
                    "Join an active alliance on day 1: help shortens building and research, plus rallies, gifts, territory and shop."),
                p("Bau- und Forschungsschlangen nie leer stehen lassen.", "Never leave building and research queues idle."),
                p("Truppen sofort auf die höchste Stufe befördern, die der Ofen erlaubt – zu niedrige Truppenstufen sind später teuer aufzuholen.",
                    "Promote troops to the highest tier your Furnace allows right away – low tiers are expensive to fix later."),
                p("Pro Truppentyp (Infanterie, Lanze, Schütze) einen starken Helden der aktuellen Generation ausbauen, nicht alte Helden, die bald überholt werden.",
                    "Build one strong current-gen hero per troop type (infantry, lancer, marksman), not old heroes that will soon be outclassed."),
                p("Vor PvP-Events keine Ressourcen über dem geschützten Lager liegen lassen.", "Before PvP events don't leave resources above the protected storage."),
                p("Kohle im Blick behalten – eine kalte Stadt kommt nicht voran.", "Watch your coal – a frozen city can't progress."),
                p("Geschenk-Codes einlösen und die Dailys/Event-Ziele machen – dafür gibt es Helden-EP, Splitter und Speed-Ups.",
                    "Redeem gift codes and do dailies/event goals – they give hero XP, shards and speed-ups."),
            ))
        )),

        Kapitel("🦸", "Welche Helden ausbauen?", "Which heroes to build?", listOf(
            Block.Text("F2P-Weg aus der Community – pro Generation, wen es sich lohnt:", "Community F2P path – who is worth it per generation:"),
            Block.Tabelle(listOf("Gen", tr("Ausbauen", "Build"), tr("Warum", "Why")), listOf(
                listOf("1", "Molly", tr("Kontrolle & Flächenschaden, gut bis Mia kommt", "Control & AoE, good until Mia arrives")),
                listOf("1", "Gina, Jasser", tr("Gina günstig über Gina's Revenge; Jasser = Rally-Mitläufer mit Schadens-Buff", "Gina cheap via Gina's Revenge; Jasser = rally joiner with damage buff")),
                listOf("1", "Zinman", tr("nur bis 3 Sterne (Bauzeit/Kosten)", "only up to 3 stars (build time/cost)")),
                listOf("2", "Flint", tr("Standard-Rallyführer für Polar Terror", "go-to rally leader for Polar Terror")),
                listOf("3", "Mia", tr("eine der besten Langzeit-Investitionen für F2P", "one of the best long-term F2P investments")),
                listOf("4", "Ahmose", tr("stabile Front (Infanterie)", "sturdy frontline (infantry)")),
                listOf("5", "Hector", tr("Truppenangriff für Rallys", "troop attack buff for rallies")),
                listOf("8", "Gatot", tr("sehr zäh, ersetzt Hector", "very tanky, replaces Hector")),
                listOf("9", "Magnus", tr("Infanterie, skaliert lange mit", "infantry, scales for a long time")),
                listOf("10", "Blanchette", tr("hoher Grundschaden, sichere F2P-Wahl", "high base damage, safe F2P pick")),
                listOf("11", "Eleonora", tr("Reflektier-Schild + Team-Buffs", "reflect shield + team buffs")),
            )),
            Block.Zwischen("Weniger investieren", "Invest less"),
            Block.Punkte(listOf(
                p("Sergey und Natalia schnell ersetzen, keine teuren Materialien reinstecken.", "Replace Sergey and Natalia quickly, no premium materials."),
                p("Reina ist launisch (zufallsabhängig).", "Reina is inconsistent (proc-based)."),
                p("Smith, Cloris, Eugene nur für passives Einkommen.", "Smith, Cloris, Eugene only for passive income."),
            )),
            Block.Zwischen("Splitter bekommen", "Getting shards"),
            Block.Punkte(listOf(
                p("Glücksrad: für F2P meist der einzige sichere Weg zu Mythic-Helden – ein garantierter Mythic pro Generation.",
                    "Lucky Wheel: usually the only reliable F2P way to Mythic heroes – one guaranteed Mythic per generation."),
                p("Allgemeine Mythic-Splitter für Helden aufheben, die es nicht im Glücksrad gibt.", "Save general Mythic shards for heroes not on the Lucky Wheel."),
            )),
        )),

        Kapitel("🎓", "Experten: Siegel & Reihenfolge", "Experts: sigils & order", listOf(
            Block.Text("Experten gibt es in der Dawn Academy (ab Ofen 25, je nach Staat-Fortschritt). Zuneigung hebt die Beziehungsstufe, Bücher des Wissens verbessern die Fähigkeiten, Siegel braucht man an jeder 10er-Stufe. Erst eigene Siegel, gemeinsame Siegel füllen den Rest auf.",
                "Experts are in the Dawn Academy (from Furnace 25, depending on state progress). Affinity raises the relationship level, Books of Knowledge improve skills, sigils are needed at every 10-level step. Own sigils first, common sigils fill the rest."),
            Block.Zwischen("Siegel pro Stufe", "Sigils per level"),
            Block.Tabelle(listOf(tr("Stufe", "Level"), "Cyrille/Agnes", "Holger/Ronne/Justus", "Baldur", "Kathy", "Fabian", "Valeria", "Romulus", "Gareth"), listOf(
                listOf(tr("Bekannt 1", "Acq 1"), "5", "8", "6", "10", "12", "20", "20", "30"),
                listOf(tr("Bekannt 2", "Acq 2"), "10", "16", "12", "20", "24", "40", "40", "60"),
                listOf(tr("Bekannt 3", "Acq 3"), "15", "24", "18", "30", "36", "60", "80", "120"),
                listOf(tr("Locker 1", "Casual 1"), "20", "32", "24", "40", "48", "80", "120", "180"),
                listOf(tr("Locker 2", "Casual 2"), "25", "40", "30", "50", "60", "100", "160", "240"),
                listOf(tr("Locker 3", "Casual 3"), "30", "48", "36", "60", "72", "120", "200", "300"),
                listOf(tr("Eng 1", "Close 1"), "35", "56", "42", "70", "84", "140", "240", "360"),
                listOf(tr("Eng 2", "Close 2"), "40", "64", "48", "80", "96", "160", "280", "420"),
                listOf(tr("Eng 3", "Close 3"), "45", "72", "54", "90", "108", "180", "320", "480"),
                listOf(tr("Vertraut", "Intimate"), "50", "80", "60", "100", "120", "200", "360", "540"),
                listOf(tr("Gesamt", "Total"), "275", "440", "330", "550", "660", "1.100", "1.820", "2.730"),
            )),
            Block.Text("Jede Zeile = Siegel für diesen einen Schritt.", "Each row = sigils for that single step."),
            Block.Zwischen("Wer ist wofür?", "Who is for what?"),
            Block.Punkte(listOf(
                p("Agnes – Bau, Geheimdienst, Ausdauer: für fast jeden die erste Wahl.", "Agnes – building, intel, stamina: first pick for almost everyone."),
                p("Cyrille – Bärenjagd.", "Cyrille – Bear Hunt."),
                p("Holger – Arena · Romulus – Truppen & Rallys (sehr teuer).", "Holger – Arena · Romulus – troops & rallies (very expensive)."),
                p("Baldur – Allianz · Fabian – Foundry / Tundra Hellfire.", "Baldur – Alliance · Fabian – Foundry / Tundra Hellfire."),
                p("Valeria – SvS · Ronne – Tundra-Trucks · Kathy – Frostfire Mine.", "Valeria – SvS · Ronne – Tundra Trucks · Kathy – Frostfire Mine."),
                p("Gareth – Truppen/Lazarett · Justus – Erkundung, Haustiere, Trek-Truhen (nach Gen 5).", "Gareth – troops/infirmary · Justus – exploration, pets, trek chests (after Gen 5)."),
            )),
            Block.Zwischen("Empfohlene Ziele", "Recommended targets"),
            Block.Punkte(listOf(
                p("Agnes so schnell wie möglich auf Locker 2 – meist der erste Experte auf 100.", "Agnes to Casual 2 ASAP – usually the first expert to 100."),
                p("Cyrille auf Locker 1, Maximum hat keine Eile.", "Cyrille to Casual 1, maxing is no rush."),
                p("Holger nach und nach auf Locker 2.", "Holger gradually to Casual 2."),
                p("Baldur sofort wenn er kommt, bis Eng 2 (dann Fähigkeiten max).", "Baldur right when he arrives, up to Close 2 (skills max then)."),
                p("Fabian auf Bekannt 3 (+70 % Arsenal-Marken) – überspringen, wenn du keine Foundry spielst.", "Fabian to Acquaintance 3 (+70% Arsenal Tokens) – skip if you don't play Foundry."),
                p("Valeria: F2P schnell auf Bekannt 3, dann Locker 1.", "Valeria: F2P quickly to Acquaintance 3, then Casual 1."),
                p("Kathy nur, wenn du Frostfire Mine spielst · Gareth auf Bekannt 3 (20 Tagestruhen).", "Kathy only if you play Frostfire Mine · Gareth to Acquaintance 3 (20 daily chests)."),
                p("Justus: für F2P ein Muss, bis Eng 2.", "Justus: a must for F2P, up to Close 2."),
                p("Romulus: keine gemeinsamen Siegel reinstecken, außer du gibst viel Geld aus.", "Romulus: no common sigils unless you spend big."),
                p("Erste Stufen nicht aufsparen – sie kosten wenig und bringen viel.", "Don't hold back the first levels – they're cheap and strong."),
            )),
        )),

        Kapitel("⚔️", "SvS (State of Power)", "SvS (State of Power)", listOf(
            Block.Text("Ab Tag ~80 alle 4 Wochen: 2 Tage Matchmaking, 5 Vorbereitungstage (Montag bis Samstag 10:00 UTC), dann 12 Stunden Kampf am Samstag (10–22 Uhr UTC). Mindestens Ofen 16.",
                "From day ~80 every 4 weeks: 2 days matchmaking, 5 prep days (Monday to Saturday 10:00 UTC), then a 12-hour battle on Saturday (10–22 UTC). Furnace 16 minimum."),
            Block.Zwischen("Die 5 Vorbereitungstage", "The 5 prep days"),
            Block.Tabelle(listOf(tr("Tag", "Day"), tr("Thema", "Theme"), tr("Punkte bringt", "Scores")), listOf(
                listOf("1", tr("Stadtbau", "City Construction"), tr("Bau-Speed-Ups, Feuerkristalle, veredelte FC", "construction speed-ups, Fire Crystals, refined FC")),
                listOf("2", tr("Grundfähigkeiten", "Basic Skills Up"), tr("Forschungs-Speed-Ups, FC-Splitter", "research speed-ups, FC shards")),
                listOf("3", tr("Bestien jagen", "Beast Slay"), tr("Bestien mit Ausdauer erlegen", "killing beasts with stamina")),
                listOf("4", tr("Heldenausbau", "Hero Development"), tr("Mythic-Splitter, Ausrüstungs-Teile, Essenzsteine, Charms, Häuptlingsausrüstung", "Mythic shards, gear widgets, essence stones, charms, chief gear")),
                listOf("5", tr("Kraftschub", "Power Boost"), tr("Trainings-Speed-Ups und Truppen – je höher die Stufe, desto mehr", "training speed-ups and troops – higher tier scores far more")),
            )),
            Block.Text("Die Tage können sich je nach Version verschieben – im Spiel nachsehen, was heute zählt.", "Days can shift with game versions – check in-game what counts today."),
            Block.Zwischen("Tipps", "Tips"),
            Block.Punkte(listOf(
                p("Nur das passende Thema zählt am jeweiligen Tag – nichts am falschen Tag verbrauchen.", "Only the matching theme scores that day – don't spend things on the wrong day."),
                p("Speed-Ups, Kristalle, Splitter und Trainings-Ressourcen bis zum passenden Tag aufheben – ab ca. 2 Wochen vorher sparen.", "Hold speed-ups, crystals, shards and training resources until their day – start saving about 2 weeks before."),
                p("Ein langes Ofen-Upgrade am Stadtbau-Tag starten zählt sofort voll.", "Starting a long Furnace upgrade on construction day counts in full right away."),
                p("Lange Forschung am Forschungstag starten, lange Trainings so legen, dass sie am Truppentag fertig werden.", "Start long research on research day, time long training to finish on troop day."),
                p("Gems vor dem SvS sparen – ca. 2.250 für Wiederbelebungstränke in der Lazarett-Phase behalten.", "Save gems before SvS – keep about 2,250 for revival potions in the triage phase."),
                p("PvP-Punkte zählen nur gegen Gegner innerhalb von 3 Ofen-Stufen.", "PvP points only count against targets within 3 Furnace levels."),
                p("Kampf: die 3 kostenlosen Teleporter klug einsetzen. Wer die Vorbereitung gewinnt, greift an und bekommt Heil- und Lazarett-Buffs.", "Battle: use the 3 free teleporters wisely. Whoever wins prep attacks and gets healing and infirmary buffs."),
                p("Schild an, sobald du fertig bist. Allianz nicht vor der Auswertung verlassen.", "Shield up as soon as you're done. Don't leave the alliance before the tally."),
                p("Mit der Allianz absprechen, Hilfe nutzen – Truppen-Wiederbelebung bis max. 90 %.", "Coordinate with the alliance, use help – troop revival up to 90% max."),
                p("Bestien Stufe 26–30 per Rally lohnen sich auch zwischen den SvS.", "Rallying level 26–30 beasts is worth it between SvS too."),
                p("⚔️ Die Dauer-Rally der App startet am Bestien-Tag eine Rally nach der anderen und überspringt belegte Polar Terror.", "⚔️ The app's non-stop rally starts one rally after another on beast day and skips occupied Polar Terrors."),
            )),
        )),

        Kapitel("🐻", "Bärenjagd: Aufstellungen", "Bear Hunt: formations", listOf(
            Block.Text("Rally-Führer pro Generation (Infanterie / Lanze / Schütze). Verhältnis = Infanterie/Lanze/Schütze in Zehnteln. Quelle: Community-Grafik von King & Zilee.",
                "Rally leaders per generation (infantry / lancer / marksman). Ratio = infantry/lancer/marksman in tenths. Source: community chart by King & Zilee."),
            Block.Tabelle(listOf("Gen", tr("Beste", "Best"), "F2P", tr("Verhältnis", "Ratio")), listOf(
                listOf("1", "Jeronimo · Molly · Bahiti", "Sergey · Molly · Bahiti", "3/3/4"),
                listOf("2", "Jeronimo · Philly · Alonso", "Flint · Molly · Bahiti", "2/3/5 · 3/3/4"),
                listOf("3", "Natalia · Mia · Alonso", "Flint · Mia · Bahiti", "1/2/7 · 2/4/4"),
                listOf("4", "Jeronimo · Reina · Alonso", "Flint · Mia · Lynn", "1/3/6 · 1/1/8"),
                listOf("5", "Jeronimo · Reina · Gwen", "Hector · Mia · Lynn", "1/3/6 · 1/1/8"),
                listOf("6", "Jeronimo · Reina · Wayne", "Hector · Renee · Lynn", "1/3/6 · 1/2/7"),
                listOf("7", "Jeronimo · Mia · Bradley", "Hector · Mia · Bradley", "1/1/8"),
                listOf("8", "Jeronimo · Mia · Bradley", "Hector · Mia · Bradley", "1/1/8"),
                listOf("9", "Jeronimo · Mia · Bradley", "Hector · Mia · Bradley", "1/1/8"),
                listOf("10", "Jeronimo · Mia · Blanchette", "Hector · Mia · Blanchette", "1/1/8"),
                listOf("11", "Jeronimo · Mia · Rufus", "Hector · Mia · Blanchette", "1/1/8"),
                listOf("12", "Jeronimo · Mia · Rufus", "Hector · Mia · Blanchette", "1/1/8"),
            )),
            Block.Punkte(listOf(
                p("Ab Gen 7 fast alles in Schützen – die Falle vorher verstärken.", "From Gen 7 nearly everything into marksmen – upgrade the trap first."),
                p("Kein Jeronimo? Natalia (früh), Hector (F2P) oder Magnus/Gregory (ab Gen 9).", "No Jeronimo? Natalia (early), Hector (F2P) or Magnus/Gregory (Gen 9+)."),
                p("Rufus schlägt Ligeia beim Bärenschaden.", "Rufus beats Ligeia for bear damage."),
                p("Cyrille (Experte) bringt extra Bärenjagd-Belohnungen.", "Cyrille (expert) gives extra Bear Hunt rewards."),
            )),
        )),

        Kapitel("🛡", "Ausrüstung & Charms", "Gear & charms", listOf(
            Block.Zwischen("Häuptlingsausrüstung (ab Ofen 22)", "Chief Gear (from Furnace 22)"),
            Block.Punkte(listOf(
                p("Reihenfolge: Infanterie (Mantel + Hose) → Schütze (Gürtel + Waffe) → Lanze (Hut + Uhr).", "Order: infantry (coat + pants) → marksman (belt + weapon) → lancer (hat + watch)."),
                p("Erst alle 6 Teile herstellen, dann gleichmäßig hochziehen – höchstens 1–2 Stufen Unterschied.", "Craft all 6 pieces first, then level evenly – at most 1–2 levels apart."),
                p("In 3er-Sets aufwerten, damit der Set-Bonus aktiv wird.", "Upgrade in sets of 3 so the set bonus kicks in."),
                p("Wer nur Bärenjagd-Punkte will, darf Schützen zuerst nehmen – im PvP ein kleiner Nachteil.", "If you only want Bear Hunt points, marksmen first is okay – a small PvP disadvantage."),
            )),
            Block.Zwischen("Charms (ab Ofen 25)", "Charms (from Furnace 25)"),
            Block.Punkte(listOf(
                p("18 Charms: 3 Plätze auf jedem der 6 Teile, geben Leben und Tödlichkeit für den Truppentyp.", "18 charms: 3 slots on each of the 6 pieces, giving health and lethality for that troop type."),
                p("Kosten steigen oben stark – planen statt wild hochziehen.", "Costs rise sharply at the top – plan instead of rushing."),
            )),
            Block.Zwischen("Heldenausrüstung", "Hero gear"),
            Block.Punkte(listOf(
                p("Priorität: Infanterie-Leben → Schützen-Tödlichkeit → Lanzen-Tödlichkeit → Schützen-Leben → Infanterie-Tödlichkeit.", "Priority: infantry health → marksman lethality → lancer lethality → marksman health → infantry lethality."),
                p("Stiefel & Brille = Tödlichkeit, Gürtel & Handschuhe = Leben.", "Boots & goggles = lethality, belt & gloves = health."),
            )),
        )),

        Kapitel("🐾", "Haustiere", "Pets", listOf(
            Block.Text("Haustiere wirken für die ganze Stadt, egal welche Helden du nimmst. Gefüttert wird im Bestiengehege mit Tierfutter (z. B. aus dem Beast-Whisperer-Event).",
                "Pets buff your whole city, no matter which heroes you use. Feed them in the Beast Cage with pet food (e.g. from the Beast Whisperer event)."),
            Block.Zwischen("Rangliste (Kampf)", "Tier list (combat)"),
            Block.Tabelle(listOf("Tier", tr("Haustiere", "Pets")), listOf(
                listOf("S", "Cave Lion, Snow Ape, Iron Rhino, Saber-tooth Tiger, Frostscale Chameleon"),
                listOf("A", "Frost Gorilla, Mammoth, Snow Leopard, Titan Roc"),
                listOf("B", "Cave Hyena, Musk Ox, Arctic Wolf, Giant Tapir, Giant Elk"),
            )),
            Block.Zwischen("Wann kommen sie?", "When do they arrive?"),
            Block.Tabelle(listOf(tr("Tag", "Day"), tr("Haustiere", "Pets")), listOf(
                listOf("~54", "Cave Hyena, Arctic Wolf, Musk Ox"),
                listOf("~90", "Titan Roc, Giant Tapir"),
                listOf("~140", "Giant Elk, Snow Leopard"),
                listOf("~200", "Cave Lion, Snow Ape"),
                listOf("~280", "Iron Rhino, Saber-tooth Tiger"),
                listOf("~370", "Mammoth"),
            )),
            Block.Zwischen("Was sie können (Beispiele)", "What they do (examples)"),
            Block.Punkte(listOf(
                p("Cave Hyena: kurzer Bau-Buff – vor dem Ofen-Upgrade zünden.", "Cave Hyena: short construction buff – pop it before a Furnace upgrade."),
                p("Musk Ox: schnelleres Sammeln, Abklingzeit sinkt mit dem Level von 10 auf 6 Stunden.", "Musk Ox: faster gathering, cooldown drops from 10 to 6 hours with levels."),
                p("Snow Leopard: +30 % Marschtempo und −5 % gegnerische Tödlichkeit – wichtig für F2P, schaltet Cave Lion frei.", "Snow Leopard: +30% march speed and −5% enemy lethality – key for F2P, unlocks Cave Lion."),
                p("Cave Lion: mehr Truppenangriff.", "Cave Lion: more troop attack."),
                p("Saber-tooth Tiger: +10 % Tödlichkeit für 2 Stunden.", "Saber-tooth Tiger: +10% lethality for 2 hours."),
                p("Mammoth: Verteidigungs-Haut für deine Truppen.", "Mammoth: defensive skin for your troops."),
                p("Rally-Führer: Iron Rhino, Cave Lion, Saber-tooth Tiger.", "Rally leaders: Iron Rhino, Cave Lion, Saber-tooth Tiger."),
            )),
            Block.Zwischen("Ausbauen", "Upgrading"),
            Block.Punkte(listOf(
                p("Alle 10 Level braucht es Aufstiegs-Items, Tränke ab Level 30, Seren ab Level 50.", "Every 10 levels you need advancement items, potions from level 30, serums from level 50."),
                p("Früh: Cave Hyena, Musk Ox, Arctic Wolf für Bau und Sammeln.", "Early: Cave Hyena, Musk Ox, Arctic Wolf for building and gathering."),
                p("Ab Mitte: Futter und Aufstiegs-Material in Kampf-Tiere (Cave Lion, Saber-tooth, Snow Ape, Iron Rhino); Seren und Wild Marks für die Tiere, die du wirklich nutzt.",
                    "Mid game on: food and advancement materials into combat pets (Cave Lion, Saber-tooth, Snow Ape, Iron Rhino); serums and Wild Marks for the pets you actually field."),
                p("F2P: Aufstiegs- und Wild Marks aufheben, bis Snow Leopard oder Cave Lion da sind.", "F2P: save advancement and Wild Marks until Snow Leopard or Cave Lion arrive."),
                p("Kampf-Fähigkeiten laden meist 20 Stunden, Entwicklungs-Fähigkeiten 23 Stunden.", "Combat skills usually recharge in 20 hours, development skills in 23 hours."),
            )),
        )),

        Kapitel("🔥", "Feuerkristalle kurz erklärt", "Fire Crystals in short", listOf(
            Block.Punkte(listOf(
                p("Ab Tag ~60 geht es nach Ofen 30 mit FC1 weiter – jede FC-Stufe hat 5 Unterstufen.", "From day ~60, Furnace 30 continues with FC1 – each FC level has 5 sub-levels."),
                p("FC4–5 ab Tag ~150, FC6–8 ab Tag ~315 (dann braucht man veredelte Feuerkristalle aus dem Kristall-Labor), FC9–10 ab Tag ~500.", "FC4–5 from day ~150, FC6–8 from day ~315 (then refined Fire Crystals from the Crystal Lab are needed), FC9–10 from day ~500."),
                p("Ofen bis FC10 kostet insgesamt 11.610 Feuerkristalle und 870 veredelte.", "Furnace to FC10 costs 11,610 Fire Crystals and 870 refined in total."),
                p("Jede Ofen-Stufe braucht vorher Botschaft + ein Truppenlager auf der Stufe davor – die Lager wechseln reihum.", "Each Furnace level needs the Embassy + one troop camp at the level before – the camps rotate."),
                p("Genaue Zahlen und „reicht das?“ im 🔥 Rechner.", "Exact numbers and 'is it enough?' in the 🔥 Calculator."),
            )),
        )),

        Kapitel("🗓", "Events im Überblick", "Events at a glance", listOf(
            Block.Punkte(Events.wiederkehrend.map { e -> (e.name + " – " + e.rhythmus() + ": " + e.tipp()).let { it to it } }),
            Block.Text("Deine Event-Wochen mit Datum siehst du unter 🏰 Staat, wenn du den nächsten SvS eingetragen hast.",
                "You'll see your event weeks with dates under 🏰 State once you've entered the next SvS."),
        )),
    )
}
