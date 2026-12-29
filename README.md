# TAG Heuer F1 – Galaxy Watch 6 Watch Face

Native Wear-OS-Watch-Face für die Galaxy Watch 6 (Kotlin, AndroidX `WatchFaceService`).

## Funktionen

- Analoges TAG-Heuer-Formula-1-Design mit großem Sekundenzeiger und offenem rundem Gegengewicht.
- Oben Stoppuhr im Format `MM:SS.hh`:
  - Einzeltipp: starten / pausieren.
  - Doppeltipp innerhalb von 300 ms: zurücksetzen und pausieren.
  - Zustand bleibt über Service-Neustarts erhalten. Nach einem Reboot wird die Stoppuhr pausiert, statt die Reboot-Zeit mit einer veränderbaren Wanduhr zu schätzen.
- Unten Live-Akkustatus von 0–100 % mit Akkusymbol und Lade-Ring.
- Links Schritte mit Tagesziel (Standard: 10.000). Der Ring zeigt den aktuellen Ziel-Rundgang; nach 100 % beginnt die nächste Runde mit einer anderen Farbe.
- Tipp auf Schritte öffnet die native Samsung-Health-Schrittseite über `health://steps` im expliziten Paket `com.samsung.android.wear.shealth` (Fallback: Start der nativen App). Es gibt keine eigens programmierte Schrittübersicht.
- Tipp auf das Datum öffnet native Kalender-Apps in den expliziten Paketen `com.google.android.calendar` oder `com.sec.android.app.calendar`. Es gibt keine eigens programmierte Kalenderübersicht.
- `PermissionActivity` fragt bei Bedarf nacheinander Health-Connect-`READ_STEPS` und `ACTIVITY_RECOGNITION` über die Activity-Result-API ab; nach der Erlaubnis wird die native Schrittseite geöffnet.

## Energie und Lesbarkeit

- Interactive Idle-Modus: etwa 1 Bild/Sekunde, nur bei sichtbaren interaktiven Frames.
- Laufende Stoppuhr: etwa 10 Bilder/Sekunde nur im interaktiven Modus.
- Ambient-Modus: monochrom, ohne Sekundenzeiger und ohne Daueranimation.
- Schritt-Updates werden auf maximal 1 Invalidierung/Sekunde gedrosselt; Akku-/Schritt-Invalidierungen werden im Ambient-Modus unterdrückt.
- Fehlgeschlagene Sensor-Registrierungen werden mit 5 Sekunden Backoff wiederholt.
- Battery- und Sensor-Receiver werden beim Zerstören des Renderers registriert bzw. abgemeldet.

## Schritte und native Apps

Die Watch Face verwendet `Sensor.TYPE_STEP_COUNTER` mit persistenter Tages-/Boot-Historie inklusive Boot-ID und `elapsedRealtime`. Wenn Health Connect verfügbar ist und `READ_STEPS` erteilt wurde, werden Tageswerte stattdessen über `StepsRecord.COUNT_TOTAL` für den aktuellen lokalen Tag aggregiert. Ohne vorherigen Sensor-Snapshot wird am ersten Sensorwert eine Baseline gesetzt, statt eine wanduhrbasierte Boot-Zeit zu schätzen. Nach einem Reboot werden Raw-Schritte desselben Tages gezählt; bei jedem Datumswechsel verwendet der Sensor-Fallback eine sichere Null-Baseline, damit keine vorherigen Tages-Schritte ins neue Tageskonto gelangen. Der Hardware-Zähler kann von Samsung Health oder Google Health abweichen. Die native Schrittseite wird über `health://steps` im expliziten Paket `com.samsung.android.wear.shealth` geöffnet; falls diese App oder der Deep-Link nicht verfügbar ist, wird die native App gestartet. Es erscheint kein eigener Übersichtsbildschirm.

## Build und Verifikation

Voraussetzungen: JDK 17, Android SDK 35, Gradle Wrapper.

```bash
./gradlew testDebugUnitTest assembleDebug assembleRelease lintDebug
```

Verifiziert:

- Unit-Tests für Stoppuhr, Doppelklick, Touch-Zonen, Schrittziel, Reboot/Tageswechsel und Akku.
- Robolectric-Renderings für interaktiven und Ambient-Modus.
- `assembleDebug` und `assembleRelease` erfolgreich.
- `lintDebug`: 0 Fehler; Warnungen nur für Abhängigkeitsupdates und bewusst verwendete native APIs (`WatchFaceService`, `FLAG_ACTIVITY_NEW_TASK`).

## Installation

Signiertes Debug-APK:

`app/build/outputs/apk/debug/app-debug.apk`

Auf der Galaxy Watch 6 Entwickleroptionen/ADB aktivieren und installieren:

```bash
adb install -r app-debug.apk
```

Anschließend die Watch Face in den Watch-Einstellungen auswählen. Für die Schrittanzeige wird beim ersten Tipp auf Schritte die Systemberechtigung `ACTIVITY_RECOGNITION` abgefragt.

Hinweis: Während der Entwicklung war kein physisches Watch-Gerät verbunden. Die finale Abnahme auf der Galaxy Watch 6 (Inszenierung, native App-Intents, Sensor- und Touch-Verhalten) muss daher auf dem Gerät erfolgen.
