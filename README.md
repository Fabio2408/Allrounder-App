# Allrounder-App

Alltags-Assistent. Aktueller Stand: **technischer Durchstich**.

## Was der Durchstich prüft

Nur eine Frage: Kommt eine vorab verabredete Benachrichtigung zur geplanten Zeit auf Handy und Uhr an, und wird die Antwort gespeichert?

Ob die Hilfe im Alltag hilft, prüft er nicht.

- Verabredung mit Text und Zeitpunkt (sofort, in 1 oder 5 Minuten, oder Uhrzeit)
- Benachrichtigung mit drei Antworten: **Fange an**, **Anders**, **Nicht jetzt**
- Protokoll: geplant, ausgelöst mit Verzögerung, an das System übergeben, Antwort, weggewischt, verpasst
- Prüfung der Einstellungen: Benachrichtigungen, exakte Wecker, Akku-Optimierung
- Teilen und Löschen des Protokolls

Alle Daten bleiben auf dem Handy. Die App hat keine Internet-Berechtigung.

## Installieren (direkt auf dem Handy)

1. Auf dem Handy die neueste APK laden: [allrounder.apk](https://github.com/Fabio2408/Allrounder-App/releases/latest/download/allrounder.apk)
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
