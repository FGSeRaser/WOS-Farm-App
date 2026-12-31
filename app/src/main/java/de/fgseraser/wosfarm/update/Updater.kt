package de.fgseraser.wosfarm.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import de.fgseraser.wosfarm.App
import de.fgseraser.wosfarm.BuildConfig
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Automatische Updates: fragt bei GitHub nach dem neuesten Release (build-N) und installiert die APK.
 * – von FGSeRaser (https://github.com/FGSeRaser)
 */
object Updater {
    data class Info(val build: Int, val name: String, val text: String, val apkUrl: String)

    private fun verbindung(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000; readTimeout = 30_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "WOS-Farm-App")
        }

    /** Neueres Release oder null. Blockiert – nicht auf dem Haupt-Thread aufrufen. */
    fun pruefe(): Info? {
        val c = verbindung("https://api.github.com/repos/${App.REPO}/releases/latest")
        try {
            if (c.responseCode != 200) return null
            val j = JSONObject(c.inputStream.bufferedReader().readText())
            val build = j.optString("tag_name").removePrefix("build-").toIntOrNull() ?: return null
            if (build <= BuildConfig.VERSION_CODE) return null
            val assets = j.optJSONArray("assets") ?: return null
            var url = ""
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name").endsWith(".apk")) { url = a.optString("browser_download_url"); break }
            }
            if (url.isEmpty()) return null
            return Info(build, j.optString("name"), j.optString("body"), url)
        } finally { c.disconnect() }
    }

    fun darfInstallieren(ctx: Context) = ctx.packageManager.canRequestPackageInstalls()

    fun erlaubnisOeffnen(ctx: Context) {
        ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${ctx.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Lädt die APK (Fortschritt 0..100) und öffnet die Installation. Blockiert. */
    fun ladeUndInstalliere(ctx: Context, info: Info, fortschritt: (Int) -> Unit) {
        val ordner = File(ctx.cacheDir, "updates").apply { mkdirs() }
        ordner.listFiles()?.forEach { it.delete() }
        val datei = File(ordner, "WOS-Farm-App-${info.build}.apk")
        var url = info.apkUrl
        var c = verbindung(url)
        // GitHub leitet auf den Download-Server um
        var weiter = 0
        while (c.responseCode in 300..399 && weiter < 5) {
            url = c.getHeaderField("Location"); c.disconnect(); c = verbindung(url); weiter++
        }
        try {
            val gesamt = c.contentLengthLong
            var geladen = 0L
            c.inputStream.use { ein ->
                datei.outputStream().use { aus ->
                    val puffer = ByteArray(64 * 1024)
                    while (true) {
                        val n = ein.read(puffer); if (n < 0) break
                        aus.write(puffer, 0, n); geladen += n
                        if (gesamt > 0) fortschritt((geladen * 100 / gesamt).toInt())
                    }
                }
            }
        } finally { c.disconnect() }
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.dateien", datei)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
