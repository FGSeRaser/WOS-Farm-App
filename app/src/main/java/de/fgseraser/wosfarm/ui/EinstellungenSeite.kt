package de.fgseraser.wosfarm.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.App
import de.fgseraser.wosfarm.BuildConfig
import de.fgseraser.wosfarm.Sprache
import de.fgseraser.wosfarm.UpdateDialog
import de.fgseraser.wosfarm.bot.Blase
import de.fgseraser.wosfarm.bot.FarmService
import de.fgseraser.wosfarm.bot.Konfig
import de.fgseraser.wosfarm.tr

private fun prefs(ctx: Context) = ctx.getSharedPreferences("einstellungen", Context.MODE_PRIVATE)

@Composable
private fun Schalter(text: String, wert: Boolean, setze: (Boolean) -> Unit) {
    var an by remember { mutableStateOf(wert) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = Farbe.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Switch(an, { an = it; setze(it) })
    }
}

/** Zahl aus config.json mit Schieberegler. */
@Composable
private fun Regler(text: String, schluessel: String, von: Float, bis: Float, schritte: Int, einheit: String = "", ganz: Boolean = false) {
    var wert by remember { mutableFloatStateOf(Konfig.zahl(schluessel).toFloat().coerceIn(von, bis)) }
    Column {
        Wert(text, (if (ganz) "${wert.toInt()}" else "%.2f".format(wert).trimEnd('0').trimEnd('.', ',')) + einheit)
        Slider(wert, { wert = it }, valueRange = von..bis, steps = schritte,
            onValueChangeFinished = { Konfig.setze(schluessel, if (ganz) wert.toInt() else (Math.round(wert * 100) / 100.0)) })
    }
}

@Composable
fun EinstellungenSeite() {
    val ctx = LocalContext.current
    var pruefen by remember { mutableIntStateOf(0) }

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Karte {
                Titel(tr("Sprache", "Language"), "🌍")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf("🇩🇪 Deutsch", Modifier.weight(1f), farbe = if (Sprache.deutsch) Farbe.Eis else Farbe.KarteHell) { Sprache.setze(ctx, true) }
                    GrosserKnopf("🇬🇧 English", Modifier.weight(1f), farbe = if (!Sprache.deutsch) Farbe.Eis else Farbe.KarteHell) { Sprache.setze(ctx, false) }
                }
            }
        }
        item {
            Karte {
                Titel(tr("Bot", "Bot"), "🤖")
                Schalter(tr("Blase ❄️ im Spiel zeigen", "Show ❄️ bubble in the game"), Blase.an(ctx)) {
                    prefs(ctx).edit().putBoolean("blase", it).apply()
                    FarmService.instanz?.let { d -> if (it) Blase.zeige(d) else Blase.weg() }
                }
                Schalter(tr("Blase nur im Spiel zeigen", "Show bubble only in the game"), Blase.nurImSpiel(ctx)) {
                    prefs(ctx).edit().putBoolean("blase_nur_spiel", it).apply()
                    FarmService.instanz?.let { d -> Blase.weg(); Blase.zeige(d) }
                }
                Regler(tr("Treffer-Schwelle (kleiner = großzügiger)", "Match threshold (lower = more lenient)"), "treffer_schwelle", 0.6f, 0.98f, 37)
                Regler(tr("Warten auf ein Bild", "Wait for a picture"), "warten_auf_bild", 2f, 20f, 17, " s", ganz = true)
                Regler(tr("Aufnahme-Schritte: warten aufs Bild", "Recorded steps: wait for picture"), "klick_warten", 1f, 15f, 13, " s", ganz = true)
                Regler(tr("Zufall beim Tippen", "Tap randomness"), "zufall_tippen_px", 0f, 20f, 19, " px", ganz = true)
            }
        }
        item {
            Karte {
                Titel("Polar Terror", "❄️")
                Regler(tr("Rallys pro Runde", "Rallies per round"), "polar_pro_runde", 1f, 20f, 18, ganz = true)
                Regler(tr("Pause zwischen Runden – ab", "Break between rounds – from"), "polar_pause_min", 0f, 30f, 29, " Min.", ganz = true)
                Regler(tr("Pause zwischen Runden – bis", "Break between rounds – to"), "polar_pause_max", 0f, 60f, 59, " Min.", ganz = true)
                Regler(tr("Ausdauer leer: Pause", "Out of stamina: break"), "ausdauer_pause_min", 5f, 120f, 22, " Min.", ganz = true)
                Regler(tr("„Alles“: Rallys vor den Dailys", "'Everything': rallies before dailies"), "alles_polar_anzahl", 0f, 20f, 19, ganz = true)
                Regler(tr("„Alles“: Pause vor den Dailys", "'Everything': break before dailies"), "pause_nach_polar", 0f, 30f, 29, " Min.", ganz = true)
            }
        }
        item {
            Karte(akzent = Farbe.Feuer) {
                Titel(tr("Dauer-Rally (SvS)", "Non-stop rally (SvS)"), "⚔️")
                Regler(tr("Alle Märsche unterwegs: warten", "All marches out: wait"), "dauer_marsch_warten", 0.5f, 10f, 18, " Min.")
                Schalter(tr("Bei leerer Ausdauer stoppen (statt warten)", "Stop when out of stamina (instead of waiting)"), Konfig.schalter("dauer_ausdauer_stopp")) { Konfig.setze("dauer_ausdauer_stopp", it) }
                Schalter("🩹 " + tr("Automatisch heilen (Heilen-Zeichen auf der Karte)", "Auto heal (heal sign on the map)"), Konfig.schalter("heilen_an")) { Konfig.setze("heilen_an", it) }
                Regler(tr("Nach dem Heilen-Zeichen schauen alle", "Look for the heal sign every"), "heilen_alle_min", 1f, 30f, 28, " Min.", ganz = true)
            }
        }
        item {
            Karte(akzent = Farbe.Eis) {
                Titel("Updates", "⬆️")
                Wert(tr("Installiert", "Installed"), "v${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE}")
                Schalter(tr("Beim Start automatisch nach Updates schauen", "Check for updates automatically on start"), prefs(ctx).getBoolean("auto_update", true)) {
                    prefs(ctx).edit().putBoolean("auto_update", it).apply()
                }
                GrosserKnopf("🔄 " + tr("Jetzt nach Update suchen", "Check for update now"), Modifier.fillMaxWidth()) { pruefen++ }
            }
        }
        item {
            Karte {
                Titel(tr("Über die App", "About"), "❄️")
                Klein(tr("WOS Farm – Bot und Begleiter für Whiteout Survival. Gemacht von FGSeRaser.", "WOS Farm – bot and companion for Whiteout Survival. Made by FGSeRaser."), Farbe.Text)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlacherKnopf("👤 github.com/FGSeRaser", Modifier.weight(1f)) {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(App.GITHUB)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                FlacherKnopf("📦 " + tr("Projekt auf GitHub", "Project on GitHub"), Modifier.fillMaxWidth()) {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${App.REPO}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
                Klein("⚠️ " + tr("Inoffiziell, nicht verbunden mit Century Games. Automatisierung ist laut den Spielregeln verboten und kann zur Sperre führen – nur auf eigenes Risiko, am besten nur mit einem Farm-Account.",
                    "Unofficial, not affiliated with Century Games. Automation is against the game rules and can get you banned – at your own risk, ideally only with a farm account."))
            }
            Spacer(Modifier.size(30.dp))
        }
    }
    UpdateDialog(automatisch = false, manuell = pruefen) { text -> if (text.isNotEmpty()) Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show() }
}
