package de.allrounder.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Planer {
    const val EXTRA_ID = "de.allrounder.app.ID"
    const val RUECKFRAGE = "de.allrounder.app.RUECKFRAGE"
    private const val UNGENAU_FENSTER = 10 * 60_000L
    const val RUECKFRAGE_NACH = 30 * 60_000L

    fun planen(ctx: Context, v: Verabredung, grund: String = "geplant") {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = weckerIntent(ctx, v.id)
        if (am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, v.geplantFuer, pi)
            v.exakt = true
            Speicher.log(ctx, v.id, "$grund (exakt) für ${Zeit.text(v.geplantFuer)}")
        } else {
            am.setWindow(AlarmManager.RTC_WAKEUP, v.geplantFuer, UNGENAU_FENSTER, pi)
            v.exakt = false
            Speicher.log(
                ctx, v.id,
                "$grund (ungenau, bis 10 Min. später, weil exakte Wecker nicht erlaubt sind) für ${Zeit.text(v.geplantFuer)}"
            )
        }
        Speicher.sichern(ctx, v)
    }

    /** Ungenau geplante Verabredungen auf exakt umstellen, sobald die Erlaubnis da ist. */
    fun ungenaueNachziehen(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        if (!am.canScheduleExactAlarms()) return
        val jetzt = System.currentTimeMillis()
        for (v in Speicher.alle(ctx)) {
            if (v.status == Status.GEPLANT && !v.exakt && v.geplantFuer > jetzt) {
                planen(ctx, v, "neu geplant, jetzt mit exaktem Wecker")
            }
        }
    }

    /** Freiwillige Rückfrage „Hat es geholfen?“. Darf ungenau kommen. */
    fun rueckfragePlanen(ctx: Context, v: Verabredung) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val zeitpunkt = System.currentTimeMillis() + RUECKFRAGE_NACH
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, zeitpunkt, rueckfrageIntent(ctx, v.id))
        Speicher.log(ctx, v.id, "Rückfrage für etwa ${Zeit.text(zeitpunkt)} vorgemerkt")
    }

    fun abbrechen(ctx: Context, id: Int) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(weckerIntent(ctx, id))
        am.cancel(rueckfrageIntent(ctx, id))
    }

    private fun weckerIntent(ctx: Context, id: Int): PendingIntent {
        val intent = Intent(ctx, AlarmEmpfaenger::class.java).putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            ctx, id * 10, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun rueckfrageIntent(ctx: Context, id: Int): PendingIntent {
        val intent = Intent(ctx, AlarmEmpfaenger::class.java)
            .setAction(RUECKFRAGE)
            .putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            ctx, Hinweis.code(id, 10), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
