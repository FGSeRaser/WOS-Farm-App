package de.fgseraser.wosfarm

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.fgseraser.wosfarm.game.Staat
import de.fgseraser.wosfarm.ui.AblaeufeSeite
import de.fgseraser.wosfarm.ui.BilderSeite
import de.fgseraser.wosfarm.ui.BotSeite
import de.fgseraser.wosfarm.ui.EinstellungenSeite
import de.fgseraser.wosfarm.ui.Farbe
import de.fgseraser.wosfarm.ui.RechnerSeite
import de.fgseraser.wosfarm.ui.StaatSeite
import de.fgseraser.wosfarm.ui.WissenSeite
import de.fgseraser.wosfarm.ui.TexteSeite
import de.fgseraser.wosfarm.ui.WosTheme
import de.fgseraser.wosfarm.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** WOS Farm App – von FGSeRaser (https://github.com/FGSeRaser) */
class MainActivity : ComponentActivity() {
    private var startTab by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Staat.lade(this)
        Texte.lade(this)
        startTab = intent?.getIntExtra("tab", 0) ?: 0
        setContent { WosTheme { Hauptfenster(startTab) { startTab = it } } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        startTab = intent.getIntExtra("tab", startTab)
    }
}

private data class Reiter(val symbol: String, val de: String, val en: String)

private val REITER = listOf(
    Reiter("🤖", "Bot", "Bot"),
    Reiter("📜", "Abläufe", "Routines"),
    Reiter("🖼", "Bilder", "Pictures"),
    Reiter("🏰", "Staat", "State"),
    Reiter("🔥", "Rechner", "Calc"),
    Reiter("📚", "Wissen", "Guides"),
    Reiter("💬", "Texte", "Texts"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Hauptfenster(tab: Int, setzeTab: (Int) -> Unit) {
    val ctx = LocalContext.current
    Scaffold(
        containerColor = Farbe.Hintergrund,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("❄️ WOS Farm", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Farbe.EisHell)
                        Text("v${BuildConfig.VERSION_NAME} · Build ${BuildConfig.VERSION_CODE} · ${tr("von", "by")} ${App.AUTOR}", fontSize = 11.sp, color = Farbe.Grau)
                    }
                },
                actions = {
                    TextButton(onClick = { setzeTab(if (tab == 9) 0 else 9) }) { Text(if (tab == 9) "✕" else "⚙️", fontSize = 22.sp) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Farbe.Hintergrund)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = Farbe.Karte) {
                REITER.forEachIndexed { i, r ->
                    NavigationBarItem(
                        selected = tab == i, onClick = { setzeTab(i) }, alwaysShowLabel = false,
                        icon = { Text(r.symbol, fontSize = 20.sp) },
                        label = { Text(tr(r.de, r.en), fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(indicatorColor = Farbe.Eis.copy(alpha = 0.25f), selectedTextColor = Farbe.EisHell, unselectedTextColor = Farbe.Grau)
                    )
                }
            }
        }
    ) { abstand ->
        Box(Modifier.padding(abstand).fillMaxSize()) {
            when (tab) {
                0 -> BotSeite()
                1 -> AblaeufeSeite()
                2 -> BilderSeite()
                3 -> StaatSeite()
                4 -> RechnerSeite()
                5 -> WissenSeite()
                6 -> TexteSeite()
                else -> EinstellungenSeite()
            }
        }
    }
    UpdateDialog(automatisch = true)
}

fun autoUpdateAn(ctx: Context) = ctx.getSharedPreferences("einstellungen", Context.MODE_PRIVATE).getBoolean("auto_update", true)

/** Fragt beim Start (höchstens alle 6 Stunden) nach einem Update und bietet die Installation an. */
@Composable
fun UpdateDialog(automatisch: Boolean, manuell: Int = 0, ergebnis: (String) -> Unit = {}) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<Updater.Info?>(null) }
    var fortschritt by remember { mutableIntStateOf(-1) }
    var fehler by remember { mutableStateOf("") }

    LaunchedEffect(manuell) {
        val p = ctx.getSharedPreferences("einstellungen", Context.MODE_PRIVATE)
        if (automatisch) {
            if (!autoUpdateAn(ctx) || System.currentTimeMillis() - p.getLong("update_zuletzt", 0) < 6 * 3600_000L) return@LaunchedEffect
        } else if (manuell == 0) return@LaunchedEffect
        val neu = withContext(Dispatchers.IO) { try { Updater.pruefe() } catch (e: Exception) { null } }
        p.edit().putLong("update_zuletzt", System.currentTimeMillis()).apply()
        info = neu
        if (!automatisch) ergebnis(if (neu == null) tr("Du hast die neueste Version ✅", "You have the latest version ✅") else "")
    }

    val i = info ?: return
    AlertDialog(
        onDismissRequest = { if (fortschritt < 0) info = null },
        title = { Text("⬆️ " + tr("Update verfügbar", "Update available")) },
        text = {
            Column {
                Text("${i.name}\n\n${i.text.take(400)}")
                if (fortschritt >= 0) { LinearProgressIndicator(progress = { fortschritt / 100f }, modifier = Modifier.padding(top = 12.dp)) }
                if (fehler.isNotEmpty()) Text(fehler, color = Farbe.Rot)
            }
        },
        confirmButton = {
            TextButton(enabled = fortschritt < 0, onClick = {
                if (!Updater.darfInstallieren(ctx)) {
                    fehler = tr("Bitte „Apps installieren“ für WOS Farm erlauben und nochmal tippen.", "Please allow 'install apps' for WOS Farm and tap again.")
                    Updater.erlaubnisOeffnen(ctx)
                } else {
                    fortschritt = 0; fehler = ""
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) { Updater.ladeUndInstalliere(ctx, i) { p -> fortschritt = p } }
                            info = null
                        } catch (e: Exception) {
                            fehler = tr("Download fehlgeschlagen", "Download failed") + ": ${e.message}"
                        }
                        fortschritt = -1
                    }
                }
            }) { Text(tr("Jetzt installieren", "Install now")) }
        },
        dismissButton = { TextButton(enabled = fortschritt < 0, onClick = { info = null }) { Text(tr("Später", "Later")) } }
    )
}

