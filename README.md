# ScaleShifter – Kotlin-Android-Projekt

Separates natives Android-Projekt, das die Xamarin-App nicht verändert. In Android Studio dieses Verzeichnis als Projekt öffnen. Zum Bauen werden JDK 17 oder höher, Android SDK 35 und Gradle 8.11.1 (Wrapper enthalten) benötigt:

```bash
./gradlew assembleDebug testDebugUnitTest
```

Das Debug-APK liegt anschließend unter `app/build/outputs/apk/debug/`.

## Enthaltener Funktionsumfang

- 24 Positionen pro Saite, Tonart, Skala, Intervalle, Kapodaster und Links-/Rechtshänderansicht.
- Einzelne oder alle Saiten stimmen; gespeicherte Stimmungen auswählen, hinzufügen und löschen.
- Notenanzeige, Vorzeichen und Einstellungen speichern.
- Einzelton und Anschlagen mit den bisherigen MIDI-Dateien; Mikrofon-Tuner mit Laufzeitberechtigung.
- Die ursprünglichen SQLite-Kataloge und MIDI-Dateien befinden sich in `app/src/main/assets/`. Die Stimmungsdatenbank wird beim ersten Start in den privaten Speicher kopiert.
