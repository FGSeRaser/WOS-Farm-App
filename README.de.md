<div align="center">

# ❄️ WOS Farm

### Bot & Begleiter für **Whiteout Survival** – direkt auf dem Handy

**Einmal vorspielen, der Bot spielt es nach.** Polar Terror, Dauer-Rally beim SvS, Dailys, automatisch heilen –
dazu Staats-Zeitplan, Feuerkristall-Rechner und eine große Guide-Sammlung.

[![Download](https://img.shields.io/github/v/release/FGSeRaser/WOS-Farm-App?label=APK%20laden&style=for-the-badge&color=66c0f4&logo=android&logoColor=white)](https://github.com/FGSeRaser/WOS-Farm-App/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/FGSeRaser/WOS-Farm-App/apk.yml?style=for-the-badge&label=Build&logo=githubactions&logoColor=white)](https://github.com/FGSeRaser/WOS-Farm-App/actions)
![Android](https://img.shields.io/badge/Android-11%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Ohne Root](https://img.shields.io/badge/Root-nicht%20n%C3%B6tig-ff8a3d?style=for-the-badge)
![Sprachen](https://img.shields.io/badge/Sprache-DE%20%7C%20EN-b8e4ff?style=for-the-badge)

[🇬🇧 English](README.md) · **🇩🇪 Deutsch**

von **[FGSeRaser](https://github.com/FGSeRaser)**

</div>

---

## ✨ Was die App kann

| | Funktion | Was passiert |
|---|---|---|
| 🤖 | **Polar Terror** | Startet Rallys in Runden mit zufälligen Pausen – überspringt Polar Terror, die schon jemand markiert hat |
| ⚔️ | **Dauer-Rally (SvS)** | Eine Rally nach der anderen ohne Pause – ideal für den Bestien-Tag |
| 🩹 | **Automatisch heilen** | Erkennt das kleine Heilen-Zeichen auf der Weltkarte, heilt und fordert Allianz-Hilfe an |
| 📋 | **Dailys** | Allianz-Technologie, Geheimdienst, Abenteuer-Kisten, Sammeln – oder jeder Ablauf, den du aufnimmst |
| ⏺ | **Aufnahme** | Einmal vorspielen. Jeder Tipp wird mit einem kleinen Bild vom Knopf gespeichert. Beim Abspielen sucht der Bot den Knopf – findet er ihn nicht, tippt er an der aufgenommenen Stelle |
| ❄️ | **Schwebende Blase** | Starten / stoppen, aufnehmen und Screenshots machen, ohne das Spiel zu verlassen |
| 💬 | **Gespeicherte Texte** | Rekrutierung, Allianz-Regeln, Erinnerungen – in der Blase über dem Spiel 💬 antippen, Text ist für den Chat kopiert |
| 🖼 | **Bilder-Trainer** | Knöpfe aus einem Screenshot ausschneiden, testen was erkannt wird, sehen welche Bilder noch fehlen |
| 💻 | **PC-Bot-Import** | Den Ordner `WOS-Farm-Bot` (Skripte, Bilder, Config) als ZIP übernehmen – gleiche Skriptsprache |
| 🏰 | **Dein Staat** | Staatsnummer und Alter eintragen → Helden-Generation, FC-Stufe, was als Nächstes kommt (mit Datum), 4-Wochen-Event-Rhythmus |
| 🔥 | **Feuerkristall-Rechner** | Kosten bis FC10 pro Gebäude oder ganze Stufe, Voraussetzungen und „Reicht das?“ |
| 📚 | **Guides** | Experten-Siegel pro Stufe & Reihenfolge, SvS-Vorbereitungstage, beste Helden pro Generation, Bärenjagd-Aufstellungen, Haustiere, Ausrüstung & Charms |
| ⬆️ | **Automatische Updates** | Die App schaut bei GitHub nach neuen Versionen und installiert sie selbst |
| 🌍 | **Deutsch & Englisch** | Jederzeit in den Einstellungen umschaltbar |

## 🚀 Installieren

1. **`WOS-Farm-App.apk`** aus dem [neuesten Release](https://github.com/FGSeRaser/WOS-Farm-App/releases/latest) laden und installieren.
2. App öffnen → **🤖 Bot** → **Einschalten** → **WOS Farm Bot** in den Bedienungshilfen aktivieren.
   > Ausgegraut? Android sperrt das bei Apps außerhalb vom Play Store: **App-Info → ⋮ → Eingeschränkte Einstellungen zulassen**, dann nochmal.
3. Bilder: entweder den PC-Bot-Ordner als ZIP importieren (**🖼 Bilder → ZIP importieren**) oder selbst ausschneiden (Blase **📸** im Spiel, dann in der App ausschneiden).
4. Whiteout Survival auf der Weltkarte öffnen und einen Ablauf starten – in der App oder mit der Blase ❄️.

## ⏺ So funktioniert die Aufnahme

```
⏺ starten  →  Ablauf im Spiel vorspielen  →  ⏹ fertig
```

Eine durchsichtige Schicht liegt über dem Spiel, merkt sich jeden Tipp (Stelle, Zeit und ein kleines Bild drumherum) und gibt ihn sofort ans Spiel weiter. Heraus kommt ein normales Skript, das du Schritt für Schritt bearbeiten kannst:

```text
klick rec_truhe_1 52.3 61.0     # Bild suchen und tippen – sonst bei 52,3 % / 61,0 % tippen
warte 2.5
wische 80 50 20 50 400
zurueck
fertig
```

## 📝 Skript-Befehle

| Befehl | Bedeutung |
|---|---|
| `tippe bild` / `tippe? bild` | aufs Bild warten und tippen (`?` = nur wenn zu sehen) |
| `klick bild x y [sek]` | Aufnahme-Schritt: Bild, sonst feste Stelle in Prozent (optional halten) |
| `erwarte bild` | warten bis zu sehen, ohne zu tippen |
| `warte 2` · `warte 1-3` | Sekunden warten (zufällig) |
| `mitte` · `punkt 50 85` · `wische 50 70 50 30 [ms]` | Mitte / Punkt / Wischen in Prozent |
| `zoom_raus` · `zurueck` | mit zwei Fingern rauszoomen / Android-Zurück |
| `wenn bild: …` · `wenn_nicht bild: …` | Bedingung – z. B. `abbrechen`, `pause 30`, `fertig`, `stopp` |
| `wiederhole 3: …` · `rufe skript wert` | wiederholen · anderes Skript (`$1` = wert) |
| `tippe_eins a b c` · `tippe_oft bild 25` · `halte bild 10` · `ziehe bild -75 0` | erstes sichtbares · 25× tippen · halten · ziehen |
| `tippe_knopf? bild blau unten 8` | Bild, sonst der breite farbige Knopf im Bereich |
| `wische_bis a\|b 15 50 85 50 6` · `suche_karte bild 24` | wischen bis sichtbar · Karte spiralförmig absuchen |

## 🛠 Selbst bauen

Jeder Push baut die APK mit GitHub Actions (`.github/workflows/apk.yml`) und legt auf `main` ein Release an (nur die 3 neuesten bleiben).
Damit Updates über die alte Version installiert werden können, die Repository-Secrets `KEYSTORE_BASE64` und `KEYSTORE_PASSWORD` anlegen.

Technik: Kotlin · Jetpack Compose · OpenCV (Template-Matching) · Android-Bedienungshilfe (Gesten + Screenshots, ab Android 11).

## ⚠️ Hinweis

Inoffizielles Fan-Projekt, **nicht verbunden mit Century Games**. Automatisierung ist laut den Spielregeln verboten und kann zur Sperre führen – nur auf eigenes Risiko, am besten nur mit einem Farm-Account. Die Spieldaten in den Guides stammen aus Community-Quellen und können sich mit Updates ändern.

<div align="center">

Mit ❄️ gemacht von **[FGSeRaser](https://github.com/FGSeRaser)**

</div>
