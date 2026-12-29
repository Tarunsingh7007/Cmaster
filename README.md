# Cmaster — Real-Time Voice Translator & Live Captions

**Cmaster** is a native Android 10+ (Kotlin + Jetpack Compose) real-time voice translator and floating live subtitles app built for videos, YouTube, live streams, lectures, mobile games, and face-to-face conversations.

## Features

- **Phone Audio & Microphone Modes**
  - **Phone audio:** Uses Android 10+ `MediaProjection` + `AudioPlaybackCaptureConfiguration` to capture internal app playback (YouTube, courses, streams, games) with no screen video recorded.
    - *Free no-key mode:* Runs **Acoustic Free** mode via Android `SpeechRecognizer` (picks up device speaker output).
    - *Direct internal audio (no echo, works with headphones):* Paste a free-tier **Gemini API key** (Gemini 2.0 Flash transcribes + translates in one call) or an **OpenAI API key** (Whisper) in *Subtitle Settings*.
  - **Microphone:** Continuous streaming recognition with partial word-by-word captions, automatic pause-based speaker-turn colors, and optional offline speech pack hint.
- **50+ Speech Languages & 70+ Target Languages**
  - Includes **Auto Detect**, English, Spanish, Portuguese, French, German, Italian, Arabic, Persian, Turkish, Russian, Ukrainian, Polish, Dutch, Hindi, Bengali, Urdu, Tamil, Telugu, Marathi, Kannada, Indonesian, Malay, Filipino, Vietnamese, Thai, Chinese (Simplified & Traditional), Japanese, Korean, Hebrew, Greek, Czech, Swedish, Romanian, Hungarian, Danish, Finnish, Norwegian, Slovak, Bulgarian, Croatian, Serbian, Bosnian, Slovenian, Macedonian, Belarusian, Lithuanian, Latvian, Estonian, Catalan, and more.
- **Floating Subtitles Over Any App (`SYSTEM_ALERT_WINDOW`)**
  - Stays on top of video players, browsers, and games with drag-anywhere positioning and persistent coordinates.
  - **Tap-through mode (`FLAG_NOT_TOUCHABLE`)** lets touches pass straight through to the app underneath. Unlock anytime from the persistent notification action or inside Cmaster.
  - Quick overlay controls: Display mode cycle (`Both` / `Orig` / `Trans`), width cycle, lock touch, and stop.
- **Full Subtitle Customization (Live Preview Footer)**
  - **Display Mode:** `Both` (dual subtitles), `Original` (live captions only), or `Translation`.
  - **Layout:** `Blocks` or `By phrase`.
  - **Show who is speaking:** Distinct color per speaker turn.
  - **Speak Translations:** Built-in `TextToSpeech` with adjustable speech rate and pitch.
  - **Appearance:** 7 original/translation color swatches, `Left` / `Center` alignment, font selector (`System`, `Sans Serif`, `Serif`, `Monospace`), font size (`12–34 px`), max lines (`1–6`), background opacity (`0–100%`), and auto-clear timer.
- **Free Cloud & Optional BYOK AI Engines**
  - Free no-key translation via Google GTX with automatic MyMemory fallback + LRU caching.
  - Optional **Gemini 2.0 Flash**, **OpenAI GPT-4o mini**, or **DeepL** API keys for studio-quality "Advanced Translator" phrasing.
- **Transcript History**
  - Review captured lines with timestamps and speaker IDs and copy the full transcript with one tap.

## Project Structure

```
Cmaster/
├── .github/workflows/build-apk.yml        # GitHub Actions CI APK builder (JDK 17, Gradle 8.10.2, SDK 35)
├── build.gradle.kts / settings.gradle.kts
└── app/src/main/
    ├── AndroidManifest.xml
    ├── res/                               # Adaptive CM launcher icons, notification icon, theme, strings
    └── java/com/cmaster/livesubtitles/
        ├── CmasterApp.kt
        ├── MainActivity.kt                # Permissions, MediaProjection consent, Compose host
        ├── data/
        │   ├── Models.kt
        │   ├── Languages.kt               # 54 STT + 75 translation languages
        │   └── SettingsRepository.kt      # SharedPreferences StateFlow + live SessionBus
        ├── engine/
        │   ├── TranslationEngine.kt       # Free GTX/MyMemory + Gemini + OpenAI + DeepL
        │   ├── CloudSttEngine.kt          # Gemini Audio & OpenAI Whisper for Phone Audio
        │   ├── AudioChunkEncoder.kt       # VAD + 16kHz PCM16 → WAV encoder
        │   ├── MicRecognizerManager.kt    # Continuous streaming SpeechRecognizer
        │   └── TtsSpeaker.kt              # Speak Translations TTS
        ├── service/
        │   ├── LiveSubtitleService.kt     # Foreground service (mediaProjection | microphone)
        │   └── OverlayManager.kt          # Draggable, tap-through WindowManager subtitle overlay
        └── ui/
            ├── theme/Theme.kt
            ├── MainScreen.kt              # Glowing START/STOP orb, toggles, live box, language bar
            ├── SubtitleSettingsSheet.kt   # Complete settings sheet + pinned live preview bar
            ├── LanguagePickerSheet.kt     # Searchable native-script language grid
            └── PlansAndInfoDialogs.kt     # Info, TTS, Plans, Account, Support, Transcript History
```

## How to Build the APK

### Option 1: GitHub Actions (No Android Studio Needed)
1. Push this `Cmaster/` folder to a new GitHub repository.
2. Open the **Actions** tab — **Build Cmaster Android APK** runs automatically on push (or trigger manually with **Run workflow**).
3. Download the **Cmaster-APK** artifact (`app-debug.apk`) and install it on any Android 10+ device.

### Option 2: Android Studio
1. Open `C:\Users\lenovo\.gemini\antigravity\scratch\Cmaster` in Android Studio (Koala or newer).
2. Let Gradle sync (SDK Platform 35, Build Tools 35.0.0, JDK 17).
3. Click **Run** or **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

## Notes & Android Limitations
- An internet connection is required for cloud translation (and Gemini/Whisper internal audio capture).
- Android protects certain audio streams from `AudioPlaybackCapture` (phone/VoIP calls and some DRM-protected video apps).
- Requires **Android 10 (API 29) or later**.
- Privacy Policy / Terms reference links in Support point to `https://live-subtitles.com/privacy` and `https://live-subtitles.com/terms`.
