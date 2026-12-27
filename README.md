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

## Hinweise zur Migration

- Dieses Projekt verwendet native Android-Views und eine eigene Application-ID (`com.scaleshifter.kotlin`). Es kann neben der Xamarin-App installiert werden, übernimmt deren private Daten und Einstellungen aber nicht automatisch.
- Wie im Xamarin-Code ist die Standardskala Datenbank-ID 8; diese bezeichnet in der mitgelieferten Datenbank „Minor (Harmonic)“, obwohl der ursprüngliche Quellcode sie als Major Pentatonic kommentiert.
- Die Tonhöhenerkennung verwendet eine Differenzfunktion statt der ursprünglichen FFT. Genauigkeit und Mikrofonverhalten müssen noch auf echten Geräten geprüft werden. Der ursprüngliche MIDI-Satz enthält nicht für jede denkbare Oktave/Note eine Datei; fehlende Dateien werden wie bisher übersprungen.
- Die Kotlin-Oberfläche bildet den Funktionsumfang nach, ist aber keine pixelgenaue Kopie der Xamarin-Oberfläche. Ein Update der bestehenden Installation erfordert eine gesonderte Datenmigration sowie passende Application-ID und Signierung.
