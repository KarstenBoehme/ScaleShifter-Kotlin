# ScaleShifter – Kotlin Android Project

This is a standalone native Android project that does not modify the Xamarin app. Open this directory as a project in Android Studio. JDK 17 or newer, Android SDK 35, and Gradle 8.11.1 (included via the wrapper) are required:

```bash
./gradlew assembleDebug testDebugUnitTest
```

The debug APK will then be available at `app/build/outputs/apk/debug/`.

## Included Features

- 24 frets per string, key, scale, intervals, capo, and left-/right-handed views.
- Pinch horizontally to show between 4 and 14 frets; swiping snaps fret by fret.
- Tune individual or all strings using the expandable controls fixed beside the
  scrolling fretboard; select, add, and delete saved tunings.
- Save note display, accidentals, and settings.
- Play individual notes and strumming patterns with the existing MIDI files; microphone tuner with runtime permission.
- Press and hold a note on the fretboard to select a chord. Its tones are highlighted; other tones are dimmed according to the "Note display" setting. The chord button exits the view. Supported chords include major, minor, major 7, 7th, minor 7, diminished, diminished 7, half-diminished 7, and augmented.
- The original SQLite catalogs and MIDI files are located in `app/src/main/assets/`. The tuning database is copied to private storage on the first launch.
