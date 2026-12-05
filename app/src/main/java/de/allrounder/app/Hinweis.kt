package de.allrounder.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon

/**
 * Die Benachrichtigung mit höchstens drei Antworten.
 * Die Uhr zeigt sie automatisch mit an (Weiterleitung durch das System).
 */
object Hinweis {
    const val KANAL = "verabredungen"
    const val FANGE_AN = "de.allrounder.app.FANGE_AN"
    const val ANDERS = "de.allrounder.app.ANDERS"
    const val NICHT_JETZT = "de.allrounder.app.NICHT_JETZT"
    const val WEGGEWISCHT = "de.allrounder.app.WEGGEWISCHT"

    /** Platzhalter für den Durchstich. Echte Vorschläge kommen später. */
    val ALTERNATIVEN = listOf(
        "Platzhalter-Alternative 1",
        "Platzhalter-Alternative 2",
    )

    fun kanalAnlegen(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(KANAL) == null) {
            val kanal = NotificationChannel(KANAL, "Verabredungen", NotificationManager.IMPORTANCE_HIGH)
            kanal.description = "Vorab verabredete Hinweise"
            nm.createNotificationChannel(kanal)
        }
    }

    fun zeigen(ctx: Context, v: Verabredung, verspaetet: Boolean = false) {
        kanalAnlegen(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val text = if (v.alternativen in 1..ALTERNATIVEN.size) ALTERNATIVEN[v.alternativen - 1] else v.text
        val titel = if (verspaetet) "Verabredung (verspätet)" else "Verabredung"

        val builder = Notification.Builder(ctx, KANAL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(titel)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(appOeffnen(ctx))
            .setDeleteIntent(aktion(ctx, v.id, WEGGEWISCHT, 4))
            .addAction(knopf(ctx, v.id, FANGE_AN, "Fange an", 1))
        if (v.alternativen < ALTERNATIVEN.size) {
            builder.addAction(knopf(ctx, v.id, ANDERS, "Anders", 2))
        }
        builder.addAction(knopf(ctx, v.id, NICHT_JETZT, "Nicht jetzt", 3))

        val kanal = nm.getNotificationChannel(KANAL)
        val erlaubt = nm.areNotificationsEnabled() &&
            (kanal == null || kanal.importance != NotificationManager.IMPORTANCE_NONE)
        try {
            nm.notify(v.id, builder.build())
            if (erlaubt) {
                Speicher.log(ctx, v.id, "an das System übergeben: \"$text\" (ob sie gesehen wurde, ist unbekannt)")
            } else {
                Speicher.log(ctx, v.id, "nicht angezeigt: Benachrichtigungen sind ausgeschaltet")
            }
        } catch (e: SecurityException) {
            Speicher.log(ctx, v.id, "nicht angezeigt: keine Berechtigung für Benachrichtigungen")
        }
    }

    fun entfernen(ctx: Context, id: Int) {
        ctx.getSystemService(NotificationManager::class.java).cancel(id)
    }

    private fun knopf(ctx: Context, id: Int, was: String, beschriftung: String, nr: Int): Notification.Action =
        Notification.Action.Builder(
            Icon.createWithResource(ctx, android.R.drawable.ic_popup_reminder),
            beschriftung,
            aktion(ctx, id, was, nr)
        ).build()

    private fun aktion(ctx: Context, id: Int, was: String, nr: Int): PendingIntent {
        val intent = Intent(ctx, AktionEmpfaenger::class.java)
            .setAction(was)
            .putExtra(Planer.EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            ctx, id * 10 + nr, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun appOeffnen(ctx: Context): PendingIntent {
        val intent = Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(
            ctx, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}
