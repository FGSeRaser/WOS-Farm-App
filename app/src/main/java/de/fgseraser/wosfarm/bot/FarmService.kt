package de.fgseraser.wosfarm.bot

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Bitmap
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Display
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class BotFehler(text: String) : Exception(text)

/**
 * Die Bedienungshilfe: tippt, wischt, hält gedrückt und macht Screenshots – ohne Root, ohne PC.
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */
class FarmService : AccessibilityService() {

    companion object {
        @Volatile var instanz: FarmService? = null
            private set
        val aktiv = MutableStateFlow(false)
        /** Welche App gerade vorne ist ("" = noch unbekannt). */
        val vordergrund = MutableStateFlow("")

        /** Whiteout Survival (auch andere Varianten des Herstellers). */
        fun istSpiel(paket: String) = paket == de.fgseraser.wosfarm.App.SPIEL_PAKET || paket.startsWith("com.gof.")

        /** Ist das Spiel vorne? Unbekannt zählt als ja (dann blockieren wir nichts). */
        fun spielVorne(): Boolean = vordergrund.value.let { it.isEmpty() || istSpiel(it) }
    }

    private val ausfuehrer = Executors.newSingleThreadExecutor()
    private val haupt = Handler(Looper.getMainLooper())
    @Volatile private var letzterShot = 0L

    val breite: Int get() = (getSystemService(WINDOW_SERVICE) as WindowManager).maximumWindowMetrics.bounds.width()
    val hoehe: Int get() = (getSystemService(WINDOW_SERVICE) as WindowManager).maximumWindowMetrics.bounds.height()

    /** Alle 1,5 s nachsehen, welche App wirklich vorne ist – Ereignisse allein gehen manchmal verloren. */
    private val pruefer = object : Runnable {
        override fun run() { pruefeVorne(); haupt.postDelayed(this, 1500) }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instanz = this
        aktiv.value = true
        Blase.zeige(this)
        haupt.removeCallbacks(pruefer)
        haupt.post(pruefer)
    }

    /**
     * Die App im obersten normalen Fenster. Überlagerungen (unsere Blase, Google-Play-Spiele-Banner,
     * Game-Booster, Tastatur, Benachrichtigungen) sind keine App-Fenster und zählen nicht.
     */
    fun vorneApp(): String? = try {
        val apps = windows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        val w = apps.firstOrNull { it.isFocused } ?: apps.firstOrNull { it.isActive } ?: apps.firstOrNull()
        w?.root?.packageName?.toString()
    } catch (_: Exception) { null }

    private fun pruefeVorne() {
        val p = vorneApp() ?: return
        if (p != vordergrund.value) {
            vordergrund.value = p
            Blase.vordergrundGeaendert(p)
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val typ = event?.eventType ?: return
        if (typ != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && typ != AccessibilityEvent.TYPE_WINDOWS_CHANGED) return
        // Fensterliste ist oft erst einen Moment später aktuell
        haupt.removeCallbacks(pruefer)
        haupt.postDelayed(pruefer, 250)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        haupt.removeCallbacks(pruefer)
        Bot.stoppe()
        Aufnahme.abbrechen()
        Blase.weg()
        instanz = null
        aktiv.value = false
        super.onDestroy()
    }

    // ---------- Screenshots ----------

    /** Screenshot asynchron (für die Aufnahme auf dem Haupt-Thread). */
    fun screenshotAsync(fertig: (Bitmap?) -> Unit) {
        val warten = 360 - (SystemClock.uptimeMillis() - letzterShot)
        val los = Runnable {
            letzterShot = SystemClock.uptimeMillis()
            takeScreenshot(Display.DEFAULT_DISPLAY, ausfuehrer, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                    val hw = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace)
                    val bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                    hw?.recycle(); r.hardwareBuffer.close()
                    haupt.post { fertig(bmp) }
                }
                override fun onFailure(code: Int) { haupt.post { fertig(null) } }
            })
        }
        if (warten > 0) haupt.postDelayed(los, warten) else haupt.post(los)
    }

    /** Screenshot und warten (nur vom Bot-Thread aufrufen, nie vom Haupt-Thread). */
    fun screenshot(): Bitmap {
        repeat(6) {
            val warten = 360 - (SystemClock.uptimeMillis() - letzterShot)
            if (warten > 0) Thread.sleep(warten)
            val latch = CountDownLatch(1)
            var bild: Bitmap? = null
            letzterShot = SystemClock.uptimeMillis()
            takeScreenshot(Display.DEFAULT_DISPLAY, ausfuehrer, object : AccessibilityService.TakeScreenshotCallback {
                override fun onSuccess(r: AccessibilityService.ScreenshotResult) {
                    val hw = Bitmap.wrapHardwareBuffer(r.hardwareBuffer, r.colorSpace)
                    bild = hw?.copy(Bitmap.Config.ARGB_8888, false)
                    hw?.recycle(); r.hardwareBuffer.close()
                    latch.countDown()
                }
                override fun onFailure(code: Int) { latch.countDown() }
            })
            latch.await(5, TimeUnit.SECONDS)
            bild?.let { return it }
            Thread.sleep(400)
        }
        throw BotFehler("Screenshot fehlgeschlagen – Bildschirm an und entsperrt?")
    }

    // ---------- Gesten ----------

    private fun geste(g: GestureDescription, maxMs: Long): Boolean {
        val latch = CountDownLatch(1)
        var ok = false
        val gesendet = dispatchGesture(g, object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(d: GestureDescription?) { ok = true; latch.countDown() }
            override fun onCancelled(d: GestureDescription?) { latch.countDown() }
        }, haupt)
        if (!gesendet) return false
        latch.await(maxMs + 3000, TimeUnit.MILLISECONDS)
        return ok
    }

    private fun klemme(x: Float, y: Float): Pair<Float, Float> =
        x.coerceIn(1f, breite - 2f) to y.coerceIn(1f, hoehe - 2f)

    fun tippe(x: Float, y: Float, zufallPx: Int = Konfig.ganz("zufall_tippen_px")) {
        val j = zufallPx.coerceAtLeast(0)
        val (px, py) = klemme(x + Random.nextInt(-j, j + 1), y + Random.nextInt(-j, j + 1))
        val p = Path().apply { moveTo(px, py) }
        geste(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, Random.nextLong(45, 90))).build(), 200)
    }

    fun wische(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long = 400) {
        val (a, b) = klemme(x1, y1); val (c, d) = klemme(x2, y2)
        val p = Path().apply { moveTo(a, b); lineTo(c, d) }
        geste(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, ms.coerceIn(50, 10_000))).build(), ms)
    }

    /** Wischen entlang der aufgenommenen Punkte (Aufnahme). */
    fun pfad(punkte: List<Pair<Float, Float>>, ms: Long) {
        if (punkte.isEmpty()) return
        val p = Path()
        punkte.forEachIndexed { i, (x, y) -> val (a, b) = klemme(x, y); if (i == 0) p.moveTo(a, b) else p.lineTo(a, b) }
        geste(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, ms.coerceIn(50, 10_000))).build(), ms)
    }

    fun halte(x: Float, y: Float, ms: Long) {
        val (a, b) = klemme(x, y)
        val p = Path().apply { moveTo(a, b); lineTo(a + 1, b) }
        geste(GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(p, 0, ms.coerceIn(100, 60_000))).build(), ms)
    }

    /** Mit zwei Fingern zusammenziehen = rauszoomen (das konnte der PC-Bot über ADB nicht). */
    fun zoomRaus(staerke: Float = 0.35f) {
        val cx = breite / 2f; val cy = hoehe / 2f; val d = breite * staerke
        val f1 = Path().apply { moveTo(cx - d, cy - d); lineTo(cx - 20, cy - 20) }
        val f2 = Path().apply { moveTo(cx + d, cy + d); lineTo(cx + 20, cy + 20) }
        geste(GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(f1, 0, 450))
            .addStroke(GestureDescription.StrokeDescription(f2, 0, 450)).build(), 450)
    }

    fun zurueck() { performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK) }

    /** Geste ohne Warten (für die Aufnahme: der Haupt-Thread darf nicht blockieren). */
    fun gesteAsync(g: GestureDescription, fertig: () -> Unit) {
        val ok = dispatchGesture(g, object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(d: GestureDescription?) { fertig() }
            override fun onCancelled(d: GestureDescription?) { fertig() }
        }, haupt)
        if (!ok) haupt.post(fertig)
    }
}
