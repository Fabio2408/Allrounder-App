package de.allrounder.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Planer {
    const val EXTRA_ID = "de.allrounder.app.ID"
    private const val UNGENAU_FENSTER = 10 * 60_000L

    fun planen(ctx: Context, v: Verabredung, grund: String = "geplant") {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = weckerIntent(ctx, v.id)
        if (am.canScheduleExactAlarms()) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, v.geplantFuer, pi)
            Speicher.log(ctx, v.id, "$grund (exakt) für ${Zeit.text(v.geplantFuer)}")
        } else {
            am.setWindow(AlarmManager.RTC_WAKEUP, v.geplantFuer, UNGENAU_FENSTER, pi)
            Speicher.log(
                ctx, v.id,
                "$grund (ungenau, bis 10 Min. später, weil exakte Wecker nicht erlaubt sind) für ${Zeit.text(v.geplantFuer)}"
            )
        }
    }

    fun abbrechen(ctx: Context, id: Int) {
        ctx.getSystemService(AlarmManager::class.java).cancel(weckerIntent(ctx, id))
    }

    private fun weckerIntent(ctx: Context, id: Int): PendingIntent {
        val intent = Intent(ctx, AlarmEmpfaenger::class.java).putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            ctx, id * 10, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
