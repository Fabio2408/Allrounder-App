package de.allrounder.app

import android.content.Context
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/**
 * „Ich hänge fest“: Hilfe ohne vorherige Verabredung.
 * Bezieht sich auf die zuletzt offene Verabredung der letzten 12 Stunden, sonst allgemeine erste Schritte.
 */
object Festhaengen {
    private const val BEZUG_FENSTER = 12 * 60 * 60_000L

    private val BEZUG_STATUS = setOf(
        Status.AUSGELOEST, Status.ANDERS, Status.WEGGEWISCHT, Status.VERPASST,
        Status.FANGE_AN, Status.KEINE_REAKTION, Status.NICHT_JETZT,
    )

    fun starten(ctx: Context) {
        val jetzt = System.currentTimeMillis()
        val bezug = Speicher.alle(ctx)
            .filter { it.art == Art.VERABREDUNG && it.status in BEZUG_STATUS }
            .filter { jetzt - it.geplantFuer in 0..BEZUG_FENSTER }
            .maxByOrNull { it.geplantFuer }

        val v = Verabredung(
            id = Speicher.naechsteId(ctx),
            text = bezug?.text ?: "",
            geplantFuer = jetzt,
            status = Status.AUSGELOEST,
            alternativen = 0,
            art = Art.FESTHAENGEN,
        )
        Speicher.sichern(ctx, v)
        val woher = if (bezug != null) "bezogen auf #${bezug.id} „${bezug.text}“" else "allgemein"
        Speicher.log(ctx, v.id, "Ich hänge fest ($woher)")
        Hinweis.zeigen(ctx, v)
        Planer.wiederholungNaechste(ctx, v)
    }
}

/** Kachel in den Schnelleinstellungen: ein Wisch, ein Tipp, auch vom Sperrbildschirm. */
class FesthaengenKachel : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = "Ich hänge fest"
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        Festhaengen.starten(this)
    }
}
