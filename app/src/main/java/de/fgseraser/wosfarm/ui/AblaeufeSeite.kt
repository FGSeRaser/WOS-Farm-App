package de.fgseraser.wosfarm.ui

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.bot.Ablage
import de.fgseraser.wosfarm.bot.Aufnahme
import de.fgseraser.wosfarm.bot.Auftrag
import de.fgseraser.wosfarm.bot.Bot
import de.fgseraser.wosfarm.bot.FarmService
import de.fgseraser.wosfarm.bot.Skript
import de.fgseraser.wosfarm.tr

@Composable
fun AblaeufeSeite() {
    val ctx = LocalContext.current
    var bearbeite by remember { mutableStateOf<String?>(null) }
    var neu by remember { mutableIntStateOf(0) }
    var neueAufnahme by remember { mutableStateOf(false) }
    var loeschen by remember { mutableStateOf<String?>(null) }
    var alsDaily by remember { mutableStateOf<String?>(null) }
    var hilfe by remember { mutableStateOf(false) }
    val nimmtAuf by Aufnahme.laeuft.collectAsState()
    val schritte by Aufnahme.schritte.collectAsState()

    bearbeite?.let { name -> Editor(name) { bearbeite = null; neu++ }; return }

    val skripte = remember(neu, nimmtAuf) { Ablage.skriptNamen() }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Karte(akzent = if (nimmtAuf) Farbe.Rot else Farbe.Feuer) {
                if (nimmtAuf) {
                    Titel(tr("Aufnahme läuft · $schritte Schritte", "Recording · $schritte steps"), "🔴")
                    Klein(tr("Spiel den Ablauf im Spiel vor. Oben in der Leiste: ↩ = Zurück, ⏹ = fertig.", "Play the routine in the game. In the top bar: ↩ = back, ⏹ = done."))
                    GrosserKnopf("⏹ " + tr("Beenden & speichern", "Stop & save"), Modifier.fillMaxWidth(), farbe = Farbe.Rot) { Aufnahme.beende(); neu++ }
                } else {
                    Titel(tr("Neue Aufnahme", "New recording"), "⏺")
                    Klein(tr("Einmal vorspielen, die App merkt sich jeden Tipp mit Bild. Beim Abspielen sucht sie den Knopf – findet sie ihn nicht, tippt sie an derselben Stelle.",
                        "Play it once, the app remembers every tap with a picture. On replay it looks for the button – if it can't find it, it taps the same spot."))
                    GrosserKnopf("⏺ " + tr("Aufnahme starten", "Start recording"), Modifier.fillMaxWidth(), farbe = Farbe.Feuer) { neueAufnahme = true }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("📜 " + tr("Deine Abläufe", "Your routines") + " (${skripte.size})", fontWeight = FontWeight.Bold, color = Farbe.EisHell, modifier = Modifier.weight(1f))
                TextButton(onClick = { hilfe = !hilfe }) { Text(if (hilfe) tr("Hilfe zu", "Hide help") else "❓ " + tr("Befehle", "Commands")) }
            }
        }
        if (hilfe) item { BefehlsHilfe() }
        itemsIndexed(skripte) { _, name ->
            val zeilen = remember(name, neu) { try { Ablage.skriptDatei(name).readLines().count { it.isNotBlank() && !it.trim().startsWith("#") } } catch (e: Exception) { 0 } }
            Karte {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, fontWeight = FontWeight.Bold, color = Farbe.Text, fontSize = 16.sp)
                        Klein(when {
                            name.startsWith("daily_") -> "📋 Daily · $zeilen " + tr("Schritte", "steps")
                            name == "polar_terror" -> "❄️ " + tr("eine Rally (für Polar/Dauer-Rally)", "one rally (for Polar/non-stop)")
                            name == "heilen" -> "🩹 " + tr("wird zwischen Rallys aufgerufen", "called between rallies")
                            else -> "$zeilen " + tr("Schritte", "steps")
                        })
                    }
                    TextButton(onClick = {
                        val f = Bot.starte(Auftrag.EinSkript(name))
                        if (f != null) Toast.makeText(ctx, f, Toast.LENGTH_LONG).show() else spielStarten(ctx)
                    }) { Text("▶", fontSize = 20.sp) }
                    if (!name.startsWith("daily_") && name !in setOf("polar_terror", "heilen", "zur_stadt", "zur_weltkarte", "sammeln", "abenteuer_kiste"))
                        TextButton(onClick = { alsDaily = name }) { Text("📋", fontSize = 18.sp) }
                    TextButton(onClick = { bearbeite = name }) { Text("✏️", fontSize = 18.sp) }
                    TextButton(onClick = { loeschen = name }) { Text("🗑", fontSize = 18.sp) }
                }
            }
        }
        item { Spacer(Modifier.size(24.dp)) }
    }

    if (neueAufnahme) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { neueAufnahme = false },
            title = { Text("⏺ " + tr("Neue Aufnahme", "New recording")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text(tr("Name (z. B. daily_8_truhe)", "Name (e.g. daily_8_chest)")) }, singleLine = true)
                    Klein(tr("Fängt der Name mit daily_ an, läuft er bei den Dailys mit. Nach dem Start öffnet sich das Spiel, nach 3 Sekunden geht die Aufnahme los.",
                        "If the name starts with daily_, it runs with the dailies. After starting, the game opens and recording begins after 3 seconds."))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val d = FarmService.instanz
                    if (d == null) Toast.makeText(ctx, tr("Erst die Bedienungshilfe einschalten (🤖 Bot)", "Turn on the accessibility service first (🤖 Bot)"), Toast.LENGTH_LONG).show()
                    else if (Bot.laeuft.value) Toast.makeText(ctx, tr("Erst den Bot stoppen.", "Stop the bot first."), Toast.LENGTH_LONG).show()
                    else { Aufnahme.starte(d, name.ifBlank { "aufnahme" }, 3000); spielStarten(ctx) }
                    neueAufnahme = false
                }) { Text(tr("Los", "Go")) }
            },
            dismissButton = { TextButton(onClick = { neueAufnahme = false }) { Text(tr("Abbrechen", "Cancel")) } }
        )
    }

    alsDaily?.let { alt ->
        var titel by remember(alt) { mutableStateOf(alt.removePrefix("aufnahme_")) }
        AlertDialog(
            onDismissRequest = { alsDaily = null },
            title = { Text("📋 " + tr("Als Daily übernehmen", "Use as daily")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(titel, { titel = it }, label = { Text(tr("Name (z. B. truhe)", "Name (e.g. chest)")) }, singleLine = true)
                    Klein(tr("Läuft danach bei „📋 Dailys“ und „▶ Alles“ mit – als letztes in der Reihe.",
                        "Then runs with '📋 Dailies' and '▶ Everything' – last in line."))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val nr = (Ablage.skriptNamen().mapNotNull { Regex("^daily_(\\d+)_").find(it)?.groupValues?.get(1)?.toIntOrNull() }.maxOrNull() ?: 0) + 1
                    val neuName = "daily_${nr}_" + Aufnahme.sauber(titel.ifBlank { alt })
                    if (Ablage.skriptDatei(alt).renameTo(Ablage.skriptDatei(neuName)))
                        Toast.makeText(ctx, "✅ $neuName", Toast.LENGTH_SHORT).show()
                    alsDaily = null; neu++
                }) { Text(tr("Übernehmen", "Apply")) }
            },
            dismissButton = { TextButton(onClick = { alsDaily = null }) { Text(tr("Abbrechen", "Cancel")) } }
        )
    }

    loeschen?.let { name ->
        AlertDialog(
            onDismissRequest = { loeschen = null },
            title = { Text("🗑 $name") },
            text = { Text(tr("Ablauf löschen? Bilder aus dieser Aufnahme (rec_$name…) werden mit gelöscht.", "Delete routine? Pictures from this recording (rec_$name…) are deleted too.")) },
            confirmButton = {
                TextButton(onClick = {
                    Ablage.skriptDatei(name).delete()
                    Ablage.bilder.listFiles { f -> f.name.startsWith("rec_${name}_") }?.forEach { it.delete() }
                    loeschen = null; neu++
                }) { Text(tr("Löschen", "Delete"), color = Farbe.Rot) }
            },
            dismissButton = { TextButton(onClick = { loeschen = null }) { Text(tr("Abbrechen", "Cancel")) } }
        )
    }
}

@Composable
private fun BefehlsHilfe() {
    Karte {
        val zeilen = listOf(
            "tippe bild" to tr("warten bis zu sehen, dann tippen (sonst Fehler)", "wait until visible, then tap (else error)"),
            "tippe? bild" to tr("nur tippen, wenn zu sehen", "tap only if visible"),
            "klick bild 50 60" to tr("Bild suchen, sonst bei 50 % / 60 % tippen", "find picture, else tap at 50% / 60%"),
            "erwarte bild" to tr("warten, ohne zu tippen", "wait without tapping"),
            "warte 2 · warte 1-3" to tr("Sekunden warten", "wait seconds"),
            "mitte · punkt 50 85" to tr("Mitte / Punkt in Prozent tippen", "tap middle / point in percent"),
            "wische 50 70 50 30" to tr("wischen (Prozent)", "swipe (percent)"),
            "zoom_raus · zurueck" to tr("rauszoomen / Zurück", "zoom out / back"),
            "wenn bild: abbrechen" to tr("ist es zu sehen: Versuch abbrechen", "if visible: cancel this try"),
            "wenn bild: pause 30" to tr("30 Minuten Pause", "30 minute break"),
            "wenn_nicht bild: …" to tr("wenn es NICHT zu sehen ist", "if it is NOT visible"),
            "wiederhole 3: …" to tr("Befehl wiederholen", "repeat a command"),
            "rufe sammeln holz" to tr("anderes Skript ausführen ($1 = holz)", "run another script ($1 = holz)"),
            "tippe_oft bild 25" to tr("25× schnell tippen", "tap 25× quickly"),
            "halte bild 10" to tr("10 s gedrückt halten", "hold for 10 s"),
            "tippe_knopf? bild blau unten 8" to tr("Bild, sonst breiter blauer Knopf", "picture, else wide blue button"),
            "fertig · stopp" to tr("Durchgang fertig / Bot stoppen", "run done / stop bot"),
        )
        zeilen.forEach { (befehl, text) ->
            Row {
                Text(befehl, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Farbe.Feuer, modifier = Modifier.width(170.dp))
                Text(text, fontSize = 12.sp, color = Farbe.Text)
            }
        }
    }
}

/** Schrittliste zum Bearbeiten: antippen = ändern, ↑↓ = verschieben. */
@Composable
private fun Editor(name: String, zurueck: () -> Unit) {
    val ctx = LocalContext.current
    val zeilen = remember(name) { mutableStateListOf<String>().apply { addAll(try { Ablage.skriptDatei(name).readLines() } catch (e: Exception) { emptyList() }) } }
    var textModus by remember { mutableStateOf(false) }
    var rohText by remember { mutableStateOf("") }
    var bearbeite by remember { mutableStateOf<Int?>(null) }   // -1 = neue Zeile

    fun speichern() {
        if (textModus) { zeilen.clear(); zeilen.addAll(rohText.lines()) }
        Ablage.skriptDatei(name).writeText(zeilen.joinToString("\n").trimEnd() + "\n")
        Toast.makeText(ctx, "💾 $name.txt", Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = zurueck) { Text("← " + tr("Zurück", "Back")) }
            Text(name, fontWeight = FontWeight.Bold, color = Farbe.EisHell, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            TextButton(onClick = {
                if (textModus) { zeilen.clear(); zeilen.addAll(rohText.lines()) } else rohText = zeilen.joinToString("\n")
                textModus = !textModus
            }) { Text(if (textModus) "📋" else "📝") }
            TextButton(onClick = { speichern() }) { Text("💾 " + tr("Speichern", "Save")) }
        }
        if (textModus) {
            OutlinedTextField(rohText, { rohText = it }, modifier = Modifier.fillMaxWidth().padding(12.dp).heightIn(min = 400.dp),
                textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = Farbe.Text))
            return@Column
        }
        LazyColumn(Modifier.fillMaxWidth()) {
            itemsIndexed(zeilen) { i, zeile ->
                val kommentar = zeile.trim().startsWith("#") || zeile.isBlank()
                val bildName = Skript.bilderInZeile(zeile.substringBefore("#").trim()).firstOrNull()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)
                        .background(if (kommentar) Farbe.Hintergrund else Farbe.Karte, RoundedCornerShape(10.dp))
                        .clickableOhneWelle { bearbeite = i }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${i + 1}", color = Farbe.Grau, fontSize = 11.sp, modifier = Modifier.width(26.dp))
                    Text(Skript.symbol(zeile), fontSize = 16.sp, modifier = Modifier.width(34.dp))
                    if (bildName != null) Vorschau(bildName)
                    Text(zeile.ifBlank { " " }, fontFamily = FontFamily.Monospace, fontSize = 12.sp,
                        color = if (kommentar) Farbe.Grau else Farbe.Text, modifier = Modifier.weight(1f).padding(start = 6.dp))
                    if (!kommentar) {
                        Text("↑", color = Farbe.Eis, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 6.dp).clickableOhneWelle {
                            if (i > 0) { val z = zeilen.removeAt(i); zeilen.add(i - 1, z) }
                        })
                        Text("↓", color = Farbe.Eis, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 6.dp).clickableOhneWelle {
                            if (i < zeilen.lastIndex) { val z = zeilen.removeAt(i); zeilen.add(i + 1, z) }
                        })
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlacherKnopf("➕ " + tr("Schritt", "Step"), Modifier.weight(1f)) { bearbeite = -1 }
                    FlacherKnopf("⏱ warte 2", Modifier.weight(1f)) { zeilen.add(maxOf(0, zeilen.indexOfLast { it.trim() == "fertig" }.takeIf { it >= 0 } ?: zeilen.size), "warte 2") }
                }
                Spacer(Modifier.size(40.dp))
            }
        }
    }

    bearbeite?.let { index ->
        var wert by remember(index) { mutableStateOf(if (index >= 0) zeilen.getOrElse(index) { "" } else "") }
        AlertDialog(
            onDismissRequest = { bearbeite = null },
            title = { Text(if (index >= 0) tr("Schritt ${index + 1} ändern", "Edit step ${index + 1}") else tr("Neuer Schritt", "New step")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(wert, { wert = it }, singleLine = true,
                        textStyle = androidx.compose.ui.text.TextStyle(fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = Farbe.Text))
                    Klein(tr("Tipp: aus „klick bild 50 60“ wird mit „punkt 50 60“ immer dieselbe Stelle, mit „tippe bild“ nur das Bild.",
                        "Tip: 'klick pic 50 60' → 'punkt 50 60' = always the same spot, 'tippe pic' = picture only."))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (index >= 0) zeilen[index] = wert
                    else { val ende = zeilen.indexOfLast { it.trim() == "fertig" }; if (ende >= 0) zeilen.add(ende, wert) else zeilen.add(wert) }
                    bearbeite = null
                }) { Text("OK") }
            },
            dismissButton = {
                Row {
                    if (index >= 0) TextButton(onClick = { zeilen.removeAt(index); bearbeite = null }) { Text(tr("Löschen", "Delete"), color = Farbe.Rot) }
                    TextButton(onClick = { bearbeite = null }) { Text(tr("Abbrechen", "Cancel")) }
                }
            }
        )
    }
}

@Composable
fun Vorschau(bildName: String, groesse: Int = 36) {
    val datei = Ablage.bildDatei(bildName)
    val bild = remember(bildName, datei.lastModified()) {
        if (datei.exists()) try { BitmapFactory.decodeFile(datei.absolutePath)?.asImageBitmap() } catch (e: Exception) { null } else null
    }
    if (bild != null) Image(bild, bildName, Modifier.size(groesse.dp).clip(RoundedCornerShape(6.dp)))
    else Text("❌", fontSize = 14.sp, modifier = Modifier.width(groesse.dp))
}
