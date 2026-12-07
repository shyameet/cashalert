# UPI SoundBox Hindi (GPay + Bank SMS) — Project Context

> **Purpose:** Ultra-simple, ad-free Android UPI Soundbox app designed for the user's father. Announces incoming GPay payments (and Bank Credit SMS as backup) in **Indian Hindi (`hi-IN`)**.

## Tech Stack
- **Language:** Native Kotlin (Android)
- **UI:** Jetpack Compose (Material 3) — single-screen, large text, high-contrast Hindi UI
- **Min SDK:** 26 (Android 8.0) | **Target SDK:** 35 (Android 15)
- **Build:** Gradle Kotlin DSL + GitHub Actions (`.github/workflows/build-apk.yml`) for cloud `.apk` builds

## Architecture & Key Files
- `app/src/main/AndroidManifest.xml` — Permissions (`BIND_NOTIFICATION_LISTENER_SERVICE`, `RECEIVE_SMS`, `READ_SMS`, `POST_NOTIFICATIONS`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `WAKE_LOCK`) and service/receiver registrations.
- `app/src/main/java/com/father/upisoundbox/data/PaymentModels.kt` — `PaymentRecord`, `PaymentSource` (`GPAY`, `BANK_SMS`), `ParsedPayment`.
- `app/src/main/java/com/father/upisoundbox/data/PaymentRepository.kt` — `SharedPreferences` persistence for settings (`isSoundboxEnabled`, `isSmsBackupEnabled`, `isMaxVolumeEnabled`), daily total, and recent payment history; notifies UI via `StateFlow`.
- `app/src/main/java/com/father/upisoundbox/parser/PaymentParser.kt` — Regex parsers for:
  - GPay (`com.google.android.apps.nbu.paisa.user`) credit notifications (ignores outgoing payments).
  - Indian Bank Credit SMS messages (ignores debits, OTPs, promos).
- `app/src/main/java/com/father/upisoundbox/parser/PaymentDeduplicator.kt` — Prevents double announcement if GPay notification and Bank SMS arrive within 45 seconds for the same amount.
- `app/src/main/java/com/father/upisoundbox/voice/HindiVoiceAnnouncer.kt` — Singleton `TextToSpeech` manager (`Locale("hi", "IN")` with `en-IN` fallback), audio focus + optional max-volume boost on `STREAM_MUSIC` (works with phone speaker & Bluetooth).
- `app/src/main/java/com/father/upisoundbox/service/PaymentNotificationListenerService.kt` — Listens to GPay notifications, deduplicates, saves, and speaks.
- `app/src/main/java/com/father/upisoundbox/service/SmsCreditReceiver.kt` — Listens to `SMS_RECEIVED`, parses bank credit SMS when backup is enabled, deduplicates, saves, and speaks.
- `app/src/main/java/com/father/upisoundbox/ui/MainActivity.kt` — Senior-friendly single-screen Hindi UI (Big ON/OFF toggle, Today's Total, Test Voice button, missing-permission setup cards, Recent Payments list).

## Voice Format (Hindi)
- With sender: `"<sender> से <amount> रुपये प्राप्त हुए"`
- Without sender: `"<amount> रुपये प्राप्त हुए"`

## Build Status / Notes
- Local PC has Flutter/Node/Python, no JDK/Android SDK in PATH.
- `.github/workflows/build-apk.yml` builds the debug APK automatically on push/manual trigger.
- Unit tests cover `PaymentParserTest` and `PaymentDeduplicatorTest`.
