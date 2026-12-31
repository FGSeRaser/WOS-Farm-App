package de.fgseraser.wosfarm.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.GespeicherterText
import de.fgseraser.wosfarm.Texte
import de.fgseraser.wosfarm.tr

@Composable
fun TexteSeite() {
    val ctx = LocalContext.current
    var bearbeite by remember { mutableStateOf<Int?>(null) }   // -1 = neu

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Karte(akzent = Farbe.Eis) {
                Titel(tr("Gespeicherte Texte", "Saved texts"), "💬")
                Klein(tr("Rekrutierung, Allianz-Nachrichten, Erinnerungen … Im Spiel: Blase ❄️ → 💬 → Text antippen = kopiert, dann im Chat lange drücken → Einfügen.",
                    "Recruiting, alliance messages, reminders … In the game: bubble ❄️ → 💬 → tap a text = copied, then long-press in the chat → Paste."))
                GrosserKnopf("➕ " + tr("Neuer Text", "New text"), Modifier.fillMaxWidth()) { bearbeite = -1 }
            }
        }
        itemsIndexed(Texte.liste) { i, t ->
            Karte {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.titel, fontWeight = FontWeight.Bold, color = Farbe.EisHell, fontSize = 16.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { Texte.kopiere(ctx, t); Toast.makeText(ctx, "📋 " + tr("Kopiert", "Copied"), Toast.LENGTH_SHORT).show() }) { Text("📋", fontSize = 18.sp) }
                    TextButton(onClick = { bearbeite = i }) { Text("✏️", fontSize = 18.sp) }
                    TextButton(onClick = { Texte.liste.removeAt(i); Texte.speichere(ctx) }) { Text("🗑", fontSize = 18.sp) }
                }
                Text(t.text, color = Farbe.Text, fontSize = 14.sp, lineHeight = 20.sp)
                Klein("${t.text.length} " + tr("Zeichen", "characters"))
            }
        }
        item { Spacer(Modifier.size(30.dp)) }
    }

    bearbeite?.let { index ->
        val alt = if (index >= 0) Texte.liste.getOrNull(index) else null
        var titel by remember(index) { mutableStateOf(alt?.titel ?: "") }
        var text by remember(index) { mutableStateOf(alt?.text ?: "") }
        AlertDialog(
            onDismissRequest = { bearbeite = null },
            title = { Text(if (alt == null) tr("Neuer Text", "New text") else tr("Text bearbeiten", "Edit text")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(titel, { titel = it }, label = { Text(tr("Titel", "Title")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(text, { text = it }, label = { Text(tr("Text", "Text")) }, modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp))
                    Klein("${text.length} " + tr("Zeichen · Emojis gehen auch ❄️⚔️🐻", "characters · emojis work too ❄️⚔️🐻"))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val neu = GespeicherterText(titel.ifBlank { tr("Text", "Text") }, text)
                    if (alt == null) Texte.liste.add(neu) else Texte.liste[index] = neu
                    Texte.speichere(ctx); bearbeite = null
                }) { Text(tr("Speichern", "Save")) }
            },
            dismissButton = { TextButton(onClick = { bearbeite = null }) { Text(tr("Abbrechen", "Cancel")) } }
        )
    }
}
