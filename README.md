# Stride

**Stride** is an offline-first native Android (Jetpack Compose) personal productivity and activity command center combining Strava-style proof-verified logging with an RPG progression system and a persona-driven AI character narrator.

## Architecture & Offline Design

- **Local Persistence**: All tasks, proof hashes, daily logs, badges, widget layouts, and character monologue packs are stored locally on-device using **Room Database** and **DataStore Preferences**.
- **Backup & Restore**: Export or import a full JSON backup anytime from **Profile → Data Backup & Settings**.
- **One-Time AI Character Pack**: Uses **Firebase AI Logic** (`gemini-3.8-flash` with App Check) to generate a complete 160+ line character pack from your persona prompt, then runs 100% offline afterward. Includes local template fallbacks when offline.
- **Proof Verification**: Completing a task requires `actualDuration >= 80%` of planned time plus a fresh camera photo or Photo Picker screenshot, compressed locally to `<= 800px` and checked against prior 64-bit average perceptual hashes (`aHash`) to prevent duplicate submissions.
- **Chess.com-Style In-App Widgets & PNG Share Cards**: Widgets live in-app (resizable `Small`/`Wide`/`Large`, reorderable, and pinnable to Home) and can be exported as high-DPI PNG share cards via the Android Share Sheet.

## Testing & Installing

1. Build & run unit tests locally:
   ```bash
   gradle :app:testDebugUnitTest
   gradle :app:assembleDebug
   ```
2. Install the generated debug APK (`app/build/outputs/apk/debug/app-debug.apk`) on an Android 7.0+ (API 24+) device or emulator.
3. On first launch, Stride loads a seeded 5-task / 5-day streak demo state so all bars, charts, and widgets are immediately testable. Tap **Customize Persona** or **Clear Demo Data** anytime.
