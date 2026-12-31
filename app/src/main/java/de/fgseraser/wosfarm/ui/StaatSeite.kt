package de.fgseraser.wosfarm.ui

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.game.Art
import de.fgseraser.wosfarm.game.Events
import de.fgseraser.wosfarm.game.Staat
import de.fgseraser.wosfarm.game.Zeitplan
import de.fgseraser.wosfarm.tr
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val KURZ = DateTimeFormatter.ofPattern("dd.MM.")

private fun datumWaehlen(ctx: Context, vorgabe: LocalDate?, fertig: (LocalDate) -> Unit) {
    val d = vorgabe ?: LocalDate.now()
    DatePickerDialog(ctx, { _, y, m, t -> fertig(LocalDate.of(y, m + 1, t)) }, d.year, d.monthValue - 1, d.dayOfMonth).show()
}

private fun wochentag(d: LocalDate) = when (d.dayOfWeek.value) {
    1 -> tr("Mo", "Mon"); 2 -> tr("Di", "Tue"); 3 -> tr("Mi", "Wed"); 4 -> tr("Do", "Thu"); 5 -> tr("Fr", "Fri"); 6 -> tr("Sa", "Sat"); else -> tr("So", "Sun")
}

@Composable
fun StaatSeite() {
    val ctx = LocalContext.current
    var hilfe by remember { mutableStateOf(false) }
    var alleZeigen by remember { mutableStateOf(false) }
    var tageText by remember { mutableStateOf("") }
    val heute = LocalDate.now()
    val alter = Staat.alter(heute)

    LazyColumn(Modifier.fillMaxWidth()) {
        item {
            Karte(akzent = Farbe.Eis) {
                Titel(tr("Dein Staat", "Your state"), "🏰")
                OutlinedTextField(Staat.nummer, { Staat.setzeNummer(ctx, it) }, label = { Text(tr("Staatsnummer", "State number")) },
                    singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GrosserKnopf("📅 " + (Staat.start?.let { tr("Start", "Start") + " " + it.format(DATUM) } ?: tr("Start-Datum wählen", "Pick start date")), Modifier.weight(1f)) {
                        datumWaehlen(ctx, Staat.start) { Staat.setzeStart(ctx, it) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(tageText, { tageText = it.filter { c -> c.isDigit() }.take(4) }, label = { Text(tr("oder Alter in Tagen", "or age in days")) },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    FlacherKnopf("✓") { tageText.toIntOrNull()?.let { Staat.setzeStart(ctx, heute.minusDays(it.toLong())); tageText = "" } }
                }
                TextButton(onClick = { hilfe = !hilfe }) { Text("❓ " + tr("Wie finde ich das Alter heraus?", "How do I find the age?")) }
                if (hilfe) {
                    Klein(tr("1) VIP-Fenster: „Login-Tage“ = Alter in Tagen (nur wenn du seit Tag 1 jeden Tag drin warst).",
                        "1) VIP window: 'login days' = age in days (only if you logged in every day since day 1)."))
                    Klein(tr("2) Denkmal → Erfolge → „Kindling Embers“: Datum wählen, die App zieht 3 Tage ab.",
                        "2) Monument → achievements → 'Kindling Embers': pick that date, the app subtracts 3 days."))
                    FlacherKnopf("📅 Kindling Embers", Modifier.fillMaxWidth()) { datumWaehlen(ctx, null) { Staat.setzeStart(ctx, it.minusDays(3)) } }
                    Klein(tr("3) Sonnenfeuer-Burg → Ruhmeshalle: Datum des ersten Präsidenten wählen, die App zieht 55 Tage ab.",
                        "3) Sunfire Castle → Hall of Fame: pick the first president's date, the app subtracts 55 days."))
                    FlacherKnopf("📅 " + tr("Erster Präsident", "First president"), Modifier.fillMaxWidth()) { datumWaehlen(ctx, null) { Staat.setzeStart(ctx, it.minusDays(55)) } }
                }
            }
        }

        if (alter == null) {
            item {
                Karte { Klein(tr("Trag das Start-Datum oder das Alter ein – dann zeigt die App, welche Helden, FC-Stufen und Events in deinem Staat dran sind.",
                    "Enter the start date or the age – then the app shows which heroes, FC levels and events are up in your state.")) }
            }
        } else {
            val naechste = Zeitplan.liste.filter { it.tag > alter }
            val erreicht = Zeitplan.liste.filter { it.tag <= alter }
            val gen = Zeitplan.heldenGeneration(alter)
            val genNamen = Zeitplan.liste.filter { it.art == Art.HELDEN && it.tag <= alter }.lastOrNull()?.details ?: ""

            item {
                Karte(akzent = Farbe.Feuer) {
                    Titel((if (Staat.nummer.isNotEmpty()) tr("Staat", "State") + " #${Staat.nummer} · " else "") + tr("Tag", "Day") + " $alter", "📍")
                    Wert(tr("Helden-Generation", "Hero generation"), "Gen $gen", Farbe.Feuer)
                    if (genNamen.isNotEmpty()) Klein(genNamen)
                    Wert(tr("Feuerkristall", "Fire Crystal"), Zeitplan.fcFrei(alter).let { if (it == 0) tr("noch nicht", "not yet") else tr("bis", "up to") + " FC$it" })
                    naechste.firstOrNull()?.let { m ->
                        Wert(tr("Als Nächstes", "Next up"), "${m.art.symbol} ${tr("in", "in")} ${m.tag - alter} ${tr("Tagen", "days")}", Farbe.Eis)
                        Klein(m.titel() + if (m.details.isNotEmpty()) " – ${m.details}" else "")
                    }
                }
            }

            item {
                Karte {
                    Titel(tr("Kommt bald", "Coming soon"), "⏳")
                    naechste.take(7).forEach { m ->
                        val datum = Staat.start?.plusDays(m.tag.toLong())
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.art.symbol, fontSize = 18.sp, modifier = Modifier.width(32.dp))
                            Column(Modifier.weight(1f)) {
                                Text(m.titel(), color = Farbe.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                if (m.details.isNotEmpty()) Klein(m.details)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${tr("Tag", "Day")} ${m.tag}", color = Farbe.EisHell, fontSize = 13.sp)
                                Klein("~${datum?.format(KURZ) ?: ""} · ${m.tag - alter} ${tr("T.", "d")}")
                            }
                        }
                    }
                    if (naechste.isEmpty()) Klein(tr("Alles Bekannte ist schon da 🎉", "Everything known is already here 🎉"))
                }
            }

            item {
                Karte(akzent = Farbe.Eis) {
                    Titel(tr("Event-Wochen", "Event weeks"), "🗓")
                    val svs = Staat.svsAb(heute)
                    if (svs == null) {
                        Klein(tr("Gib einmal das Datum vom nächsten SvS-Kampftag (Samstag) ein – dann rechnet die App den 4-Wochen-Rhythmus für deinen Staat aus.",
                            "Enter the date of the next SvS battle day (Saturday) once – then the app works out the 4-week rhythm for your state."))
                    } else {
                        Wert(tr("Nächster SvS-Kampf", "Next SvS battle"), "${wochentag(svs)} ${svs.format(DATUM)}", Farbe.Feuer)
                        for (w in 0 until 4) {
                            val montag = Staat.montag(heute).plusWeeks(w.toLong())
                            val idx = Staat.zyklusWoche(montag) ?: continue
                            val events = Events.wocheImZyklus(idx, alter + w * 7)
                            Row(verticalAlignment = Alignment.Top) {
                                Text(if (w == 0) tr("Jetzt", "Now") else montag.format(KURZ), color = if (w == 0) Farbe.Feuer else Farbe.EisHell,
                                    fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(64.dp))
                                Text(events.joinToString(" · "), color = Farbe.Text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            }
                        }
                        Klein(tr("Typischer Rhythmus älterer Staaten – kann abweichen. Bear Hunt (alle ~2 Tage) und Alliance Championship (jede Woche) laufen immer.",
                            "Typical rhythm of older states – may differ. Bear Hunt (every ~2 days) and Alliance Championship (weekly) always run."))
                    }
                    FlacherKnopf("📅 " + tr("Nächsten SvS-Kampftag wählen", "Pick next SvS battle day"), Modifier.fillMaxWidth()) {
                        datumWaehlen(ctx, Staat.naechsterSvs) { Staat.setzeSvs(ctx, it) }
                    }
                }
            }

            item {
                Karte {
                    Titel(tr("Wiederkehrende Events", "Recurring events"), "🔁")
                    Events.wiederkehrend.filter { it.abTag <= alter }.forEach { e ->
                        Column {
                            Row {
                                Text(e.name, color = Farbe.EisHell, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                Text(e.rhythmus(), color = Farbe.Grau, fontSize = 12.sp)
                            }
                            Klein("💡 " + e.tipp())
                        }
                    }
                }
            }

            item {
                Karte {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Titel(tr("Schon da", "Already here") + " (${erreicht.size})", "✅")
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { alleZeigen = !alleZeigen }) { Text(if (alleZeigen) "▲" else "▼") }
                    }
                    if (alleZeigen) erreicht.reversed().forEach { m ->
                        Klein("${m.art.symbol} ${tr("Tag", "Day")} ${m.tag}: ${m.titel()}" + if (m.details.isNotEmpty()) " – ${m.details}" else "", Farbe.Text)
                    }
                }
            }
        }
        item {
            Klein("  " + tr("Tage sind Richtwerte aus der Community – jeder Staat läuft etwas anders, Updates können Termine verschieben.",
                "Days are community estimates – every state runs a bit differently, updates can shift dates."))
            Spacer(Modifier.size(30.dp))
        }
    }
}
