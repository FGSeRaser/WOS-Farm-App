package de.fgseraser.wosfarm.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.App
import de.fgseraser.wosfarm.bot.Ablage
import de.fgseraser.wosfarm.bot.Auftrag
import de.fgseraser.wosfarm.bot.Blase
import de.fgseraser.wosfarm.bot.Bot
import de.fgseraser.wosfarm.bot.FarmService
import de.fgseraser.wosfarm.tr

fun spielStarten(ctx: Context) {
    val i = ctx.packageManager.getLaunchIntentForPackage(App.SPIEL_PAKET)
    if (i != null) ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    else Toast.makeText(ctx, tr("Whiteout Survival ist nicht installiert", "Whiteout Survival is not installed"), Toast.LENGTH_SHORT).show()
}

@Composable
fun BotSeite() {
    val ctx = LocalContext.current
    val aktiv by FarmService.aktiv.collectAsState()
    val laeuft by Bot.laeuft.collectAsState()
    val status by Bot.status.collectAsState()
    val log by Bot.log.collectAsState()
    val zaehler by Bot.zaehler.collectAsState()
    val fehlend = remember(laeuft) { Ablage.fehlendeBilder() }
    val vorne by FarmService.vordergrund.collectAsState()
    val strom = remember { ctx.getSystemService(PowerManager::class.java) }
    var akkuFrei by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { while (true) { akkuFrei = strom?.isIgnoringBatteryOptimizations(ctx.packageName) ?: true; delay(2000) } }

    fun start(a: Auftrag) {
        val fehler = Bot.starte(a)
        if (fehler != null) Toast.makeText(ctx, fehler, Toast.LENGTH_LONG).show() else spielStarten(ctx)
    }

    LazyColumn(Modifier.fillMaxWidth()) {
        if (!aktiv) item {
            Karte(akzent = Farbe.Feuer) {
                Titel(tr("Bedienungshilfe einschalten", "Turn on the accessibility service"), "⚠️")
                Klein(tr("Damit WOS Farm im Spiel tippen und den Bildschirm lesen kann, muss die Bedienungshilfe „WOS Farm Bot“ an sein.",
                    "So WOS Farm can tap in the game and read the screen, the accessibility service 'WOS Farm Bot' must be on."))
                Klein(tr("Ausgegraut? Android sperrt das bei Apps außerhalb vom Play Store: App-Info → ⋮ oben rechts → „Eingeschränkte Einstellungen zulassen“, dann nochmal.",
                    "Greyed out? Android blocks this for apps outside the Play Store: App info → ⋮ top right → 'Allow restricted settings', then try again."), Farbe.EisHell)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf(tr("Einschalten", "Turn on"), Modifier.weight(1f)) {
                        ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                    FlacherKnopf(tr("App-Info", "App info"), Modifier.weight(1f)) {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }

        if (aktiv && !akkuFrei) item {
            Karte(akzent = Farbe.Feuer) {
                Titel(tr("Akku-Optimierung ausschalten", "Turn off battery optimization"), "🔋")
                Klein(tr("Sonst beendet Android die Bedienungshilfe nach einer Weile – dann ist die Blase weg und der Bot hört mitten in den Dailys auf.",
                    "Otherwise Android kills the accessibility service after a while – the bubble disappears and the bot stops in the middle of the dailies."))
                GrosserKnopf("🔋 " + tr("Erlauben", "Allow"), Modifier.fillMaxWidth()) {
                    try {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (_: Exception) {
                        ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            }
        }

        if (aktiv) item {
            Karte {
                Titel(tr("Blase & Spiel", "Bubble & game"), "🫧")
                Klein("👁 " + when {
                    vorne.isEmpty() -> tr("Noch unbekannt, welche App vorne ist …", "Not known yet which app is in front …")
                    FarmService.istSpiel(vorne) -> tr("Whiteout Survival ist vorne ✓", "Whiteout Survival is in front ✓")
                    else -> tr("Vorne ist gerade: $vorne", "In front right now: $vorne")
                }, Farbe.Text)
                Klein(tr("Die Blase erscheint nur, wenn das Spiel vorne ist. Der Bot tippt auch nur dann – sonst wartet er.",
                    "The bubble only shows while the game is in front. The bot only taps then – otherwise it waits."))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlacherKnopf("🫧 " + tr("Blase zurückholen", "Bring bubble back"), Modifier.weight(1f)) { Blase.zurueckholen(); spielStarten(ctx) }
                    FlacherKnopf(tr("Bedienungshilfe", "Accessibility"), Modifier.weight(1f)) {
                        ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                Klein(tr("Immer noch keine Blase? Bedienungshilfe „WOS Farm Bot“ einmal aus- und wieder einschalten (nach Updates manchmal nötig).",
                    "Still no bubble? Turn the 'WOS Farm Bot' accessibility service off and on once (sometimes needed after updates)."))
            }
        }

        item {
            Karte(akzent = if (laeuft) Farbe.Gruen else null) {
                Titel(if (laeuft) tr("Läuft", "Running") else tr("Bereit", "Ready"), if (laeuft) "⚔️" else "❄️")
                Klein(status.ifEmpty { tr("Spiel öffnen (Weltkarte) und einen Ablauf starten. Die Blase ❄️ im Spiel kann auch starten und stoppen.",
                    "Open the game (world map) and start a routine. The ❄️ bubble in the game can start and stop too.") })
                if (zaehler > 0) Wert(tr("Rallys gestartet", "Rallies started"), "$zaehler", Farbe.Feuer)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf("▶ " + tr("Alles", "Everything"), Modifier.weight(1f), aktiv = !laeuft) { start(Auftrag.Alles) }
                    GrosserKnopf("❄️ Polar Terror", Modifier.weight(1f), aktiv = !laeuft) { start(Auftrag.Polar) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf("⚔️ " + tr("Dauer-Rally SvS", "Non-stop SvS"), Modifier.weight(1f), farbe = Farbe.Feuer, aktiv = !laeuft) { start(Auftrag.Dauer) }
                    GrosserKnopf("📋 Dailys", Modifier.weight(1f), aktiv = !laeuft) { start(Auftrag.Dailys) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf("⏹ Stopp", Modifier.weight(1f), farbe = Farbe.Rot, aktiv = laeuft) { Bot.stoppe() }
                    FlacherKnopf("🎮 " + tr("Spiel öffnen", "Open game"), Modifier.weight(1f)) { spielStarten(ctx) }
                }
                Klein(tr("▶ Alles = Polar Terror, kurze Pause, dann alle Dailys · ❄️ = Runden mit Pausen · ⚔️ = ohne Pause immer neue Rally, belegte werden übersprungen, Verletzte werden geheilt",
                    "▶ Everything = Polar Terror, short break, then all dailies · ❄️ = rounds with breaks · ⚔️ = new rally non-stop, occupied ones are skipped, wounded get healed"))
            }
        }

        if (fehlend.isNotEmpty()) item {
            Karte(akzent = Farbe.Feuer) {
                Titel(tr("${fehlend.size} Bilder fehlen noch", "${fehlend.size} pictures still missing"), "🖼")
                Klein(fehlend.take(12).joinToString(" · ") + if (fehlend.size > 12) " …" else "")
                Klein(tr("Unter 🖼 Bilder: im Spiel mit der Blase 📸 einen Screenshot machen und ausschneiden – oder den Ordner vom PC-Bot als ZIP importieren.",
                    "Under 🖼 Pictures: take a screenshot with the 📸 bubble in the game and crop – or import the PC bot folder as a ZIP."))
            }
        }

        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp)) {
                Text("📝 Log", fontWeight = FontWeight.Bold, color = Farbe.EisHell, modifier = Modifier.weight(1f))
                Text(tr("leeren", "clear"), color = Farbe.Eis, modifier = Modifier.padding(start = 8.dp).let { m ->
                    m.then(Modifier.background(Farbe.Karte, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 2.dp))
                }.clickableOhneWelle { Bot.log.value = emptyList() })
            }
        }
        items(log.reversed().take(200)) { zeile ->
            Text(zeile, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = Farbe.Text,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp))
        }
    }
}
