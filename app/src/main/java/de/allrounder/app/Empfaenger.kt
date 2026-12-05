package de.allrounder.app

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Der Wecker ist abgelaufen: Verzögerung festhalten, Benachrichtigung zeigen. */
class AlarmEmpfaenger : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra(Planer.EXTRA_ID, -1)
        val v = Speicher.finde(ctx, id)
        if (v == null) {
            Speicher.log(ctx, id, "ausgelöst, aber die Verabredung ist unbekannt")
            return
        }
        val verzoegerung = (System.currentTimeMillis() - v.geplantFuer) / 1000
        v.status = Status.AUSGELOEST
        Speicher.sichern(ctx, v)
        Speicher.log(ctx, id, "ausgelöst, $verzoegerung s nach Plan")
        Hinweis.zeigen(ctx, v)
    }
}

/** Eine Antwort aus der Benachrichtigung, egal ob auf Handy oder Uhr getippt. */
class AktionEmpfaenger : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra(Planer.EXTRA_ID, -1)
        val v = Speicher.finde(ctx, id) ?: return
        when (intent.action) {
            Hinweis.FANGE_AN -> {
                Hinweis.entfernen(ctx, id)
                v.status = Status.FANGE_AN
                Speicher.sichern(ctx, v)
                Speicher.log(ctx, id, "Antwort: Fange an (nur Absicht, kein Beleg)")
            }
            Hinweis.ANDERS -> {
                v.alternativen += 1
                v.status = Status.ANDERS
                Speicher.sichern(ctx, v)
                Speicher.log(ctx, id, "Antwort: Anders, zeige Alternative ${v.alternativen}")
                Hinweis.zeigen(ctx, v)
            }
            Hinweis.NICHT_JETZT -> {
                Hinweis.entfernen(ctx, id)
                v.status = Status.NICHT_JETZT
                Speicher.sichern(ctx, v)
                Speicher.log(ctx, id, "Antwort: Nicht jetzt (Hilfe beendet)")
            }
            Hinweis.WEGGEWISCHT -> {
                if (v.status == Status.AUSGELOEST || v.status == Status.ANDERS || v.status == Status.VERPASST) {
                    v.status = Status.WEGGEWISCHT
                    Speicher.sichern(ctx, v)
                }
                Speicher.log(ctx, id, "weggewischt (zählt nicht als erledigt)")
            }
        }
    }
}

/** Nach Neustart, Update oder neuer Wecker-Erlaubnis offene Verabredungen neu planen. */
class StartEmpfaenger : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val grund = when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> "nach Neustart"
            Intent.ACTION_MY_PACKAGE_REPLACED -> "nach App-Update"
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> "nach geänderter Wecker-Erlaubnis"
            else -> return
        }
        val jetzt = System.currentTimeMillis()
        for (v in Speicher.alle(ctx)) {
            if (v.status != Status.GEPLANT) continue
            if (v.geplantFuer > jetzt) {
                Planer.planen(ctx, v, "neu geplant $grund")
            } else {
                v.status = Status.VERPASST
                Speicher.sichern(ctx, v)
                Speicher.log(ctx, v.id, "verpasst ($grund), wird jetzt verspätet gezeigt")
                Hinweis.zeigen(ctx, v, verspaetet = true)
            }
        }
    }
}
