# Cmaster OCR — Instant Local Screen Subtitle Translator (Android)

**Cmaster v2.0.0** is a pure **100% local / on-device Screen OCR** subtitle translator for Android 10+. All audio/microphone/cloud/API-key code has been removed.

## Why It's Better
- **Zero microphone permission** (no green mic pill!)
- **Never pauses YouTube, Bilibili, dramas, or games** (zero Audio Focus theft!)
- **Zero API keys, 100% free forever**
- **Blazing fast (~50–120 ms total on-device)** using **Google ML Kit Text Recognition** (bundled!) + **ML Kit On-Device Translation**
- **Reads exact Hanzi** — zero homophone guessing, unaffected by background music/SFX
- **Auto-ignores tiny pinyin / furigana** above Chinese/Japanese subtitles

## Features
- **Interactive drag-to-select subtitle box** saved separately for **Portrait** and **Landscape** (fullscreen!)
- **Text-aware 64×16 changed-pixel % diff** — catches even 2-character swaps instantly while skipping unchanged frames
- **Dashed cyan OCR box indicator** (toggleable, hidden in Tap-through mode)
- **Floating dual-subtitle overlay** over any app with drag-anywhere, width cycle, display mode cycle (`Both` / `Orig` / `Trans`), **Tap-through** (`FLAG_NOT_TOUCHABLE`), and live **`ms` timing badge**
- **5 bundled offline OCR scripts:** Chinese (Simplified & Traditional), Japanese, Korean, Hindi/Devanagari, English/Latin
- **57 offline translation target languages** (one-time ~30 MB pack download per language)
- **Full appearance customization** with pinned live preview footer (colors, alignment, font, size, max lines, opacity, auto-clear, capture speed, sensitivity)
- **OCR History** with timestamps, latency, and one-tap **Copy All**

## Build APK
Push to GitHub → **Actions → Build Cmaster Android APK** builds `app-debug.apk` automatically via `.github/workflows/build-apk.yml` (JDK 17, Gradle 8.10.2, Android SDK 35).
