package de.fgseraser.wosfarm.bot

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import de.fgseraser.wosfarm.MainActivity
import de.fgseraser.wosfarm.tr
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

/**
 * Die kleine Blase über dem Spiel: ❄️ antippen = Menü (▶/⏹, ⏺ Aufnahme, 📸 Screenshot, 📱 App).
 * Lässt sich an den Rand ziehen. – von FGSeRaser
 */
object Blase {
    private val haupt = Handler(Looper.getMainLooper())
    private var dienst: FarmService? = null
    private var leiste: LinearLayout? = null
    private var params: WindowManager.LayoutParams? = null
    private var haupt_knopf: TextView? = null
    private var start_knopf: TextView? = null
    private val menue = ArrayList<View>()
    private var offen = false
    private var imSpiel = false        // Whiteout Survival ist gerade vorne
    private var manuellZu = false      // mit ✕ versteckt – kommt beim nächsten Spielstart wieder
    private var versteckt = false      // kurz weg (Aufnahme, Screenshot)

    fun nurImSpiel(ctx: Context) = ctx.getSharedPreferences("einstellungen", Context.MODE_PRIVATE).getBoolean("blase_nur_spiel", true)

    private fun soll(): Boolean {
        val d = dienst ?: return false
        return !versteckt && !manuellZu && (imSpiel || !nurImSpiel(d) || Bot.laeuft.value)
    }

    private fun sichtbarkeit() {
        val zeigen = soll()
        leiste?.visibility = if (zeigen) View.VISIBLE else View.GONE
        if (!zeigen) { zu(); textFensterZu() }
    }

    /** Vom Dienst: welche App ist vorne? Die Blase zeigt sich nur im Spiel. */
    fun vordergrundGeaendert(paket: String) {
        haupt.post {
            val spiel = FarmService.istSpiel(paket)
            if (spiel && !imSpiel) manuellZu = false   // neu ins Spiel gewechselt -> Blase wieder da
            imSpiel = spiel
            sichtbarkeit()
        }
    }

    fun an(ctx: Context) = ctx.getSharedPreferences("einstellungen", Context.MODE_PRIVATE).getBoolean("blase", true)

    private fun dp(ctx: Context, v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, ctx.resources.displayMetrics).toInt()

    private fun knopf(ctx: Context, text: String, gross: Boolean, klick: () -> Unit): TextView = TextView(ctx).apply {
        this.text = text
        setTextSize(TypedValue.COMPLEX_UNIT_SP, if (gross) 24f else 20f)
        gravity = Gravity.CENTER
        val g = dp(ctx, if (gross) 52f else 44f)
        layoutParams = LinearLayout.LayoutParams(g, g).apply { setMargins(dp(ctx, 3f), 0, dp(ctx, 3f), 0) }
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (gross) Color.argb(235, 16, 40, 62) else Color.argb(225, 22, 32, 44))
            setStroke(dp(ctx, 2f), Color.argb(255, 102, 192, 244))
        }
        setOnClickListener { klick() }
    }

    @SuppressLint("ClickableViewAccessibility")
    fun zeige(d: FarmService) {
        haupt.post {
            if (leiste != null || !an(d)) return@post
            dienst = d
            val l = LinearLayout(d).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val hk = knopf(d, "❄️", true) { umschalten() }
            val sk = knopf(d, "▶", false) { startStopp() }
            val ak = knopf(d, "⏺", false) { zu(); aufnahme() }
            val fk = knopf(d, "📸", false) { zu(); foto() }
            val tk = knopf(d, "💬", false) { zu(); textFenster() }
            val ok = knopf(d, "📱", false) { zu(); appOeffnen() }
            val xk = knopf(d, "✕", false) {
                zu(); manuellZu = true; sichtbarkeit()
                toast(tr("Blase versteckt – kommt beim nächsten Spielstart wieder", "Bubble hidden – comes back next time you open the game"))
            }
            l.addView(hk)
            for (v in listOf(sk, tk, ak, fk, ok, xk)) { v.visibility = View.GONE; l.addView(v); menue += v }
            haupt_knopf = hk; start_knopf = sk

            val p = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = (d.hoehe * 0.32f).toInt() }

            // Ziehen am ❄️
            var sx = 0f; var sy = 0f; var px = 0; var py = 0; var gezogen = false
            hk.setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> { sx = e.rawX; sy = e.rawY; px = p.x; py = p.y; gezogen = false }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = e.rawX - sx; val dy = e.rawY - sy
                        if (abs(dx) + abs(dy) > dp(d, 8f)) gezogen = true
                        if (gezogen) { p.x = (px + dx).toInt(); p.y = (py + dy).toInt(); wm(d).updateViewLayout(l, p) }
                    }
                    MotionEvent.ACTION_UP -> if (!gezogen) hk.performClick()
                }
                true
            }
            wm(d).addView(l, p)
            leiste = l; params = p
            aktualisiere()
            sichtbarkeit()
        }
    }

    private fun wm(ctx: Context) = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    fun weg() {
        haupt.post {
            textFensterZu()
            val d = dienst; val l = leiste
            if (d != null && l != null) try { wm(d).removeView(l) } catch (_: Exception) {}
            leiste = null; menue.clear(); offen = false; dienst = null
        }
    }

    fun verstecke(ja: Boolean) { haupt.post { versteckt = ja; sichtbarkeit() } }

    /** Mit ✕ versteckt oder verschwunden -> wieder zeigen (kommt, sobald das Spiel vorne ist). */
    fun zurueckholen() {
        haupt.post {
            manuellZu = false; versteckt = false
            val d = FarmService.instanz
            if (leiste == null && d != null) zeige(d) else sichtbarkeit()
        }
    }

    fun aktualisiere() {
        haupt.post {
            val laeuft = Bot.laeuft.value
            start_knopf?.text = if (laeuft) "⏹" else "▶"
            haupt_knopf?.text = if (laeuft) "⚔️" else "❄️"
            sichtbarkeit()
        }
    }

    private fun umschalten() {
        offen = !offen
        menue.forEach { it.visibility = if (offen) View.VISIBLE else View.GONE }
    }

    private fun zu() { if (offen) umschalten() }

    private fun toast(text: String) { dienst?.let { Toast.makeText(it, text, Toast.LENGTH_SHORT).show() } }

    private fun startStopp() {
        if (Bot.laeuft.value) { Bot.stoppe(); toast(tr("Stoppe …", "Stopping …")) }
        else {
            val fehler = Bot.starte(Bot.letzterAuftrag)
            toast(fehler ?: "▶ ${Bot.letzterAuftrag.titel()}")
        }
        zu()
    }

    private fun aufnahme() {
        val d = dienst ?: return
        if (Bot.laeuft.value) { toast(tr("Erst den Bot stoppen.", "Stop the bot first.")); return }
        val name = "aufnahme_" + SimpleDateFormat("MMdd_HHmm", Locale.US).format(Date())
        toast(tr("⏺ Aufnahme startet – spiel den Ablauf einmal vor", "⏺ Recording starts – play the routine once"))
        Aufnahme.starte(d, name, 800)
    }

    /** Screenshot ohne Blase für „Bild aufnehmen“ in der App. */
    private fun foto() {
        val d = dienst ?: return
        verstecke(true)
        haupt.postDelayed({
            d.screenshotAsync { bmp ->
                verstecke(false)
                if (bmp == null) { toast(tr("Screenshot ging nicht", "Screenshot failed")); return@screenshotAsync }
                FileOutputStream(Ablage.letzterScreenshot).use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
                toast(tr("📸 Gespeichert – in der App unter 🖼 Bilder ausschneiden", "📸 Saved – crop it in the app under 🖼 Pictures"))
            }
        }, 250)
    }

    // ---------- 💬 gespeicherte Texte über dem Spiel ----------
    private var textAnsicht: View? = null

    private fun textFensterZu() {
        val d = dienst; val v = textAnsicht
        if (d != null && v != null) try { wm(d).removeView(v) } catch (_: Exception) {}
        textAnsicht = null
    }

    /** Kleines Fenster mit den gespeicherten Texten: antippen = kopiert. */
    private fun textFenster() {
        val d = dienst ?: return
        if (textAnsicht != null) { textFensterZu(); return }
        de.fgseraser.wosfarm.Texte.lade(d)
        val rahmen = LinearLayout(d).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(d, 12f), dp(d, 10f), dp(d, 12f), dp(d, 10f))
            background = GradientDrawable().apply {
                cornerRadius = dp(d, 18f).toFloat()
                setColor(Color.argb(240, 16, 28, 40))
                setStroke(dp(d, 2f), Color.argb(255, 102, 192, 244))
            }
        }
        val kopf = LinearLayout(d).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        kopf.addView(TextView(d).apply {
            text = "💬 " + tr("Antippen = kopieren", "Tap = copy")
            setTextColor(Color.rgb(184, 228, 255)); setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        })
        kopf.addView(TextView(d).apply {
            text = "✕"; setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
            setPadding(dp(d, 16f), dp(d, 4f), dp(d, 8f), dp(d, 4f))
            setOnClickListener { textFensterZu() }
        })
        rahmen.addView(kopf)
        val liste = LinearLayout(d).apply { orientation = LinearLayout.VERTICAL }
        val texte = de.fgseraser.wosfarm.Texte.liste.toList()
        if (texte.isEmpty()) liste.addView(TextView(d).apply {
            text = tr("Noch keine Texte – in der App unter 💬 anlegen.", "No texts yet – add them in the app under 💬.")
            setTextColor(Color.LTGRAY)
        })
        for (t in texte) {
            liste.addView(TextView(d).apply {
                text = "${t.titel}\n${t.text.lineSequence().firstOrNull()?.take(60) ?: ""}"
                setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setPadding(dp(d, 10f), dp(d, 8f), dp(d, 10f), dp(d, 8f))
                background = GradientDrawable().apply { cornerRadius = dp(d, 12f).toFloat(); setColor(Color.argb(255, 29, 46, 61)) }
                layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(d, 8f) }
                setOnClickListener {
                    de.fgseraser.wosfarm.Texte.kopiere(d, t)
                    toast("📋 " + tr("Kopiert – im Chat lange drücken → Einfügen", "Copied – long-press in the chat → Paste"))
                    textFensterZu()
                }
            })
        }
        rahmen.addView(android.widget.ScrollView(d).apply {
            addView(liste)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, minOf(dp(d, 360f), (d.hoehe * 0.5f).toInt()))
        })
        val p = WindowManager.LayoutParams(
            minOf(dp(d, 340f), (d.breite * 0.9f).toInt()), WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER }
        rahmen.setOnTouchListener { _, e -> if (e.actionMasked == MotionEvent.ACTION_OUTSIDE) textFensterZu(); false }
        wm(d).addView(rahmen, p)
        textAnsicht = rahmen
    }

    private fun appOeffnen() {
        val d = dienst ?: return
        d.startActivity(Intent(d, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            .putExtra("tab", 0))
    }
}
