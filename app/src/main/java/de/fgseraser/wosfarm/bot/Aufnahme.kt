package de.fgseraser.wosfarm.bot

import android.accessibilityservice.GestureDescription
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import de.fgseraser.wosfarm.tr
import kotlinx.coroutines.flow.MutableStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Aufnahme: Du spielst den Ablauf einmal vor. Eine unsichtbare Schicht liegt über dem Spiel,
 * merkt sich jeden Tipp (Stelle, Zeit und ein kleines Bild drumherum) und gibt ihn sofort ans Spiel weiter.
 * Daraus wird ein Skript mit „klick“-Schritten: beim Abspielen wird das Bild gesucht,
 * kommt es nicht, wird an der aufgenommenen Stelle getippt. – von FGSeRaser
 */
object Aufnahme {
    val laeuft = MutableStateFlow(false)
    val schritte = MutableStateFlow(0)
    private val haupt = Handler(Looper.getMainLooper())
    private var dienst: FarmService? = null
    private var ansicht: AufnahmeSchicht? = null
    private var params: WindowManager.LayoutParams? = null
    private var name = ""
    private val zeilen = ArrayList<String>()
    private var letzteZeit = 0L
    private var bildNr = 0

    fun sauber(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9_]+"), "_").trim('_').take(30).ifEmpty { "aufnahme" }

    /** Startet die Aufnahme nach [verzoegerung] ms (Zeit, um ins Spiel zu wechseln). */
    fun starte(d: FarmService, skriptName: String, verzoegerung: Long = 0) {
        if (laeuft.value) return
        haupt.postDelayed({ losWennSpiel(d, sauber(skriptName), 0) }, verzoegerung)
    }

    /** Erst loslegen, wenn Whiteout Survival wirklich vorne ist (Ladebildschirm kann dauern). */
    private fun losWennSpiel(d: FarmService, n: String, versuch: Int) {
        if (FarmService.spielVorne() || versuch >= 120) los(d, n)
        else haupt.postDelayed({ losWennSpiel(d, n, versuch + 1) }, 500)
    }

    private fun los(d: FarmService, n: String) {
        if (laeuft.value) return
        dienst = d; name = n
        zeilen.clear(); bildNr = 0; letzteZeit = 0L; schritte.value = 0
        schlange.clear(); arbeitet = false
        zeilen += "# ${tr("Aufnahme", "Recording")} '$n' – ${SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.US).format(Date())}"
        zeilen += "# WOS Farm App – von FGSeRaser (github.com/FGSeRaser)"
        zeilen += "# klick bild x% y% = ${tr("Bild suchen und tippen, sonst an der Stelle tippen", "find picture and tap, else tap the spot")}"
        zeilen += ""
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        p.fitInsetsTypes = 0
        val v = AufnahmeSchicht(d)
        (d.getSystemService(Context.WINDOW_SERVICE) as WindowManager).addView(v, p)
        ansicht = v; params = p
        laeuft.value = true
        Blase.verstecke(true)
        Bot.log("⏺ ${tr("Aufnahme läuft", "Recording")}: $n")
    }

    /** Beenden und speichern. Gibt den Skriptnamen zurück. */
    fun beende(): String? {
        if (!laeuft.value) return null
        if (arbeitet || schlange.isNotEmpty()) {
            // noch Berührungen unterwegs -> gleich nochmal
            haupt.postDelayed({ beende() }, 300)
            return name
        }
        zeilen += "fertig"
        Ablage.skriptDatei(name).writeText(zeilen.joinToString("\n") + "\n")
        Bot.log("💾 ${tr("Aufnahme gespeichert", "Recording saved")}: $name.txt (${schritte.value} ${tr("Schritte", "steps")})")
        weg()
        return name
    }

    fun abbrechen() { if (laeuft.value) weg() }

    private fun weg() {
        ansicht?.let { v -> try { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).removeView(v) } catch (_: Exception) {} }
        ansicht = null; params = null
        schlange.clear(); arbeitet = false
        laeuft.value = false
        Blase.verstecke(false)
    }

    private fun beruehrbar(ja: Boolean) {
        val v = ansicht ?: return; val p = params ?: return
        p.flags = if (ja) p.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        else p.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        try { (v.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).updateViewLayout(v, p) } catch (_: Exception) {}
    }

    private fun p(wert: Float, max: Int) = "%.1f".format(Locale.US, wert * 100f / max)

    private fun warteZeile(jetzt: Long) {
        if (letzteZeit > 0) {
            val sek = (jetzt - letzteZeit) / 1000.0
            if (sek > 3.0) zeilen += "warte ${"%.1f".format(Locale.US, minOf(120.0, sek - 1.5))}"
        }
    }

    private fun zurueckDruecken() {
        val d = dienst ?: return
        if (arbeitet || schlange.isNotEmpty()) { haupt.postDelayed({ zurueckDruecken() }, 250); return }
        warteZeile(SystemClock.uptimeMillis())
        zeilen += "zurueck"
        schritte.value = schritte.value + 1
        beruehrbar(false)
        d.zurueck()
        haupt.postDelayed({ letzteZeit = SystemClock.uptimeMillis(); beruehrbar(true); ansicht?.invalidate() }, 350)
    }

    /** Eine fertige Berührung: speichern und ans Spiel weitergeben. */
    private fun geste(punkte: List<Pair<Float, Float>>, start: Long, ende: Long, bild: Bitmap?) {
        val d = dienst ?: return
        val w = d.breite; val h = d.hoehe
        val (x0, y0) = punkte.first(); val (x1, y1) = punkte.last()
        val dauer = (ende - start).coerceAtLeast(40)
        val weg = hypot(x1 - x0, y1 - y0)
        warteZeile(start)

        val stroke: GestureDescription.StrokeDescription
        if (weg > w * 0.03f) {
            // Wischen
            zeilen += "wische ${p(x0, w)} ${p(y0, h)} ${p(x1, w)} ${p(y1, h)} ${dauer.coerceIn(100, 3000)}"
            val pfad = Path()
            val schritt = maxOf(1, punkte.size / 20)
            punkte.filterIndexed { i, _ -> i % schritt == 0 || i == punkte.lastIndex }.forEachIndexed { i, (x, y) ->
                if (i == 0) pfad.moveTo(x, y) else pfad.lineTo(x, y)
            }
            stroke = GestureDescription.StrokeDescription(pfad, 0, dauer.coerceIn(100, 3000))
        } else {
            // Tippen oder Halten – mit Bild um die Stelle
            bildNr++
            val bildName = "rec_${name}_$bildNr".take(60)
            if (bild != null) {
                val g = (minOf(bild.width, bild.height) * 0.14f).roundToInt()
                val sx = bild.width.toFloat() / w; val sy = bild.height.toFloat() / h
                val cx = (x0 * sx).roundToInt(); val cy = (y0 * sy).roundToInt()
                Vision.speichere(bild, bildName, Rect(cx - g / 2, cy - g / 2, cx + g / 2, cy + g / 2))
            }
            val halten = dauer >= 550
            zeilen += "klick $bildName ${p(x0, w)} ${p(y0, h)}" + if (halten) " ${"%.1f".format(Locale.US, dauer / 1000.0)}" else ""
            val pfad = Path().apply { moveTo(x0, y0); if (halten) lineTo(x0 + 1, y0) }
            stroke = GestureDescription.StrokeDescription(pfad, 0, if (halten) dauer.coerceAtMost(10_000) else 60)
        }
        bild?.recycle()   // der große Screenshot wird nicht mehr gebraucht
        schritte.value = schritte.value + 1
        Bot.log("⏺ ${tr("Schritt", "Step")} ${schritte.value}: ${zeilen.last()}")
        // Schicht kurz durchlässig machen, warten bis das wirklich gilt, dann den Tipp ans Spiel geben
        val geste = GestureDescription.Builder().addStroke(stroke).build()
        beruehrbar(false)
        ansicht?.gibWeiter(true)
        haupt.postDelayed({
            d.gesteAsync(geste) {
                beruehrbar(true)
                ansicht?.gibWeiter(false)
                letzteZeit = SystemClock.uptimeMillis()
                // nächste Berührung aus der Warteschlange (kurz warten, damit das Spiel reagieren kann)
                haupt.postDelayed({ arbeitet = false; naechste() }, 120)
            }
        }, 120)
    }

    // ---------- Warteschlange: keine Berührung geht verloren, auch wenn du schnell tippst ----------

    private class Beruehrung(val punkte: List<Pair<Float, Float>>, val start: Long, val ende: Long)
    private val schlange = ArrayDeque<Beruehrung>()
    private var arbeitet = false

    private fun merke(b: Beruehrung) {
        schlange.addLast(b)
        ansicht?.invalidate()
        naechste()
    }

    /** Nächste Berührung: Screenshot (so wie das Spiel JETZT aussieht), dann speichern und weitergeben. */
    private fun naechste() {
        if (arbeitet || !laeuft.value) return
        val b = schlange.removeFirstOrNull() ?: return
        val d = dienst ?: return
        arbeitet = true
        var erledigt = false
        val weiter: (Bitmap?) -> Unit = { bmp ->
            if (!erledigt) { erledigt = true; geste(b.punkte, b.start, b.ende, bmp) } else bmp?.recycle()
        }
        d.screenshotAsync { bmp -> weiter(bmp) }
        // Kommt der Screenshot nicht: ohne Bild weiter (dann nur feste Stelle)
        haupt.postDelayed({ weiter(null) }, 1200)
    }

    val wartend: Int get() = schlange.size + if (arbeitet) 1 else 0

    /** Die Schicht über dem Spiel. Oben in der Mitte: kleine Leiste mit ↩ und ⏹. */
    @SuppressLint("ViewConstructor")
    private class AufnahmeSchicht(val d: FarmService) : View(d) {
        private val leiste = RectF()
        private val knopfZurueck = RectF()
        private val knopfStopp = RectF()
        private val stift = Paint(Paint.ANTI_ALIAS_FLAG)
        private val punkte = ArrayList<Pair<Float, Float>>()
        private var start = 0L
        private var inLeiste = false
        private var weitergeben = false

        fun gibWeiter(ja: Boolean) { weitergeben = ja; invalidate() }

        override fun onDraw(c: Canvas) {
            val w = width.toFloat()
            val lb = minOf(w * 0.62f, 700f); val lh = 92f
            leiste.set((w - lb) / 2, 40f, (w + lb) / 2, 40f + lh)
            stift.color = Color.argb(215, 20, 28, 38)
            c.drawRoundRect(leiste, lh / 2, lh / 2, stift)
            // Ampel: rot = nimmt auf, gelb = gibt gerade einen Tipp ans Spiel weiter
            stift.color = if (weitergeben || wartend > 0) Color.rgb(255, 196, 0) else Color.rgb(255, 70, 70)
            c.drawCircle(leiste.left + 48f, leiste.centerY(), 15f, stift)
            stift.color = Color.WHITE; stift.textSize = 38f
            val text = "${schritte.value}" + if (wartend > 1) "  ⏳${wartend - 1}" else ""
            c.drawText(text, leiste.left + 80f, leiste.centerY() + 13f, stift)
            val k = 76f
            knopfZurueck.set(leiste.right - 2 * k - 24f, leiste.top + 8f, leiste.right - k - 24f, leiste.bottom - 8f)
            knopfStopp.set(leiste.right - k - 12f, leiste.top + 8f, leiste.right - 12f, leiste.bottom - 8f)
            stift.textSize = 46f
            c.drawText("↩", knopfZurueck.centerX() - 16f, knopfZurueck.centerY() + 16f, stift)
            c.drawText("⏹", knopfStopp.centerX() - 20f, knopfStopp.centerY() + 16f, stift)
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    inLeiste = leiste.contains(e.x, e.y)
                    if (inLeiste) return true
                    punkte.clear(); punkte += e.rawX to e.rawY
                    start = SystemClock.uptimeMillis()
                }
                MotionEvent.ACTION_MOVE -> if (!inLeiste) punkte += e.rawX to e.rawY
                MotionEvent.ACTION_UP -> {
                    if (inLeiste) {
                        when {
                            knopfStopp.contains(e.x, e.y) -> beende()
                            knopfZurueck.contains(e.x, e.y) -> zurueckDruecken()
                        }
                        invalidate(); return true
                    }
                    punkte += e.rawX to e.rawY
                    merke(Beruehrung(ArrayList(punkte), start, SystemClock.uptimeMillis()))
                    invalidate()
                }
                MotionEvent.ACTION_CANCEL -> punkte.clear()
            }
            return true
        }
    }
}
