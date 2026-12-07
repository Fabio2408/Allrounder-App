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
 * Version 0.3: Verabredungen für den Alltag, mit begrenzter Erinnerung ohne Reaktion.
 * In einem guten Moment festlegen, wann welche erste Handlung kommt.
 */
class MainActivity : Activity() {

    private lateinit var einstellungen: TextView
    private lateinit var eingabe: EditText
    private lateinit var liste: LinearLayout
    private lateinit var bilanz: TextView
    private lateinit var protokoll: TextView
    private lateinit var wiederholungKnopf: Button
    private var abstand = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Hinweis.kanalAnlegen(this)

        abstand = (16 * resources.displayMetrics.density).toInt()
        val inhalt = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(abstand, abstand, abstand, abstand)
        }

        inhalt.addView(text("Allrounder · Version 0.3", 22f, fett = true))
        inhalt.addView(
            text(
                "Leg in einem guten Moment fest, wann du womit anfangen willst. " +
                    "Zur Zeit kommt ein Hinweis mit „Fange an“, „Anders“ und „Nicht jetzt“. " +
                    "Nur für kleine Dinge ausprobieren, die du selbst wählst.",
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
        wiederholungKnopf = knopf("") { wiederholungWaehlen() }
        inhalt.addView(wiederholungKnopf)
        inhalt.addView(
            text(
                "Samsung zusätzlich: Einstellungen › Akku › Hintergrundnutzungslimits › Nie schlafende Apps › Allrounder. " +
                    "Uhr: In der Galaxy-Wearable-App unter Benachrichtigungen prüfen, ob Allrounder eingeschaltet ist.",
                13f
            )
        )

        inhalt.addView(ueberschrift("2. Verabredung", abstand))
        eingabe = EditText(this).apply {
            hint = "Erste Handlung, z. B. Wäschekorb ins Bad tragen"
        }
        inhalt.addView(eingabe)
        inhalt.addView(knopf("In 30 Minuten") { neu(System.currentTimeMillis() + 30 * 60_000L) })
        inhalt.addView(knopf("In 1 Stunde") { neu(System.currentTimeMillis() + 60 * 60_000L) })
        inhalt.addView(knopf("Uhrzeit wählen") { uhrzeitWaehlen() })
        inhalt.addView(knopf("Test: sofort zeigen") { neu(System.currentTimeMillis(), sofort = true) })
        inhalt.addView(knopf("Test: in 1 Minute") { neu(System.currentTimeMillis() + 60_000L) })
        inhalt.addView(ueberschrift("Deine Verabredungen", abstand))
        inhalt.addView(text("Antippen, um Text oder Zeit zu ändern oder zu löschen.", 13f))
        liste = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        inhalt.addView(liste)

        inhalt.addView(ueberschrift("Rückmeldungen", abstand))
        bilanz = text("", 14f)
        inhalt.addView(bilanz)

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
        Planer.ungenaueNachziehen(this)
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
            Planer.wiederholungNaechste(this, v)
        } else {
            Planer.planen(this, v)
            val hinweis = if (v.exakt) {
                "Geplant für ${Zeit.text(zeitpunkt)}"
            } else {
                "Nur ungenau geplant: Exakte Wecker sind nicht erlaubt (siehe 1. Einstellungen)"
            }
            Toast.makeText(this, hinweis, Toast.LENGTH_LONG).show()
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
        wiederholungKnopf.text = "Erinnern ohne Reaktion: " + wiederholungText(
            Speicher.wiederholungAnzahl(this), Speicher.wiederholungAbstand(this)
        )

        val alle = Speicher.alle(this)
        val verabredungen = alle.sortedByDescending { it.geplantFuer }.take(15)
        liste.removeAllViews()
        if (verabredungen.isEmpty()) {
            liste.addView(text("Noch keine Verabredung.", 14f))
        }
        for (v in verabredungen) {
            val rueck = if (v.rueckmeldung.isEmpty()) "" else "  · ${v.rueckmeldung}"
            val zeile = text("${Zeit.text(v.geplantFuer)}  ${v.status}$rueck\n${v.text}  ›", 15f).apply {
                setPadding(0, abstand / 2, 0, abstand / 2)
                setBackgroundResource(android.R.drawable.list_selector_background)
                setOnClickListener { bearbeiten(v) }
            }
            liste.addView(zeile)
        }
        fun anzahl(wert: String) = alle.count { it.rueckmeldung == wert }
        val ohne = alle.count { it.status == Status.FANGE_AN && it.rueckmeldung.isEmpty() }
        bilanz.text = "Geholfen: ${anzahl(Rueckmeldung.GEHOLFEN)} · Teilweise: ${anzahl(Rueckmeldung.TEILWEISE)} · " +
            "Nicht geholfen: ${anzahl(Rueckmeldung.NICHT_GEHOLFEN)}\n" +
            "„Fange an“ ohne Rückmeldung: $ohne (zählt als unbekannt)\n" +
            "Nicht jetzt: ${alle.count { it.status == Status.NICHT_JETZT || it.status == Status.HEUTE_NICHT || it.status == Status.NICHT_MEHR }}\n" +
            "Ohne Reaktion (unbekannt): ${alle.count { it.status == Status.KEINE_REAKTION }}"
        protokoll.text = Speicher.protokollText(this).ifEmpty { "Noch keine Einträge." }
    }

    private fun wiederholungText(anzahl: Int, abstand: Int) = when (anzahl) {
        0 -> "aus"
        1 -> "1× nach $abstand Min."
        else -> "$anzahl× alle $abstand Min."
    }

    private fun wiederholungWaehlen() {
        val varianten = listOf(0 to 10, 1 to 10, 2 to 10, 3 to 10, 2 to 5, 2 to 15)
        val beschriftungen = varianten.map { (anzahl, abstand) ->
            wiederholungText(anzahl, abstand).replaceFirstChar { it.uppercase() } +
                if (anzahl == 2 && abstand == 10) " (Standard)" else ""
        }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Erinnern, wenn keine Reaktion kommt")
            .setItems(beschriftungen) { _, auswahl ->
                val (anzahl, abstand) = varianten[auswahl]
                Speicher.setzeWiederholung(this, anzahl, abstand)
                Speicher.log(this, null, "Einstellung: Erinnern ohne Reaktion ${wiederholungText(anzahl, abstand)}")
                aktualisieren()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun bearbeiten(v: Verabredung) {
        AlertDialog.Builder(this)
            .setTitle(v.text)
            .setItems(arrayOf("Text ändern", "Zeit ändern", "Löschen")) { _, auswahl ->
                when (auswahl) {
                    0 -> textAendern(v)
                    1 -> zeitAendern(v)
                    2 -> eintragLoeschen(v)
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun textAendern(v: Verabredung) {
        val feld = EditText(this).apply {
            setText(v.text)
            setSelection(v.text.length)
        }
        AlertDialog.Builder(this)
            .setTitle("Text ändern")
            .setView(feld)
            .setPositiveButton("Speichern") { _, _ ->
                val neu = feld.text.toString().trim()
                if (neu.isNotEmpty() && neu != v.text) {
                    Speicher.sichern(this, v.copy(text = neu))
                    Speicher.log(this, v.id, "Text geändert: \"${v.text}\" → \"$neu\"")
                    aktualisieren()
                }
            }
            .setNegativeButton("Abbrechen", null)
            .show()
    }

    private fun zeitAendern(v: Verabredung) {
        val bisher = Calendar.getInstance().apply { timeInMillis = v.geplantFuer }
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
                Planer.abbrechen(this, v.id)
                Hinweis.entfernen(this, v.id)
                Hinweis.entfernen(this, Hinweis.nachfrageId(v.id))
                val neu = v.copy(geplantFuer = ziel.timeInMillis, status = Status.GEPLANT, alternativen = 0, wiederholungen = 0)
                Speicher.sichern(this, neu)
                Planer.planen(this, neu, "Zeit geändert, neu geplant")
                Toast.makeText(this, "Neu geplant für ${Zeit.text(neu.geplantFuer)}", Toast.LENGTH_SHORT).show()
                aktualisieren()
            },
            bisher.get(Calendar.HOUR_OF_DAY),
            bisher.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun eintragLoeschen(v: Verabredung) {
        AlertDialog.Builder(this)
            .setMessage("„${v.text}“ löschen?")
            .setPositiveButton("Löschen") { _, _ ->
                Planer.abbrechen(this, v.id)
                Hinweis.entfernen(this, v.id)
                Hinweis.entfernen(this, Hinweis.nachfrageId(v.id))
                Hinweis.entfernen(this, Hinweis.rueckfrageId(v.id))
                Speicher.entfernen(this, v.id)
                Speicher.log(this, v.id, "gelöscht: \"${v.text}\"")
                aktualisieren()
            }
            .setNegativeButton("Abbrechen", null)
            .show()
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
                    Hinweis.entfernen(this, Hinweis.nachfrageId(v.id))
                    Hinweis.entfernen(this, Hinweis.rueckfrageId(v.id))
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
