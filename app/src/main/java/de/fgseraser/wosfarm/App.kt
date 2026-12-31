package de.fgseraser.wosfarm

import android.app.Application
import de.fgseraser.wosfarm.bot.Ablage
import de.fgseraser.wosfarm.bot.Konfig
import de.fgseraser.wosfarm.bot.Vision

/** WOS Farm App – von FGSeRaser (https://github.com/FGSeRaser) */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Sprache.init(this)
        Ablage.init(this)
        Konfig.lade()
        Vision.init()
        Texte.lade(this)
    }

    companion object {
        const val AUTOR = "FGSeRaser"
        const val GITHUB = "https://github.com/FGSeRaser"
        const val REPO = "FGSeRaser/WOS-Farm-App"
        const val SPIEL_PAKET = "com.gof.global"
    }
}
