# Allrounder-App

Alltags-Assistent. Aktueller Stand: **Version 0.4**, zum Ausprobieren im Alltag mit kleinen, harmlosen Dingen.

## Neu in Version 0.4

- **Ich hänge fest:** großer Knopf oben in der App, Kachel in den Schnelleinstellungen und App-Verknüpfung
  (App-Symbol lange drücken). Bezieht sich auf die zuletzt offene Verabredung der letzten 12 Stunden,
  sonst kommen allgemeine erste Schritte. Antworten wie bei Verabredungen.
- **Läuft gerade:** Eintragen, was von selbst weiterläuft (z. B. Waschmaschine), und wann es fertig ist.
  Dann fragt die App nach: **Erledigt**, **Läuft noch** (neue Nachfrage in 15 Minuten) oder **Nicht jetzt**.
- **APK mit Versionsnummer:** Die Datei heißt jetzt z. B. `allrounder-0.4.9.apk`.

## Neu in Version 0.3

- **Erinnern ohne Reaktion:** Kommt keine Antwort, erinnert die App begrenzt nach
  (Standard 2× alle 10 Minuten, einstellbar von „aus“ bis 3×, Abstand 5 bis 15 Minuten).
  Jede Antwort stoppt das sofort. Weggewischt zählt nicht als Antwort.
  Danach endet die Hilfe still mit dem Status „keine Reaktion (unbekannt)“.

## Neu in Version 0.2

- **Anders** zeigt echte Vorschläge statt Platzhaltern, aus einer festen Liste ohne KI:
  kleiner, hingehen, klarer, angenehmer, bereitlegen. Nach zwei Vorschlägen hört „Anders“ auf.
- **Nicht jetzt** beendet die Hilfe sofort. Danach kommt eine leise, freiwillige Nachfrage:
  „In 1 Std.“, „Heute nicht“ oder „Nicht mehr“. Sie verschwindet nach 30 Minuten von selbst.
- **Fange an** führt nach etwa 30 Minuten zu einer leisen Rückfrage: Geholfen, Teilweise, Nicht geholfen.
  Überspringen ist in Ordnung, keine Antwort zählt als unbekannt.
- Zeitknöpfe für den Alltag: in 30 Minuten, in 1 Stunde, Uhrzeit wählen. Die Testknöpfe bleiben.
- Bilanz der Rückmeldungen in der App.
- Verabredung antippen: Text ändern, Zeit ändern oder löschen (ab 0.2.7).
- Vor der Wecker-Erlaubnis geplante Verabredungen werden automatisch auf exakt umgestellt (ab 0.2.6).

## Was der Durchstich (Version 0.1) geprüft hat

Nur eine Frage: Kommt eine vorab verabredete Benachrichtigung zur geplanten Zeit auf Handy und Uhr an, und wird die Antwort gespeichert?

Ob die Hilfe im Alltag hilft, prüft er nicht.

- Verabredung mit Text und Zeitpunkt (sofort, in 1 oder 5 Minuten, oder Uhrzeit)
- Benachrichtigung mit drei Antworten: **Fange an**, **Anders**, **Nicht jetzt**
- Protokoll: geplant, ausgelöst mit Verzögerung, an das System übergeben, Antwort, weggewischt, verpasst
- Prüfung der Einstellungen: Benachrichtigungen, exakte Wecker, Akku-Optimierung
- Teilen und Löschen des Protokolls

Alle Daten bleiben auf dem Handy. Die App hat keine Internet-Berechtigung.

## Installieren (direkt auf dem Handy)

1. Auf dem Handy die [neueste Version](https://github.com/Fabio2408/Allrounder-App/releases/latest) öffnen
   und unter „Assets“ die Datei `allrounder-<Version>.apk` laden.
2. Die geladene Datei antippen. Beim ersten Mal dem Browser erlauben, unbekannte Apps zu installieren.
3. In der App unter „1. Einstellungen“ alle drei Punkte auf ✓ bringen.

Die Uhr braucht keine eigene App. Android leitet die Benachrichtigungen automatisch weiter.

## Signatur

Wie bei HG6 Puls: Signiert wird mit einem festen Schlüssel aus dem Actions-Secret `ALLROUNDER_KEYSTORE`
(Base64 einer PKCS12-Datei), damit Updates ohne Deinstallation gehen.
Fehlt das Secret, entsteht nur ein Testbau ohne Download.

## Technischer Erfolg heißt

- Die Verabredung ist gespeichert.
- Die Benachrichtigung kommt zur geplanten Zeit (Toleranz vorher festlegen).
- Sie ist auf Handy und Uhr erreichbar.
- Die gewählte Antwort steht im Protokoll, auch wenn sie auf der Uhr getippt wurde.
- Was nicht feststellbar ist, bleibt „unbekannt“.

Ein gelungener Durchlauf ist ein erster Nachweis, kein Beleg für Zuverlässigkeit.
