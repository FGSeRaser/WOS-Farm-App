@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package de.fgseraser.wosfarm.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.game.FcKosten
import de.fgseraser.wosfarm.game.Staat
import de.fgseraser.wosfarm.game.Zeitplan
import de.fgseraser.wosfarm.tr

@Composable
fun RechnerSeite() {
    var gebaeude by remember { mutableStateOf(FcKosten.ofen.id) }
    var ganzeStufe by remember { mutableStateOf(false) }
    var von by remember { mutableFloatStateOf(0f) }
    var bis by remember { mutableFloatStateOf(5f) }
    var habeFc by remember { mutableStateOf("") }
    var habeRfc by remember { mutableStateOf("") }
    val alter = Staat.alter()

    val g = FcKosten.alle.first { it.id == gebaeude }
    val a = von.toInt(); val b = maxOf(bis.toInt(), a + 1).coerceAtMost(10)
    val liste = if (ganzeStufe) FcKosten.alle else listOf(g)
    var fc = 0; var rfc = 0
    for (x in liste) { val (f, r) = FcKosten.summe(x, a, b); fc += f; rfc += r }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Karte(akzent = Farbe.Feuer) {
                Titel(tr("Was brauche ich?", "What do I need?"), "🔥")
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Ganze Stufe (Ofen + Botschaft + 3 Lager + Akademie)", "Full stage (furnace + embassy + 3 camps + academy)"), color = Farbe.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Switch(ganzeStufe, { ganzeStufe = it })
                }
                if (!ganzeStufe) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FcKosten.alle) { x ->
                        FilterChip(selected = x.id == gebaeude, onClick = { gebaeude = x.id }, label = { Text(x.name(), fontSize = 13.sp) })
                    }
                }
                Wert(tr("Von", "From"), FcKosten.stufenName(a))
                Slider(von, { von = it; if (bis <= it) bis = minOf(10f, it + 1) }, valueRange = 0f..9f, steps = 8)
                Wert(tr("Bis", "To"), FcKosten.stufenName(b), Farbe.Feuer)
                Slider(bis, { bis = maxOf(it, von + 1) }, valueRange = 1f..10f, steps = 8)
            }
        }
        item {
            Karte(akzent = Farbe.Eis) {
                Titel("${FcKosten.stufenName(a)} → ${FcKosten.stufenName(b)}", "📦")
                Wert("🔥 " + tr("Feuerkristalle", "Fire Crystals"), fc.punkte(), Farbe.Feuer)
                Wert("💎 " + tr("Veredelte Feuerkristalle", "Refined Fire Crystals"), rfc.punkte(), Farbe.Eis)
                if (!ganzeStufe) g.hinweis?.let { Klein("ℹ️ " + it()) }
                if (g.id == "akademie" && a == 0 && !ganzeStufe) Klein(tr("Für den Schritt zu FC1 gibt es keine Kosten-Angabe.", "There is no cost listed for the step to FC1."))
                // Reicht das?
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(habeFc, { habeFc = it.filter { c -> c.isDigit() }.take(7) }, label = { Text(tr("Ich habe 🔥", "I have 🔥")) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(habeRfc, { habeRfc = it.filter { c -> c.isDigit() }.take(6) }, label = { Text(tr("Ich habe 💎", "I have 💎")) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                val h = habeFc.toIntOrNull(); val hr = habeRfc.toIntOrNull() ?: 0
                if (h != null) {
                    val fehltF = fc - h; val fehltR = rfc - hr
                    if (fehltF <= 0 && fehltR <= 0) Text("✅ " + tr("Reicht! Es bleiben ${(-fehltF).punkte()} 🔥 übrig.", "Enough! ${(-fehltF).punkte()} 🔥 left over."), color = Farbe.Gruen, fontWeight = FontWeight.Bold)
                    else Text("❌ " + tr("Es fehlen", "Missing") + ": " + listOfNotNull(
                        if (fehltF > 0) "${fehltF.punkte()} 🔥" else null, if (fehltR > 0) "${fehltR.punkte()} 💎" else null).joinToString(" + "),
                        color = Farbe.Rot, fontWeight = FontWeight.Bold)
                    // Wie weit kommt man damit? (Ofen-Weg Stufe für Stufe)
                    var rest = h; var restR = hr; var stufe = a
                    for (i in a until 10) {
                        var kf = 0; var kr = 0
                        for (x in liste) { kf += x.fc[i]; kr += x.rfc[i] }
                        if (kf > rest || kr > restR) break
                        rest -= kf; restR -= kr; stufe = i + 1
                    }
                    if (stufe > a) Klein(tr("Damit kommst du bis", "That gets you to") + " ${FcKosten.stufenName(stufe)} (${liste.joinToString { it.name() }})", Farbe.EisHell)
                }
            }
        }
        item {
            Karte {
                Titel(tr("Stufe für Stufe", "Level by level"), "📊")
                for (i in a until b) {
                    var f = 0; var r = 0
                    for (x in liste) { f += x.fc[i]; r += x.rfc[i] }
                    val ab = Zeitplan.fcAbTag(i + 1)
                    val frei = alter == null || alter >= ab
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("FC${i + 1}", color = Farbe.EisHell, fontWeight = FontWeight.Bold, modifier = Modifier.width(52.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${f.punkte()} 🔥" + if (r > 0) "  ·  ${r.punkte()} 💎" else "", color = Farbe.Text, fontSize = 14.sp)
                            if (g.id == "ofen" || ganzeStufe) Klein(tr("Braucht", "Needs") + ": " + FcKosten.voraussetzung(i + 1))
                        }
                        Text(if (frei) "✅" else "🔒 ${tr("Tag", "Day")} $ab", fontSize = 12.sp, color = if (frei) Farbe.Gruen else Farbe.Grau)
                    }
                }
                if (alter != null) Klein(tr("🔒 = in deinem Staat (Tag $alter) noch nicht freigeschaltet", "🔒 = not unlocked yet in your state (day $alter)"))
            }
        }
        item {
            Klein("  " + tr("Werte aus Community-Tabellen (Stand Dez. 2026), Grundkosten ohne Rabatte.", "Values from community tables (Dec 2026), base costs without discounts."))
            Spacer(Modifier.size(30.dp))
        }
    }
}
