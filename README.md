# MY LIFE AI

**An Android companion with an expressive animated character, natural conversation, personal routines, and a reliable alarm experience.**

## Product principles
- Local-first foundations: alarms and essential personal data stay on-device.
- Explicit consent for microphone, camera, notifications, and floating overlay access.
- A playful, teasing companion that can become attentive when needed.
- Clear separation between offline features and optional online intelligence.
- An emergency exit always remains available; the app never traps the user in an alarm.

## Current milestone
Implemented in the current development branch: an animated touch-reactive companion character, an on-device SQLite notes memory with delete support, and a one-shot exact-alarm flow using Android AlarmManager, a high-priority full-screen notification, a wake challenge, and reboot restoration. Android notification and exact-alarm permissions are user-controlled. This is an early functional milestone, **not yet the finished companion**. The alarm still needs device/OEM testing, and recurring schedules, spoken interaction, and a conversational AI brain are not implemented yet.

## Build
Requirements: JDK 17, Android SDK 35, Gradle 8.13.

```bash
gradle assembleDebug
```

## Roadmap
1. Android foundation and repeatable CI build.
2. Character stage and expressive animation system.
3. Local profile, preferences, and private memory controls.
4. Alarm and reminder engine with Android lifecycle handling.
5. Voice input/output with explicit permissions.
6. Floating companion overlay with a bounded touch area.
7. Conversation engine and optional online provider; assess realistic offline models.
8. Accessibility, battery, privacy, and device compatibility testing.

## Privacy and safety
No background audio recording, covert photography, or always-on camera. Capture and voice features require clear user action and Android permissions. Alarm screens must retain a system-level emergency escape.
