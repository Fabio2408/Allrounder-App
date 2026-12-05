package de.allrounder.app

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.app.AlertDialog
import android.app.NotificationManager
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

/**
 * Durchstich: Prüft nur, ob eine verabredete Benachrichtigung auf Handy und Uhr ankommt
 * und ob die Antwort gespeichert wird. Ob die Hilfe hilft, prüft er nicht.
 */
class MainActivity : Activity() {

    private lateinit var einstellungen: TextView
    private lateinit var eingabe: EditText
    private lateinit var liste: TextView
    private lateinit var protokoll: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Hinweis.kanalAnlegen(this)

        val abstand = (16 * resources.displayMetrics.density).toInt()
        val inhalt = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(abstand, abstand, abstand, abstand)
        }

        inhalt.addView(text("Allrounder – Durchstich", 22f, fett = true))
        inhalt.addView(
            text(
                "Prüft nur: Kommt eine verabredete Benachrichtigung auf Handy und Uhr an, " +
                    "und wird die Antwort gespeichert? Ob die Hilfe hilft, prüft er nicht.",
                14f
            )
        )

        inhalt.addView(ueberschrift("1. Einstellungen", abstand))
        einstellungen = text("", 15f)
        inhalt.addView(einstellungen)
        inhalt.addView(knopf("Benachrichtigungen erlauben") {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        })
        inhalt.addView(knopf("Exakte Wecker erlauben") {
            oeffne(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
        })
        inhalt.addView(knopf("Akku-Optimierung: App ausnehmen") {
            oeffne(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        })
        inhalt.addView(
            text(
                "Samsung zusätzlich: Einstellungen › Akku › Hintergrundnutzungslimits › Nie schlafende Apps › Allrounder. " +
                    "Uhr: In der Galaxy-Wearable-App unter Benachrichtigungen prüfen, ob Allrounder eingeschaltet ist.",
                13f
            )
        )

        inhalt.addView(ueberschrift("2. Verabredung", abstand))
        eingabe = EditText(this).apply {
            setText("Testnachricht 1")
            hint = "Erste Handlung"
        }
        inhalt.addView(eingabe)
        inhalt.addView(knopf("Jetzt sofort zeigen") { neu(System.currentTimeMillis(), sofort = true) })
        inhalt.addView(knopf("In 1 Minute") { neu(System.currentTimeMillis() + 60_000L) })
        inhalt.addView(knopf("In 5 Minuten") { neu(System.currentTimeMillis() + 5 * 60_000L) })
        inhalt.addView(knopf("Uhrzeit wählen") { uhrzeitWaehlen() })
        liste = text("", 14f)
        inhalt.addView(liste)

        inhalt.addView(ueberschrift("3. Protokoll", abstand))
        inhalt.addView(knopf("Aktualisieren") { aktualisieren() })
        inhalt.addView(knopf("Protokoll teilen") { teilen() })
        inhalt.addView(knopf("Alle Daten löschen") { loeschenFragen() })
        protokoll = text("", 12f).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        inhalt.addView(protokoll)

        setContentView(ScrollView(this).apply { addView(inhalt) })
    }

    override fun onResume() {
        super.onResume()
        aktualisieren()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        aktualisieren()
    }

    private fun neu(zeitpunkt: Long, sofort: Boolean = false) {
        val text = eingabe.text.toString().trim().ifEmpty { "Testnachricht" }
        val v = Verabredung(
            id = Speicher.naechsteId(this),
            text = text,
            geplantFuer = zeitpunkt,
            status = Status.GEPLANT,
            alternativen = 0,
        )
        Speicher.sichern(this, v)
        if (sofort) {
            v.status = Status.AUSGELOEST
            Speicher.sichern(this, v)
            Speicher.log(this, v.id, "sofort gezeigt (Test ohne Wecker)")
            Hinweis.zeigen(this, v)
        } else {
            Planer.planen(this, v)
            Toast.makeText(this, "Geplant für ${Zeit.text(zeitpunkt)}", Toast.LENGTH_SHORT).show()
        }
        aktualisieren()
    }

    private fun uhrzeitWaehlen() {
        val jetzt = Calendar.getInstance()
        TimePickerDialog(
            this,
            { _, stunde, minute ->
                val ziel = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, stunde)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
                }
                neu(ziel.timeInMillis)
            },
            jetzt.get(Calendar.HOUR_OF_DAY),
            jetzt.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun aktualisieren() {
        val nm = getSystemService(NotificationManager::class.java)
        val am = getSystemService(AlarmManager::class.java)
        val pm = getSystemService(PowerManager::class.java)
        einstellungen.text = listOf(
            zeile("Benachrichtigungen erlaubt", nm.areNotificationsEnabled()),
            zeile("Exakte Wecker erlaubt", am.canScheduleExactAlarms()),
            zeile("Von Akku-Optimierung ausgenommen", pm.isIgnoringBatteryOptimizations(packageName)),
        ).joinToString("\n")

        val verabredungen = Speicher.alle(this).sortedByDescending { it.geplantFuer }.take(10)
        liste.text = if (verabredungen.isEmpty()) {
            "Noch keine Verabredung."
        } else {
            verabredungen.joinToString("\n") { "#${it.id}  ${Zeit.text(it.geplantFuer)}  ${it.status}  · ${it.text}" }
        }
        protokoll.text = Speicher.protokollText(this).ifEmpty { "Noch keine Einträge." }
    }

    private fun teilen() {
        val senden = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, "Allrounder-Protokoll")
            .putExtra(Intent.EXTRA_TEXT, Speicher.protokollText(this))
        startActivity(Intent.createChooser(senden, "Protokoll teilen"))
    }

    private fun loeschenFragen() {
        AlertDialog.Builder(this)
            .setMessage("Alle Verabredungen und das Protokoll löschen?")
            .setPositiveButton("Löschen") { _, _ ->
                for (v in Speicher.alle(this)) {
                    Planer.abbrechen(this, v.id)
                    Hinweis.entfernen(this, v.id)
                }
                Speicher.allesLoeschen(this)
                aktualisieren()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun oeffne(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    private fun zeile(name: String, ok: Boolean) = (if (ok) "✓ " else "✗ ") + name

    private fun text(inhalt: String, groesse: Float, fett: Boolean = false) = TextView(this).apply {
        text = inhalt
        textSize = groesse
        if (fett) setTypeface(typeface, Typeface.BOLD)
    }

    private fun ueberschrift(inhalt: String, abstand: Int) = text(inhalt, 18f, fett = true).apply {
        setPadding(0, abstand, 0, abstand / 2)
    }

    private fun knopf(beschriftung: String, aktion: () -> Unit) = Button(this).apply {
        text = beschriftung
        isAllCaps = false
        setOnClickListener { aktion() }
    }
}
