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
- Beim ersten Tipp auf die Schrittanzeige fragt `PermissionActivity` nach `ACTIVITY_RECOGNITION` und kehrt danach zum Zifferblatt zurück. Bei einem weiteren Tipp kann sie optional Health-Connect-`READ_STEPS` abfragen und öffnet anschließend die native Schrittseite.

## Energie und Lesbarkeit

- Interactive Idle-Modus: etwa 1 Bild/Sekunde, nur bei sichtbaren interaktiven Frames.
- Laufende Stoppuhr: etwa 10 Bilder/Sekunde nur im interaktiven Modus.
- Ambient-Modus: gleicher Sonnenschliff, gleiche Metallzeiger und Anzeigen wie im Aktivmodus, mit zurückgenommenen Farben, ohne Sekundenzeiger und ohne Daueranimation.
- Wear OS Health Services liefert gebündelte Tageswerte. Der direkte Schrittsensor zählt parallel, solange der Renderer läuft, auch bei ausgeschaltetem Display. Schritt-Updates werden im Aktivmodus auf maximal 1 Invalidierung/Sekunde gedrosselt. Im Ambient-Modus lösen Akku- und Schrittänderungen keine eigenen Frames aus.
- Fehlgeschlagene Sensor-Registrierungen werden mit 5 Sekunden Backoff wiederholt.
- Battery- und Sensor-Receiver werden beim Zerstören des Renderers abgemeldet.

## Schritte und native Apps

Wenn die Samsung-Health-Komplikation einen Schrittwert liefert, zeigt Formula diesen Wert an. Als Rückfall verwendet die Watch Face den Tageszähler `STEPS_DAILY` von Wear OS Health Services. Zusätzlich nutzt sie `Sensor.TYPE_STEP_COUNTER` mit persistenter Tages-/Boot-Historie inklusive Boot-ID und `elapsedRealtime`. Wenn Health Connect verfügbar ist und `READ_STEPS` erteilt wurde, werden Tageswerte auch über `StepsRecord.COUNT_TOTAL` für den aktuellen lokalen Tag aggregiert. Ohne vorherigen Sensor-Snapshot wird am ersten Sensorwert eine Baseline gesetzt, statt eine wanduhrbasierte Boot-Zeit zu schätzen. Nach einem Reboot werden Raw-Schritte desselben Tages gezählt; bei jedem Datumswechsel verwendet der Sensor-Fallback eine sichere Null-Baseline, damit keine vorherigen Tages-Schritte ins neue Tageskonto gelangen. Unter den Rückfallquellen zeigt Formula den höchsten verfügbaren Tageswert an. Die Quellen werden nicht addiert, da sie dieselben Schritte enthalten können. Der Wert kann von Samsung Health oder Google Health abweichen. Die native Schrittseite wird über `health://steps` im expliziten Paket `com.samsung.android.wear.shealth` geöffnet; falls diese App oder der Deep-Link nicht verfügbar ist, wird die native App gestartet. Es erscheint kein eigener Übersichtsbildschirm.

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
