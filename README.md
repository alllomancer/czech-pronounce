# Výslovnost: Czech pronunciation trainer (Android)

Shows you a Czech word, lets you hear it, listens to you say it, and scores how well a Czech speech recognizer understood you.

## Features

- **Four levels:** single words, minimal pairs, phrases, and tongue twisters. A sound filter (ř, ch/h, soft consonants, long vowels, r/l as vowels, č š ž, stress) narrows practice to one sound.
- **Minimal pairs** (rada/řada, dal/dál, sál/šál…): if the recognizer hears the other word, the app says exactly which sound slipped. "Hear both" plays the pair back to back.
- **Compare:** records you, then plays the native version followed by your recording, to train your ear.
- **Progress:** scores are saved on the phone. The Progress tab shows averages per sound and the words that need work, and words you score low on come up more often.

## How the checking works

- **Listen / Slow** uses Android's built-in text-to-speech with the Czech voice.
- **Say it** sends your audio to Android's speech recognizer set to `cs-CZ` and asks for up to 5 guesses.
  - Your word is the first guess → **Perfect** (score from the recognizer's confidence).
  - Your word is a lower guess → **Good**.
  - A guess matches apart from accents (e.g. `reka` for `řeka`) → **Close**, and the wrong letters turn red.
  - Otherwise the closest guess is compared letter by letter.

This measures *intelligibility* (did a Czech listener understand you?), not phoneme-level accuracy. Off-the-shelf pronunciation scoring services (e.g. Azure Pronunciation Assessment) don't support Czech as of late 2026. Sound-by-sound feedback would need a phoneme-recognition model compared against the expected Czech phonemes, added behind the same `Scoring.assess` interface.

## Phone requirements

- The **Google** app (it provides the speech recognizer), with Czech available: Google app → Settings → Voice → Languages. Without the offline Czech pack, recognition needs internet.
- A Czech TTS voice: Settings → System → Languages → Text-to-speech output → Install voice data → Čeština.

## Build

Open the folder in Android Studio and press Run, or from a terminal (with JDK 17+ and the Android SDK installed; Android Studio's bundled JDK works):

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew installDebug
```

Unit tests for the scoring logic: `./gradlew test`.

### Release APK (for sharing)

```bash
./gradlew assembleRelease
```

The signed APK is at `app/build/outputs/apk/release/app-release.apk` (about 1 MB).

Signing needs `release.keystore` and `keystore.properties` in the project root. They are **not** in git. Keep a backup of both somewhere safe (e.g. a password manager): without them you can't ship updates that install over existing copies. Without `keystore.properties` the release build is produced unsigned.

## Code

- `app/src/main/java/cz/pronounce/Words.kt`: words, minimal pairs, phrases and tongue twisters, grouped by tricky sound, with a tip for each sound.
- `Scoring.kt`: turns recognizer guesses into a score and marks wrong letters.
- `Speech.kt`: wraps `SpeechRecognizer` and `TextToSpeech`.
- `Progress.kt`: saved scores and weak-word picking.
- `Recorder.kt`: record and play back your attempt.
- `Theme.kt`, `MainActivity.kt`: the Compose UI (Practice and Progress tabs).
