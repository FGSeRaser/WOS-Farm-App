package de.fgseraser.wosfarm.bot

import android.graphics.Bitmap
import android.graphics.Rect
import org.opencv.android.OpenCVLoader
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc
import java.io.File
import java.io.FileOutputStream

/** Ein gefundenes Bild: Mitte (x, y) in Bildschirm-Pixeln und wie ähnlich (0..1). */
data class Treffer(val x: Int, val y: Int, val score: Double, val breite: Int = 0, val hoehe: Int = 0)

/** Ein Screenshot vom Handy, Graustufen werden nur einmal berechnet. */
class Bildschirm(val bitmap: Bitmap) {
    val breite get() = bitmap.width
    val hoehe get() = bitmap.height
    private var _rgba: Mat? = null
    private var _grau: Mat? = null

    val rgba: Mat
        get() = _rgba ?: Mat().also { Utils.bitmapToMat(bitmap, it); _rgba = it }
    val grau: Mat
        get() = _grau ?: Mat().also { Imgproc.cvtColor(rgba, it, Imgproc.COLOR_RGBA2GRAY); _grau = it }

    fun freigeben() { _rgba?.release(); _grau?.release(); _rgba = null; _grau = null }
}

/**
 * Findet die kleinen Bilder aus bilder/ (PNG-Dateien) auf dem Screenshot (wie beim PC-Bot, gleiche Werte).
 * Bilder in anderer Größe (z. B. am PC ausgeschnitten) werden einmal kalibriert und die Größe gemerkt.
 * – von FGSeRaser
 */
object Vision {
    private val FAKTOREN = listOf(1.5, 2.0, 2.5, 3.0, 1.25, 1.75, 2.25, 2.75, 3.5, 4.0, 0.75, 0.5)
    private val cache = HashMap<String, Pair<Long, Mat>>()
    var bereit = false
        private set

    fun init() { bereit = try { OpenCVLoader.initLocal() } catch (e: Throwable) { false } }

    fun vorhanden(name: String) = Ablage.bildDatei(name).exists()

    @Synchronized
    fun leereCache() { cache.values.forEach { it.second.release() }; cache.clear() }

    @Synchronized
    fun lade(name: String, faktor: Double? = null): Mat? {
        val datei = Ablage.bildDatei(name)
        if (!datei.exists()) return null
        val f = faktor ?: Konfig.faktor(name).takeIf { it > 0 } ?: 1.0
        val key = "$name@${Math.round(f * 1000)}"
        val zeit = datei.lastModified()
        cache[key]?.let { if (it.first == zeit) return it.second }
        val bild = Imgcodecs.imread(datei.absolutePath, Imgcodecs.IMREAD_GRAYSCALE)
        if (bild.empty()) return null
        val ergebnis = if (f != 1.0) {
            val neu = Mat()
            val w = maxOf(4, (bild.cols() * f).toInt()); val h = maxOf(4, (bild.rows() * f).toInt())
            Imgproc.resize(bild, neu, Size(w.toDouble(), h.toDouble()), 0.0, 0.0, if (f > 1) Imgproc.INTER_CUBIC else Imgproc.INTER_AREA)
            bild.release(); neu
        } else bild
        cache[key]?.second?.release()
        cache[key] = zeit to ergebnis
        return ergebnis
    }

    private fun match(grau: Mat, vorlage: Mat?): Treffer? {
        if (vorlage == null || vorlage.rows() > grau.rows() || vorlage.cols() > grau.cols()) return null
        val ergebnis = Mat()
        Imgproc.matchTemplate(grau, vorlage, ergebnis, Imgproc.TM_CCOEFF_NORMED)
        val mm = Core.minMaxLoc(ergebnis)
        ergebnis.release()
        val tw = vorlage.cols(); val th = vorlage.rows()
        val score = if (mm.maxVal.isNaN()) 0.0 else mm.maxVal
        return Treffer(mm.maxLoc.x.toInt() + tw / 2, mm.maxLoc.y.toInt() + th / 2, score, tw, th)
    }

    /** Ähnlichste Stelle, egal wie gut. */
    fun bester(schirm: Bildschirm, name: String, faktor: Double? = null): Treffer? = match(schirm.grau, lade(name, faktor))

    fun grenze(name: String) = Konfig.schwelle(name)

    fun finde(schirm: Bildschirm, name: String, schwelle: Double? = null): Treffer? {
        val t = bester(schirm, name) ?: return null
        return if (t.score >= (schwelle ?: grenze(name))) t else null
    }

    /**
     * Sucht ein Bild nur in der Nähe einer Stelle (für Aufnahme-Schritte): schneller und kein Verwechseln
     * mit gleich aussehenden Knöpfen woanders auf dem Bildschirm. Gibt (Treffer oder null, bester Wert) zurück.
     */
    fun findeNahe(schirm: Bildschirm, name: String, cx: Int, cy: Int, radiusX: Int, radiusY: Int, schwelle: Double): Pair<Treffer?, Double> {
        val v = lade(name) ?: return null to 0.0
        val g = schirm.grau
        val x1 = (cx - radiusX - v.cols() / 2).coerceIn(0, maxOf(0, g.cols() - 1))
        val y1 = (cy - radiusY - v.rows() / 2).coerceIn(0, maxOf(0, g.rows() - 1))
        val x2 = (cx + radiusX + v.cols() / 2).coerceIn(x1 + 1, g.cols())
        val y2 = (cy + radiusY + v.rows() / 2).coerceIn(y1 + 1, g.rows())
        if (x2 - x1 < v.cols() || y2 - y1 < v.rows()) return null to 0.0
        val teil = g.submat(y1, y2, x1, x2)
        val t = match(teil, v)
        teil.release()
        if (t == null) return null to 0.0
        val echt = t.copy(x = t.x + x1, y = t.y + y1)
        return (if (t.score >= schwelle) echt else null) to t.score
    }

    /** Probiert verschiedene Größen; passt eine, wird sie gemerkt. Gibt (Faktor, Treffer) zurück. */
    fun kalibriere(schirm: Bildschirm, name: String): Pair<Double, Treffer>? {
        val g = grenze(name)
        val zuerst = Konfig.faktorGlobal()
        val liste = (if (zuerst > 0 && zuerst != 1.0) listOf(zuerst) else emptyList()) + FAKTOREN.filter { it != zuerst }
        var best: Pair<Double, Treffer>? = null
        for (f in liste) {
            val t = match(schirm.grau, lade(name, f)) ?: continue
            if (best == null || t.score > best.second.score) best = f to t
            if (t.score >= maxOf(g, 0.92)) break
        }
        if (best != null && best.second.score >= g) {
            Konfig.merkeFaktor(name, best.first)
            return best
        }
        return null
    }

    // Knopffarben (OpenCV-HSV, wie beim PC-Bot): blau = „Alle ausführen“, grün = „Alles einfordern“
    private val FARBEN = mapOf(
        "blau" to (doubleArrayOf(98.0, 120.0, 170.0) to doubleArrayOf(112.0, 255.0, 255.0)),
        "gruen" to (doubleArrayOf(55.0, 130.0, 120.0) to doubleArrayOf(80.0, 255.0, 255.0)),
        "gelb" to (doubleArrayOf(18.0, 120.0, 170.0) to doubleArrayOf(32.0, 255.0, 255.0)),
    )
    private val BEREICHE = mapOf(
        "unten" to intArrayOf(0, 55, 100, 100),
        "links_unten" to intArrayOf(0, 55, 62, 100),
        "rechts_unten" to intArrayOf(38, 55, 100, 100),
        "ganz" to intArrayOf(0, 0, 100, 100),
    )

    /** Sucht einen breiten, farbigen Knopf im Bereich (hilft, wenn sich die Zahl auf dem Knopf ändert). */
    fun farbKnopf(schirm: Bildschirm, farbe: String, bereich: String = "unten"): Treffer? {
        val (lo, hi) = FARBEN[farbe] ?: return null
        val b = BEREICHE[bereich] ?: BEREICHE.getValue("unten")
        val w = schirm.breite; val h = schirm.hoehe
        val x1 = w * b[0] / 100; val y1 = h * b[1] / 100; val x2 = w * b[2] / 100; val y2 = h * b[3] / 100
        val teil = schirm.rgba.submat(y1, y2, x1, x2)
        val rgb = Mat(); val hsv = Mat(); val maske = Mat()
        Imgproc.cvtColor(teil, rgb, Imgproc.COLOR_RGBA2RGB)
        Imgproc.cvtColor(rgb, hsv, Imgproc.COLOR_RGB2HSV)
        Core.inRange(hsv, Scalar(lo[0], lo[1], lo[2]), Scalar(hi[0], hi[1], hi[2]), maske)
        val kern = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, Size(9.0, 9.0))
        Imgproc.morphologyEx(maske, maske, Imgproc.MORPH_CLOSE, kern)
        val konturen = ArrayList<MatOfPoint>()
        Imgproc.findContours(maske, konturen, Mat(), Imgproc.RETR_EXTERNAL, Imgproc.CHAIN_APPROX_SIMPLE)
        var beste: Treffer? = null
        var besteFlaeche = 0
        for (k in konturen) {
            val r = Imgproc.boundingRect(k)
            val flaeche = r.width * r.height
            val ok = r.width >= w * 0.18 && r.height >= h * 0.025 &&
                r.width.toDouble() / maxOf(r.height, 1) in 1.8..7.0 &&
                Imgproc.contourArea(k) >= flaeche * 0.6
            if (ok && flaeche > besteFlaeche) {
                besteFlaeche = flaeche
                beste = Treffer(x1 + r.x + r.width / 2, y1 + r.y + r.height / 2, 1.0, r.width, r.height)
            }
            k.release()
        }
        teil.release(); rgb.release(); hsv.release(); maske.release(); kern.release()
        return beste
    }

    /** Ausschnitt speichern. Selbst aufgenommen = passende Größe (Faktor 1). */
    fun speichere(bitmap: Bitmap, name: String, r: Rect): File {
        val x = r.left.coerceIn(0, bitmap.width - 2); val y = r.top.coerceIn(0, bitmap.height - 2)
        val w = r.width().coerceIn(2, bitmap.width - x); val h = r.height().coerceIn(2, bitmap.height - y)
        val teil = Bitmap.createBitmap(bitmap, x, y, w, h)
        val datei = Ablage.bildDatei(name)
        FileOutputStream(datei).use { teil.compress(Bitmap.CompressFormat.PNG, 100, it) }
        if (teil != bitmap) teil.recycle()
        synchronized(this) { cache.keys.filter { it.startsWith("$name@") }.forEach { k -> cache.remove(k)?.second?.release() } }
        Konfig.setzeFaktor(name, 1.0)
        return datei
    }
}
