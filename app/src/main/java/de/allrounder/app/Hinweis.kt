package de.allrounder.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon

/**
 * Benachrichtigungen mit höchstens drei Antworten (mehr zeigt Android nicht).
 * Die Uhr zeigt sie automatisch mit an, wenn das Handy gerade nicht benutzt wird.
 */
object Hinweis {
    const val KANAL = "verabredungen"
    const val KANAL_LEISE = "nachfragen"

    const val FANGE_AN = "de.allrounder.app.FANGE_AN"
    const val ANDERS = "de.allrounder.app.ANDERS"
    const val NICHT_JETZT = "de.allrounder.app.NICHT_JETZT"
    const val WEGGEWISCHT = "de.allrounder.app.WEGGEWISCHT"
    const val SPAETER = "de.allrounder.app.SPAETER"
    const val HEUTE_NICHT = "de.allrounder.app.HEUTE_NICHT"
    const val NICHT_MEHR = "de.allrounder.app.NICHT_MEHR"
    const val GEHOLFEN = "de.allrounder.app.GEHOLFEN"
    const val TEILWEISE = "de.allrounder.app.TEILWEISE"
    const val NICHT_GEHOLFEN = "de.allrounder.app.NICHT_GEHOLFEN"
    const val ERLEDIGT = "de.allrounder.app.ERLEDIGT"
    const val LAEUFT_NOCH = "de.allrounder.app.LAEUFT_NOCH"

    /** Nach so vielen Alternativen hört „Anders“ auf. */
    const val MAX_ALTERNATIVEN = 2

    private const val NACHFRAGE_DAUER = 30 * 60_000L
    private const val RUECKFRAGE_DAUER = 2 * 60 * 60_000L

    /**
     * Feste Vorschläge ohne KI, je eine andere Strategie.
     * %s ist die verabredete erste Handlung.
     */
    private val STRATEGIEN = listOf(
        "Kleiner: Nur 2 Minuten „%s“. Danach darfst du aufhören.",
        "Hingehen: Geh nur zu dem Ort oder Ding für „%s“. Mehr nicht.",
        "Klarer: Schreib in einem Satz auf, was bei „%s“ der erste Handgriff ist.",
        "Angenehmer: Mach Musik an, die du magst, und fang dann mit „%s“ an.",
        "Bereitlegen: Leg nur hin, was du für „%s“ brauchst.",
    )

    /** Erste Hilfe ohne Einrichtung, wenn beim Festhängen keine Aufgabe bekannt ist. */
    private val ALLGEMEIN = listOf(
        "Stell einen Timer auf 2 Minuten und fang nur für diese 2 Minuten an.",
        "Schreib in einem Wort auf, was du eigentlich anfangen wolltest.",
        "Leg das Handy weg und nimm das erste Ding in die Hand, das du dafür brauchst.",
        "Wechsle kurz den Ort, anderes Zimmer oder anderer Stuhl, dann neu ansetzen.",
        "Steh auf und geh einmal durchs Zimmer. Mehr nicht.",
        "Trink ein Glas Wasser, dann entscheide neu.",
    )

    /** Wie ein Eintrag in Texten genannt wird. */
    fun bezeichnung(v: Verabredung): String =
        if (v.text.isEmpty()) "die Hilfe beim Festhängen" else "„${v.text}“"

    /** Hauptbenachrichtigung nutzt die Verabredungs-ID, Nachfragen eigene Bereiche. */
    fun nachfrageId(id: Int) = 100_000 + id
    fun rueckfrageId(id: Int) = 200_000 + id

    /** Eindeutige Request-Codes, getrennt von den Codes aus Version 0.1. */
    fun code(id: Int, nr: Int) = 1_000_000 + id * 20 + nr

    fun vorschlag(v: Verabredung): String = when (v.art) {
        Art.LAEUFT -> "${v.text}: Ist es fertig?"
        Art.FESTHAENGEN ->
            if (v.text.isEmpty()) ALLGEMEIN[(v.id + v.alternativen) % ALLGEMEIN.size]
            else STRATEGIEN[(v.id + v.alternativen) % STRATEGIEN.size].format(v.text)
        else ->
            if (v.alternativen !in 1..MAX_ALTERNATIVEN) v.text
            else STRATEGIEN[(v.id + v.alternativen - 1) % STRATEGIEN.size].format(v.text)
    }

    fun kanalAnlegen(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(KANAL) == null) {
            val kanal = NotificationChannel(KANAL, "Verabredungen", NotificationManager.IMPORTANCE_HIGH)
            kanal.description = "Vorab verabredete Hinweise"
            nm.createNotificationChannel(kanal)
        }
        if (nm.getNotificationChannel(KANAL_LEISE) == null) {
            val leise = NotificationChannel(KANAL_LEISE, "Leise Nachfragen", NotificationManager.IMPORTANCE_LOW)
            leise.description = "Freiwillige Nachfragen ohne Ton, verschwinden von selbst"
            nm.createNotificationChannel(leise)
        }
    }

    fun zeigen(ctx: Context, v: Verabredung, verspaetet: Boolean = false, erinnerung: Int = 0, von: Int = 0) {
        kanalAnlegen(ctx)
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val text = vorschlag(v)
        val grundTitel = when (v.art) {
            Art.LAEUFT -> "Läuft gerade"
            Art.FESTHAENGEN -> "Ich hänge fest"
            else -> "Verabredung"
        }
        val titel = when {
            erinnerung > 0 -> "Erinnerung $erinnerung von $von · $grundTitel"
            verspaetet -> "$grundTitel (verspätet)"
            else -> grundTitel
        }

        val builder = Notification.Builder(ctx, KANAL)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(titel)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(appOeffnen(ctx))
            .setDeleteIntent(aktion(ctx, v.id, WEGGEWISCHT, 4))
        if (v.art == Art.LAEUFT) {
            builder.addAction(knopf(ctx, v.id, ERLEDIGT, "Erledigt", 8))
            builder.addAction(knopf(ctx, v.id, LAEUFT_NOCH, "Läuft noch", 9))
        } else {
            builder.addAction(knopf(ctx, v.id, FANGE_AN, "Fange an", 1))
            if (v.alternativen < MAX_ALTERNATIVEN) {
                builder.addAction(knopf(ctx, v.id, ANDERS, "Anders", 2))
            }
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

    /** Nach „Nicht jetzt“: leise, freiwillig, verschwindet nach 30 Minuten von selbst. */
    fun nichtJetztNachfrage(ctx: Context, v: Verabredung) {
        kanalAnlegen(ctx)
        val builder = Notification.Builder(ctx, KANAL_LEISE)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Hilfe beendet")
            .setContentText("Wenn du magst: Wie geht es mit ${bezeichnung(v)} weiter?")
            .setStyle(Notification.BigTextStyle().bigText("Wenn du magst: Wie geht es mit ${bezeichnung(v)} weiter? Du musst nichts entscheiden."))
            .setAutoCancel(true)
            .setTimeoutAfter(NACHFRAGE_DAUER)
            .addAction(knopf(ctx, v.id, SPAETER, "In 1 Std.", 5))
            .addAction(knopf(ctx, v.id, HEUTE_NICHT, "Heute nicht", 6))
            .addAction(knopf(ctx, v.id, NICHT_MEHR, "Nicht mehr", 7))
        senden(ctx, nachfrageId(v.id), builder)
    }

    /** Nach „Fange an“: leise Rückfrage, überspringbar, verschwindet nach 2 Stunden. */
    fun rueckfrageZeigen(ctx: Context, v: Verabredung) {
        kanalAnlegen(ctx)
        val builder = Notification.Builder(ctx, KANAL_LEISE)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Kurze Rückfrage, freiwillig")
            .setContentText("Hat ${bezeichnung(v)} geholfen?")
            .setStyle(Notification.BigTextStyle().bigText("Hat ${bezeichnung(v)} geholfen? Überspringen ist in Ordnung."))
            .setAutoCancel(true)
            .setTimeoutAfter(RUECKFRAGE_DAUER)
            .addAction(knopf(ctx, v.id, GEHOLFEN, "Geholfen", 11))
            .addAction(knopf(ctx, v.id, TEILWEISE, "Teilweise", 12))
            .addAction(knopf(ctx, v.id, NICHT_GEHOLFEN, "Nicht geholfen", 13))
        senden(ctx, rueckfrageId(v.id), builder)
    }

    fun entfernen(ctx: Context, benachrichtigungsId: Int) {
        ctx.getSystemService(NotificationManager::class.java).cancel(benachrichtigungsId)
    }

    private fun senden(ctx: Context, benachrichtigungsId: Int, builder: Notification.Builder) {
        try {
            ctx.getSystemService(NotificationManager::class.java).notify(benachrichtigungsId, builder.build())
        } catch (e: SecurityException) {
            // Ohne Berechtigung entfällt die freiwillige Nachfrage einfach.
        }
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
        val requestCode = if (nr <= 4) id * 10 + nr else code(id, nr)
        return PendingIntent.getBroadcast(
            ctx, requestCode, intent,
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
