package de.fgseraser.wosfarm.bot

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Wo alles liegt – gleich aufgebaut wie der PC-Bot (bilder/, skripte/, config.json, logs/).
 * So kann man den Ordner vom PC einfach als ZIP importieren. – von FGSeRaser
 */
object Ablage {
    lateinit var wurzel: File
        private set
    val bilder get() = File(wurzel, "bilder")
    val skripte get() = File(wurzel, "skripte")
    val logs get() = File(wurzel, "logs")
    val fehlerBilder get() = File(logs, "fehler")
    val config get() = File(wurzel, "config.json")
    val letzterScreenshot get() = File(wurzel, "letzter_screenshot.png")

    fun init(ctx: Context) {
        wurzel = ctx.getExternalFilesDir(null) ?: ctx.filesDir
        bilder.mkdirs(); skripte.mkdirs(); logs.mkdirs()
        // Mitgelieferte Skripte nur anlegen, wenn es sie noch nicht gibt (eigene Änderungen bleiben)
        ctx.assets.list("skripte")?.forEach { name ->
            val ziel = File(skripte, name)
            if (!ziel.exists()) ctx.assets.open("skripte/$name").use { i -> ziel.outputStream().use { i.copyTo(it) } }
        }
    }

    fun skriptNamen(): List<String> =
        skripte.listFiles { f -> f.extension == "txt" }?.map { it.nameWithoutExtension }?.sorted() ?: emptyList()

    fun bildNamen(): List<String> =
        bilder.listFiles { f -> f.extension.lowercase() == "png" }?.map { it.nameWithoutExtension }?.sorted() ?: emptyList()

    fun skriptDatei(name: String) = File(skripte, "$name.txt")
    fun bildDatei(name: String) = File(bilder, "$name.png")

    /** Alle Bildnamen, die in den Skripten vorkommen, aber noch fehlen. */
    fun fehlendeBilder(): List<String> {
        val vorhanden = bildNamen().toSet()
        val gebraucht = sortedSetOf<String>()
        for (name in skriptNamen()) {
            for (zeile in skriptDatei(name).readLines()) {
                gebraucht.addAll(Skript.bilderInZeile(zeile.substringBefore("#").trim()))
            }
        }
        return gebraucht.filter { it !in vorhanden && !it.contains("$") }
    }

    /**
     * ZIP vom PC-Bot (ganzer Ordner oder nur bilder/ + skripte/ + config.json) übernehmen.
     * Gibt (Bilder, Skripte, Config übernommen) zurück.
     */
    fun importiereZip(ctx: Context, uri: Uri): Triple<Int, Int, Boolean> {
        var nBilder = 0; var nSkripte = 0; var cfg = false
        ctx.contentResolver.openInputStream(uri)?.use { roh ->
            ZipInputStream(roh).use { zip ->
                var e: ZipEntry? = zip.nextEntry
                while (e != null) {
                    val pfad = e.name.replace('\\', '/')
                    val teile = pfad.split('/').filter { it.isNotEmpty() }
                    val datei = teile.lastOrNull() ?: ""
                    val ordner = if (teile.size >= 2) teile[teile.size - 2].lowercase() else ""
                    val sicher = datei.isNotEmpty() && !datei.contains("..") && !pfad.contains("venv/") && !pfad.contains("platform-tools/")
                    if (!e.isDirectory && sicher) {
                        when {
                            ordner == "bilder" && datei.lowercase().endsWith(".png") -> {
                                File(bilder, datei).outputStream().use { zip.copyTo(it) }; nBilder++
                            }
                            ordner == "skripte" && datei.endsWith(".txt") -> {
                                File(skripte, datei).outputStream().use { zip.copyTo(it) }; nSkripte++
                            }
                            datei == "config.json" && teile.size <= 2 -> {
                                Konfig.uebernehme(zip.readBytes().toString(Charsets.UTF_8)); cfg = true
                            }
                        }
                    }
                    e = zip.nextEntry
                }
            }
        }
        Vision.leereCache()
        return Triple(nBilder, nSkripte, cfg)
    }

    fun exportiereZip(ctx: Context, uri: Uri) {
        ctx.contentResolver.openOutputStream(uri)?.use { roh ->
            ZipOutputStream(roh).use { zip ->
                fun rein(f: File, name: String) {
                    zip.putNextEntry(ZipEntry(name)); f.inputStream().use { it.copyTo(zip) }; zip.closeEntry()
                }
                bilder.listFiles()?.forEach { rein(it, "bilder/${it.name}") }
                skripte.listFiles()?.forEach { rein(it, "skripte/${it.name}") }
                if (config.exists()) rein(config, "config.json")
            }
        }
    }
}
