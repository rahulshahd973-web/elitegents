# Elitegents

Offline-first personal AI agent Android application built with Kotlin, Jetpack Compose, Material 3 Expressive, Room, DataStore, WorkManager, AccessibilityService, NotificationListenerService, ForegroundService, Floating Overlay, and MediaPipe Tasks GenAI on-device LLM inference.

## Key Features
- **Multiple customizable agents** (name, role, personality, system prompt, capabilities, accent color, icon) persisted in Room.
- **On-device AI engine** supporting user-imported MediaPipe `.task` / `.bin` models via `LlmInference`, paired with an immediate zero-dependency offline deterministic planner & tool router.
- **Real Android tool execution**: open installed apps, read/dismiss notifications, inspect/click/type via Accessibility, create alarms & calendar events, manage local workspace files, search contacts, modify brightness (`WRITE_SETTINGS`), open system settings panels, clipboard, and live battery/storage/time status.
- **Safety & lifecycle controls**: `ConfirmationGate` risk checks with in-app approval dialog, per-agent start/pause/resume/stop, and global **Emergency Stop All**.
- **Permission onboarding & dashboard**: inspects all runtime, special access, and background permissions (Granted / Denied / Unavailable) with step-by-step instructions and direct Android settings links.
- **Material 3 Expressive UI**: dynamic colors, 4 custom palettes, 3 typography modes, light/dark/system themes, rounded cards, and pill controls.

## Build & Sign Release APK
Once Maven access (`dl.google.com`, `repo.maven.apache.org`, `services.gradle.org`) is enabled, or when opened in Android Studio:

```bash
# Run unit tests
gradle testDebugUnitTest

# Build release APK
gradle assembleRelease
```

To sign with your own release keystore, create `keystore.properties` in the project root:
```properties
storeFile=/path/to/your-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```
(If absent, `assembleRelease` falls back to debug signing for immediate local install testing.)

Output APK:
`app/build/outputs/apk/release/app-release.apk`

## Google Drive Target
Target folder verified via `gdrive`: **Kotlin apks** (`1Bzu41ueqJdTIYspjPf2qQOksD7PZHBHY`).
