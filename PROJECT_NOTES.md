# UPI SoundBox Hindi (GPay + Bank SMS) — Project Context

> **Purpose:** Ultra-simple, ad-free Android UPI Soundbox app designed for the user's father. Announces incoming GPay payments (and Bank Credit SMS as backup) with a Cashbox Bell chime + Indian Hindi (`hi-IN`), Hinglish, or Indian English voice.

## Tech Stack
- **Language:** Native Kotlin (Android)
- **UI:** Jetpack Compose (Material 3) — clean Hero Soundbox Card + collapsible Settings drawer
- **Min SDK:** 26 (Android 8.0) | **Target SDK:** 35 (Android 15)
- **Build:** Gradle Kotlin DSL + GitHub Actions (`.github/workflows/build-apk.yml`)

## Architecture & Key Files
- `app/src/main/AndroidManifest.xml` — Permissions (`BIND_NOTIFICATION_LISTENER_SERVICE`, `RECEIVE_SMS`, `READ_SMS`, `POST_NOTIFICATIONS`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, `WAKE_LOCK`) and service/receiver registrations.
- `app/src/main/java/com/father/upisoundbox/data/PaymentModels.kt` — `PaymentRecord`, `PaymentSource`, `VoiceLanguageMode` (`AUTO`, `HINGLISH`, `ENGLISH`), `VoiceSpeed` (`SLOW`, `NORMAL`, `FAST`), `SoundboxUiState`.
- `app/src/main/java/com/father/upisoundbox/data/PaymentRepository.kt` — `SharedPreferences` persistence for settings, daily total & count, and recent payment history; notifies UI via `StateFlow`.
- `app/src/main/java/com/father/upisoundbox/parser/PaymentParser.kt` — Regex parsers for GPay (`com.google.android.apps.nbu.paisa.user`) and Indian Bank Credit SMS; cleans `@upi` handles and converts `ALL CAPS` names to Title Case.
- `app/src/main/java/com/father/upisoundbox/parser/PaymentDeduplicator.kt` — Prevents double announcement within 45 seconds for the same amount.
- `app/src/main/java/com/father/upisoundbox/voice/CashboxBellPlayer.kt` — Synthesizes and plays a two-tone metallic "Ding-Dong!" bell chime via `AudioTrack` before TTS starts.
- `app/src/main/java/com/father/upisoundbox/voice/HindiVoiceAnnouncer.kt` — Prefers `com.google.android.tts` (`hi-IN`), falls back to Hinglish (`en-IN`) if `hi-IN` is missing, supports `AUTO` / `HINGLISH` / `ENGLISH` modes, speed presets, and max-volume boost.
- `app/src/main/java/com/father/upisoundbox/service/PaymentNotificationListenerService.kt` — Listens to GPay notifications, deduplicates, saves, and speaks.
- `app/src/main/java/com/father/upisoundbox/service/SmsCreditReceiver.kt` — Listens to `SMS_RECEIVED`, parses bank credit SMS when backup is enabled, deduplicates, saves, and speaks.
- `app/src/main/java/com/father/upisoundbox/ui/MainActivity.kt` — Clean Hero Soundbox UI (Logo, ON/OFF, Last Payment + Replay, Today's Total + Speak Total, Recent Payments) with collapsible Settings (English/Hindi UI switch, Bell, Speak Name, PhonePe/Paytm/BHIM toggle, Bank SMS, Max Volume, Voice Language, Speed).

## Voice Format (Amount-First)
- Hindi (`hi-IN`): `"<amount> रुपये प्राप्त हुए"` / `"<amount> रुपये प्राप्त हुए, <sender> से"`
- Hinglish (`en-IN` fallback): `"<amount> rupay prapt huey"` / `"<amount> rupay prapt huey, <sender> say"`
- English (`en-IN`): `"<amount> rupees received"` / `"<amount> rupees received from <sender>"`
