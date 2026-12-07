package de.allrounder.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Eine vorab verabredete Handlung. Status-Texte landen so auch im Protokoll. */
data class Verabredung(
    val id: Int,
    val text: String,
    val geplantFuer: Long,
    var status: String,
    var alternativen: Int,
    var rueckmeldung: String = "",
    var exakt: Boolean = false,
    var wiederholungen: Int = 0,
    var art: String = Art.VERABREDUNG,
)

/** Verabredung (vorab geplant), Festhängen (spontan angefordert) oder ein laufender Vorgang. */
object Art {
    const val VERABREDUNG = "verabredung"
    const val FESTHAENGEN = "festhaengen"
    const val LAEUFT = "laeuft"
}

object Status {
    const val GEPLANT = "geplant"
    const val AUSGELOEST = "ausgelöst"
    const val FANGE_AN = "Fange an (Absicht)"
    const val ANDERS = "Anders"
    const val NICHT_JETZT = "Nicht jetzt"
    const val HEUTE_NICHT = "heute nicht"
    const val NICHT_MEHR = "nicht mehr verfolgt"
    const val WEGGEWISCHT = "weggewischt"
    const val VERPASST = "unbekannt (verpasst)"
    const val KEINE_REAKTION = "keine Reaktion (unbekannt)"
    const val ERLEDIGT = "erledigt (selbst gemeldet)"

    /** Noch keine Antwort: Hier darf erinnert werden. */
    val OFFEN = setOf(AUSGELOEST, ANDERS, WEGGEWISCHT, VERPASST)
}

object Rueckmeldung {
    const val GEHOLFEN = "geholfen"
    const val TEILWEISE = "teilweise"
    const val NICHT_GEHOLFEN = "nicht geholfen"
}

object Zeit {
    private val format = SimpleDateFormat("dd.MM. HH:mm:ss", Locale.GERMANY)
    private val uhrFormat = SimpleDateFormat("HH:mm", Locale.GERMANY)
    fun text(millis: Long): String = synchronized(format) { format.format(Date(millis)) }
    fun uhr(millis: Long): String = synchronized(uhrFormat) { uhrFormat.format(Date(millis)) }
}

/** Alles bleibt lokal auf dem Handy. Die App hat keine Internet-Berechtigung. */
object Speicher {
    private const val DATEI = "allrounder"
    private const val VERABREDUNGEN = "verabredungen"
    private const val PROTOKOLL = "protokoll"
    private const val NAECHSTE_ID = "naechsteId"
    private const val MAX_EINTRAEGE = 500

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(DATEI, Context.MODE_PRIVATE)

    /** Wiederholen, wenn keine Reaktion kommt: Anzahl und Abstand in Minuten. */
    fun wiederholungAnzahl(ctx: Context): Int = prefs(ctx).getInt("wdhAnzahl", 2)
    fun wiederholungAbstand(ctx: Context): Int = prefs(ctx).getInt("wdhAbstand", 10)
    fun setzeWiederholung(ctx: Context, anzahl: Int, abstand: Int) {
        prefs(ctx).edit().putInt("wdhAnzahl", anzahl).putInt("wdhAbstand", abstand).commit()
    }

    @Synchronized
    fun naechsteId(ctx: Context): Int {
        val id = prefs(ctx).getInt(NAECHSTE_ID, 1)
        prefs(ctx).edit().putInt(NAECHSTE_ID, id + 1).commit()
        return id
    }

    @Synchronized
    fun alle(ctx: Context): MutableList<Verabredung> {
        val arr = JSONArray(prefs(ctx).getString(VERABREDUNGEN, "[]"))
        val liste = mutableListOf<Verabredung>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            liste.add(
                Verabredung(
                    id = o.getInt("id"),
                    text = o.getString("text"),
                    geplantFuer = o.getLong("geplantFuer"),
                    status = o.getString("status"),
                    alternativen = o.optInt("alternativen", 0),
                    rueckmeldung = o.optString("rueckmeldung", ""),
                    exakt = o.optBoolean("exakt", false),
                    wiederholungen = o.optInt("wiederholungen", 0),
                    art = o.optString("art", Art.VERABREDUNG),
                )
            )
        }
        return liste
    }

    @Synchronized
    fun finde(ctx: Context, id: Int): Verabredung? = alle(ctx).firstOrNull { it.id == id }

    @Synchronized
    fun sichern(ctx: Context, v: Verabredung) {
        val liste = alle(ctx)
        val index = liste.indexOfFirst { it.id == v.id }
        if (index >= 0) liste[index] = v else liste.add(v)
        schreiben(ctx, liste)
    }

    @Synchronized
    fun entfernen(ctx: Context, id: Int) {
        schreiben(ctx, alle(ctx).filter { it.id != id })
    }

    @Synchronized
    private fun schreiben(ctx: Context, liste: List<Verabredung>) {
        val arr = JSONArray()
        for (e in liste) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("text", e.text)
                    .put("geplantFuer", e.geplantFuer)
                    .put("status", e.status)
                    .put("alternativen", e.alternativen)
                    .put("rueckmeldung", e.rueckmeldung)
                    .put("exakt", e.exakt)
                    .put("wiederholungen", e.wiederholungen)
                    .put("art", e.art)
            )
        }
        prefs(ctx).edit().putString(VERABREDUNGEN, arr.toString()).commit()
    }

    @Synchronized
    fun log(ctx: Context, id: Int?, ereignis: String) {
        val alt = JSONArray(prefs(ctx).getString(PROTOKOLL, "[]"))
        alt.put(
            JSONObject()
                .put("zeit", System.currentTimeMillis())
                .put("id", id ?: 0)
                .put("ereignis", ereignis)
        )
        val neu = JSONArray()
        val start = maxOf(0, alt.length() - MAX_EINTRAEGE)
        for (i in start until alt.length()) neu.put(alt.get(i))
        prefs(ctx).edit().putString(PROTOKOLL, neu.toString()).commit()
    }

    /** Neueste Einträge zuerst. */
    @Synchronized
    fun protokollText(ctx: Context): String {
        val arr = JSONArray(prefs(ctx).getString(PROTOKOLL, "[]"))
        val zeilen = mutableListOf<String>()
        for (i in arr.length() - 1 downTo 0) {
            val o = arr.getJSONObject(i)
            val id = o.optInt("id", 0)
            val nummer = if (id > 0) "#$id " else ""
            zeilen.add("${Zeit.text(o.getLong("zeit"))}  $nummer${o.getString("ereignis")}")
        }
        return zeilen.joinToString("\n")
    }

    @Synchronized
    fun allesLoeschen(ctx: Context) {
        prefs(ctx).edit().clear().commit()
    }
}
