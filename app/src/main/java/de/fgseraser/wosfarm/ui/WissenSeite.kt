package de.fgseraser.wosfarm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.Sprache
import de.fgseraser.wosfarm.game.Block
import de.fgseraser.wosfarm.game.Kapitel
import de.fgseraser.wosfarm.game.Wissen
import de.fgseraser.wosfarm.tr

@Composable
fun WissenSeite() {
    var suche by remember { mutableStateOf("") }
    var offen by remember { mutableStateOf(setOf<String>()) }
    val kapitel = remember(Sprache.deutsch) { Wissen.kapitel }
    val treffer = if (suche.isBlank()) kapitel else kapitel.filter { it.volltext().contains(suche.trim().lowercase()) }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            OutlinedTextField(suche, { suche = it }, singleLine = true, label = { Text("🔎 " + tr("Suchen (z. B. Siegel, SvS, Mia)", "Search (e.g. sigils, SvS, Mia)")) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp))
        }
        items(treffer, key = { it.de }) { k ->
            val auf = suche.isNotBlank() || k.de in offen
            Karte(akzent = if (auf) Farbe.Eis else null) {
                Row(Modifier.fillMaxWidth().clickableOhneWelle { offen = if (k.de in offen) offen - k.de else offen + k.de },
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(k.symbol, fontSize = 22.sp, modifier = Modifier.width(38.dp))
                    Text(k.titel, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Farbe.EisHell, modifier = Modifier.weight(1f))
                    Text(if (auf) "▲" else "▼", color = Farbe.Grau)
                }
                if (auf) KapitelInhalt(k)
            }
        }
        item {
            Klein("  " + tr("Zusammengetragen aus Community-Guides (Stand Dez. 2026) – Zahlen können sich mit Updates ändern.",
                "Collected from community guides (Dec 2026) – numbers may change with updates."))
            Spacer(Modifier.size(30.dp))
        }
    }
}

@Composable
private fun KapitelInhalt(k: Kapitel) {
    for (b in k.bloecke) when (b) {
        is Block.Text -> Text(tr(b.de, b.en), color = Farbe.Text, fontSize = 14.sp, lineHeight = 20.sp)
        is Block.Zwischen -> Text(tr(b.de, b.en), color = Farbe.Feuer, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
        is Block.Punkte -> Column {
            b.liste.forEach { (de, en) ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•", color = Farbe.Eis, modifier = Modifier.width(16.dp))
                    Text(tr(de, en), color = Farbe.Text, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
        }
        is Block.Tabelle -> Column(Modifier.horizontalScroll(rememberScrollState())) {
            val breiten = b.kopf.indices.map { i -> (listOf(b.kopf[i]) + b.zeilen.map { it.getOrElse(i) { "" } }).maxOf { it.length }.coerceIn(3, 34) * 8 + 16 }
            Row(Modifier.background(Farbe.Eis.copy(alpha = 0.18f))) {
                b.kopf.forEachIndexed { i, t -> Text(t, color = Farbe.EisHell, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(breiten[i].dp).padding(6.dp)) }
            }
            b.zeilen.forEachIndexed { z, zeile ->
                Row(Modifier.background(if (z % 2 == 0) Farbe.Karte else Farbe.KarteHell)) {
                    zeile.forEachIndexed { i, t -> Text(t, color = Farbe.Text, fontSize = 12.sp, modifier = Modifier.width(breiten.getOrElse(i) { 80 }.dp).padding(6.dp)) }
                }
            }
        }
    }
}
