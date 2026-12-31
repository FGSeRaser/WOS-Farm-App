@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package de.fgseraser.wosfarm.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.bot.Ablage
import de.fgseraser.wosfarm.bot.BilderListe
import de.fgseraser.wosfarm.bot.Bildschirm
import de.fgseraser.wosfarm.bot.Treffer
import de.fgseraser.wosfarm.bot.Vision
import de.fgseraser.wosfarm.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BilderSeite() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var neu by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var start by remember { mutableStateOf<Offset?>(null) }
    var ende by remember { mutableStateOf<Offset?>(null) }
    var groesse by remember { mutableStateOf(IntSize.Zero) }
    var test by remember { mutableStateOf<List<Pair<String, Treffer>>>(emptyList()) }
    var testet by remember { mutableStateOf(false) }

    val screenshot: Bitmap? = remember(neu) {
        val f = Ablage.letzterScreenshot
        if (f.exists()) try { BitmapFactory.decodeFile(f.absolutePath) } catch (e: Exception) { null } else null
    }
    val bilder = remember(neu) { Ablage.bildNamen() }
    val fehlend = remember(neu) { Ablage.fehlendeBilder() }

    val importieren = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val (b, s, c) = withContext(Dispatchers.IO) { try { Ablage.importiereZip(ctx, uri) } catch (e: Exception) { Triple(-1, 0, false) } }
            Toast.makeText(ctx, if (b < 0) tr("ZIP ließ sich nicht lesen", "Could not read the ZIP")
            else tr("Importiert: $b Bilder, $s Skripte", "Imported: $b pictures, $s scripts") + if (c) " + config.json" else "", Toast.LENGTH_LONG).show()
            neu++
        }
    }
    val exportieren = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch {
            withContext(Dispatchers.IO) { try { Ablage.exportiereZip(ctx, uri) } catch (_: Exception) {} }
            Toast.makeText(ctx, tr("Exportiert ✅", "Exported ✅"), Toast.LENGTH_SHORT).show()
        }
    }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Karte {
                Titel(tr("Vom PC-Bot übernehmen", "Take over from the PC bot"), "💻")
                Klein(tr("Den Ordner WOS-Farm-Bot (oder bilder + skripte + config.json) als ZIP aufs Handy legen und hier importieren. Deine Bilder und Skripte laufen dann direkt in der App.",
                    "Put the WOS-Farm-Bot folder (or bilder + skripte + config.json) as a ZIP on the phone and import it here. Your pictures and scripts then run right in the app."))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf("📥 " + tr("ZIP importieren", "Import ZIP"), Modifier.weight(1f)) { importieren.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }
                    FlacherKnopf("📤 " + tr("Sichern", "Back up"), Modifier.weight(1f)) { exportieren.launch("wos-farm-backup.zip") }
                }
            }
        }

        item {
            Karte(akzent = Farbe.Eis) {
                Titel(tr("Bild ausschneiden", "Crop a picture"), "✂️")
                if (screenshot == null) {
                    Klein(tr("Im Spiel die Blase ❄️ antippen → 📸. Dann hier einen Rahmen um ein kleines, eindeutiges Stück ziehen (Symbol oder Schrift).",
                        "In the game tap the ❄️ bubble → 📸. Then drag a frame here around a small, unique piece (icon or text)."))
                    FlacherKnopf("🔄 " + tr("Neu laden", "Reload"), Modifier.fillMaxWidth()) { neu++ }
                } else {
                    Klein(tr("Mit dem Finger einen Rahmen ziehen, Namen wählen, speichern.", "Drag a frame with your finger, pick a name, save."))
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(screenshot.width.toFloat() / screenshot.height)
                            .onSizeChanged { groesse = it }
                            .pointerInput(screenshot) {
                                detectDragGestures(
                                    onDragStart = { start = it; ende = it },
                                    onDrag = { change, _ -> ende = change.position }
                                )
                            }
                    ) {
                        Image(screenshot.asImageBitmap(), null, Modifier.fillMaxSize())
                        Canvas(Modifier.fillMaxSize()) {
                            val skala = if (groesse.width > 0) groesse.width.toFloat() / screenshot.width else 1f
                            for ((n, t) in test) {
                                val ok = t.score >= Vision.grenze(n)
                                drawRect(if (ok) Color(0xFF4CD38A) else Color(0x88FF6B6B),
                                    Offset((t.x - t.breite / 2) * skala, (t.y - t.hoehe / 2) * skala),
                                    Size(t.breite * skala, t.hoehe * skala), style = Stroke(3f))
                            }
                            val a = start; val b = ende
                            if (a != null && b != null) {
                                drawRect(Color(0xFFFF8A3D), Offset(minOf(a.x, b.x), minOf(a.y, b.y)),
                                    Size(kotlin.math.abs(b.x - a.x), kotlin.math.abs(b.y - a.y)), style = Stroke(4f))
                            }
                        }
                    }
                    OutlinedTextField(name, { name = it.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_") },
                        label = { Text(tr("Name des Bildes", "Picture name")) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    if (name.isNotEmpty()) Klein("ℹ️ " + BilderListe.beschreibung(name), Farbe.EisHell)
                    val vorschlaege = (fehlend + BilderListe.namen()).distinct().filter { name.isEmpty() || it.contains(name) }.take(20)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(vorschlaege) { v ->
                            AssistChip(onClick = { name = v }, label = { Text((if (v in fehlend) "❌ " else "") + v, fontSize = 12.sp) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GrosserKnopf("💾 " + tr("Speichern", "Save"), Modifier.weight(1f), aktiv = name.isNotEmpty() && start != null) {
                            val a = start!!; val b = ende!!
                            val skala = screenshot.width.toFloat() / groesse.width
                            val r = Rect((minOf(a.x, b.x) * skala).toInt(), (minOf(a.y, b.y) * skala).toInt(), (maxOf(a.x, b.x) * skala).toInt(), (maxOf(a.y, b.y) * skala).toInt())
                            if (r.width() < 8 || r.height() < 8) Toast.makeText(ctx, tr("Rahmen ist zu klein", "Frame is too small"), Toast.LENGTH_SHORT).show()
                            else {
                                Vision.speichere(screenshot, name, r)
                                Toast.makeText(ctx, "✅ $name (${r.width()}×${r.height()})", Toast.LENGTH_SHORT).show()
                                start = null; ende = null; name = ""; neu++
                            }
                        }
                        FlacherKnopf(if (testet) "⏳" else "🔍 " + tr("Alle testen", "Test all"), Modifier.weight(1f)) {
                            if (!testet) { testet = true
                                scope.launch {
                                    test = withContext(Dispatchers.Default) {
                                        val s = Bildschirm(screenshot)
                                        val r = Ablage.bildNamen().mapNotNull { n -> Vision.bester(s, n)?.let { n to it } }
                                        s.freigeben(); r
                                    }
                                    testet = false
                                    val gut = test.filter { (n, t) -> t.score >= Vision.grenze(n) }
                                    Toast.makeText(ctx, tr("Erkannt", "Found") + ": " + (gut.joinToString { it.first }.ifEmpty { tr("nichts", "nothing") }), Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text("🖼 " + tr("Deine Bilder", "Your pictures") + " (${bilder.size})" + if (fehlend.isNotEmpty()) " · ❌ ${fehlend.size} " + tr("fehlen", "missing") else "",
                fontWeight = FontWeight.Bold, color = Farbe.EisHell, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
        }
        if (fehlend.isNotEmpty()) item {
            Karte(akzent = Farbe.Feuer) {
                fehlend.forEach { n ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("❌ $n", color = Farbe.Feuer, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        TextButton(onClick = { name = n }) { Text(tr("wählen", "pick")) }
                    }
                    Klein(BilderListe.beschreibung(n))
                }
            }
        }
        items(bilder) { n ->
            val treffer = test.firstOrNull { it.first == n }?.second
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Vorschau(n, 48)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(n, color = Farbe.Text, fontSize = 14.sp)
                    Klein(BilderListe.beschreibung(n) + (treffer?.let { " · ${"%.2f".format(it.score)}/${"%.2f".format(Vision.grenze(n))}" } ?: ""))
                }
                TextButton(onClick = { Ablage.bildDatei(n).delete(); Vision.leereCache(); neu++ }) { Text("🗑") }
            }
        }
        item { Spacer(Modifier.size(30.dp)) }
    }
}
