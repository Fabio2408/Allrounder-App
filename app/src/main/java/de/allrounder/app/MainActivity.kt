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
import android.view.WindowInsets
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

/**
 * Version 0.4: Verabredungen, „Ich hänge fest“ und „Läuft gerade“, mit begrenzter Erinnerung ohne Reaktion.
 * In einem guten Moment festlegen, wann welche erste Handlung kommt.
 */
class MainActivity : Activity() {

    companion object {
        const val AKTION_FESTHAENGEN = "de.allrounder.app.FESTHAENGEN"
        const val AKTION_LAEUFT = "de.allrounder.app.LAEUFT_GERADE"
    }

    private lateinit var einstellungen: TextView
    private lateinit var eingabe: EditText
    private lateinit var liste: LinearLayout
    private lateinit var bilanz: TextView
    private lateinit var protokoll: TextView
    private lateinit var wiederholungKnopf: Button
    private lateinit var warnung: TextView
    private lateinit var laeuftEingabe: EditText
    private var abstand = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Hinweis.kanalAnlegen(this)

        abstand = (16 * resources.displayMetrics.density).toInt()
        val inhalt = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(abstand, abstand, abstand, abstand)
        }

        inhalt.addView(text("Allrounder · Version 0.4", 22f, fett = true))
        warnung = text("", 14f).apply { setTextColor(0xFFC62828.toInt()) }
        inhalt.addView(warnung)

        // Ich hänge fest: ganz oben, ein Tipp
        inhalt.addView(knopf("Ich hänge fest") { festhaengen() }.apply {
            textSize = 20f
            setPadding(abstand, abstand, abstand, abstand)
        })
        inhalt.addView(
            text(
                "Geht auch ohne App: Kachel „Ich hänge fest“ in den Schnelleinstellungen hinzufügen " +
                    "oder das App-Symbol lange drücken.",
                13f
            )
        )

        // Verabredung
        inhalt.addView(ueberschrift("Verabredung", abstand))
        inhalt.addView(text("In einem guten Moment festlegen, wann du womit anfangen willst.", 13f))
        eingabe = EditText(this).apply {
            hint = "Erste Handlung, z. B. Wäschekorb ins Bad tragen"
        }
        inhalt.addView(eingabe)
        inhalt.addView(knopf("In 30 Minuten") { neu(System.currentTimeMillis() + 30 * 60_000L) })
        inhalt.addView(knopf("In 1 Stunde") { neu(System.currentTimeMillis() + 60 * 60_000L) })
        inhalt.addView(knopf("Uhrzeit wählen") { uhrzeitWaehlen { neu(it) } })
        inhalt.addView(knopf("Test: sofort zeigen") { neu(System.currentTimeMillis(), sofort = true) })
        inhalt.addView(knopf("Test: in 1 Minute") { neu(System.currentTimeMillis() + 60_000L) })

        // Läuft gerade
        inhalt.addView(ueberschrift("Läuft gerade", abstand))
        inhalt.addView(text("Etwas angefangen, das von selbst weiterläuft? Die App fragt nach, ob es fertig ist.", 13f))
        laeuftEingabe = EditText(this).apply {
            hint = "Was läuft? z. B. Waschmaschine"
        }
        inhalt.addView(laeuftEingabe)
        inhalt.addView(knopf("Fertig in 30 Minuten") { laeuftStarten(System.currentTimeMillis() + 30 * 60_000L) })
        inhalt.addView(knopf("Fertig in 1 Stunde") { laeuftStarten(System.currentTimeMillis() + 60 * 60_000L) })
        inhalt.addView(knopf("Fertig in 2 Stunden") { laeuftStarten(System.currentTimeMillis() + 120 * 60_000L) })
        inhalt.addView(knopf("Ende wählen") { uhrzeitWaehlen { laeuftStarten(it) } })

        // Einträge
        inhalt.addView(ueberschrift("Deine Einträge", abstand))
        inhalt.addView(text("Antippen, um Text oder Zeit zu ändern oder zu löschen.", 13f))
        liste = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        inhalt.addView(liste)

        inhalt.addView(ueberschrift("Rückmeldungen", abstand))
        bilanz = text("", 14f)
        inhalt.addView(bilanz)

        // Einstellungen
        inhalt.addView(ueberschrift("Einstellungen", abstand))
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

        // Protokoll
        inhalt.addView(ueberschrift("Protokoll", abstand))
        inhalt.addView(knopf("Aktualisieren") { aktualisieren() })
        inhalt.addView(knopf("Protokoll teilen") { teilen() })
        inhalt.addView(knopf("Alle Daten löschen") { loeschenFragen() })
        protokoll = text("", 12f).apply {
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        inhalt.addView(protokoll)

        val rahmen = ScrollView(this).apply { addView(inhalt) }
        // Android 15+ zeichnet bis an den Rand: Abstand für Statusleiste, Kamera-Aussparung,
        // Navigationsleiste und Tastatur selbst einhalten, sonst ist oben und unten etwas verdeckt.
        rahmen.setOnApplyWindowInsetsListener { v, insets ->
            val r = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout() or WindowInsets.Type.ime()
            )
            v.setPadding(r.left, r.top, r.right, r.bottom)
            WindowInsets.CONSUMED
        }
        setContentView(rahmen)
        if (savedInstanceState == null) verknuepfungAusfuehren(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        verknuepfungAusfuehren(intent)
    }

    /** App-Verknüpfungen (App-Symbol lange drücken). */
    private fun verknuepfungAusfuehren(intent: Intent?) {
        when (intent?.action) {
            AKTION_FESTHAENGEN -> festhaengen()
            AKTION_LAEUFT -> laeuftEingabe.requestFocus()
        }
    }

    private fun festhaengen() {
        Festhaengen.starten(this)
        Toast.makeText(this, "Hilfe kommt als Benachrichtigung", Toast.LENGTH_SHORT).show()
        aktualisieren()
    }

    private fun laeuftStarten(ende: Long) {
        val was = laeuftEingabe.text.toString().trim()
        if (was.isEmpty()) {
            Toast.makeText(this, "Bitte kurz eintragen, was läuft", Toast.LENGTH_SHORT).show()
            laeuftEingabe.requestFocus()
            return
        }
        val v = Verabredung(
            id = Speicher.naechsteId(this),
            text = was,
            geplantFuer = ende,
            status = Status.GEPLANT,
            alternativen = 0,
            art = Art.LAEUFT,
        )
        Speicher.sichern(this, v)
        Speicher.log(this, v.id, "Läuft gerade: „$was“")
        Planer.planen(this, v, "Nachfrage geplant")
        laeuftEingabe.setText("")
        Toast.makeText(this, "Ich frage um ${Zeit.uhr(ende)} nach", Toast.LENGTH_LONG).show()
        aktualisieren()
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
                "Nur ungenau geplant: Exakte Wecker sind nicht erlaubt (siehe Einstellungen)"
            }
            Toast.makeText(this, hinweis, Toast.LENGTH_LONG).show()
        }
        aktualisieren()
    }

    private fun uhrzeitWaehlen(gewaehlt: (Long) -> Unit) {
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
                gewaehlt(ziel.timeInMillis)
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
        val pruefungen = listOf(
            "Benachrichtigungen erlaubt" to nm.areNotificationsEnabled(),
            "Exakte Wecker erlaubt" to am.canScheduleExactAlarms(),
            "Von Akku-Optimierung ausgenommen" to pm.isIgnoringBatteryOptimizations(packageName),
        )
        einstellungen.text = pruefungen.joinToString("\n") { (name, ok) -> zeile(name, ok) }
        warnung.text = if (pruefungen.all { it.second }) "" else "⚠ Einstellungen unvollständig, siehe unten unter „Einstellungen“."
        wiederholungKnopf.text = "Erinnern ohne Reaktion: " + wiederholungText(
            Speicher.wiederholungAnzahl(this), Speicher.wiederholungAbstand(this)
        )

        val alle = Speicher.alle(this)
        val verabredungen = alle.sortedByDescending { it.geplantFuer }.take(15)
        liste.removeAllViews()
        if (verabredungen.isEmpty()) {
            liste.addView(text("Noch keine Einträge.", 14f))
        }
        for (v in verabredungen) {
            val rueck = if (v.rueckmeldung.isEmpty()) "" else "  · ${v.rueckmeldung}"
            val art = when (v.art) {
                Art.LAEUFT -> "Läuft"
                Art.FESTHAENGEN -> "Festhängen"
                else -> "Verabredung"
            }
            val zustand = if (v.art == Art.LAEUFT && v.status == Status.GEPLANT) {
                "läuft, Nachfrage um ${Zeit.uhr(v.geplantFuer)}"
            } else {
                v.status
            }
            val inhaltText = v.text.ifEmpty { "(allgemein)" }
            val zeile = text("${Zeit.text(v.geplantFuer)} · $art · $zustand$rueck\n$inhaltText  ›", 15f).apply {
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
            "Ohne Reaktion (unbekannt): ${alle.count { it.status == Status.KEINE_REAKTION }}\n" +
            "Ich hänge fest genutzt: ${alle.count { it.art == Art.FESTHAENGEN }} · " +
            "Läuft gerade erledigt: ${alle.count { it.art == Art.LAEUFT && it.status == Status.ERLEDIGT }}"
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
