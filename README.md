# MY LIFE AI

**An Android companion with an expressive animated character, voice interaction, private memory, and a playful personality.**

## Product principles
- Local-first foundations: alarms and essential personal data stay on-device.
- Explicit consent for microphone, camera, notifications, and floating overlay access.
- A playful, teasing companion that can become attentive when needed.
- Clear separation between offline features and optional online intelligence.
- An emergency exit always remains available; the app never traps the user in an alarm.

## Current development milestone
The first companion upgrade now includes:
- A full-body Compose-drawn mascot (head, torso, arms, hands, legs, feet, side fins and antenna) with independent limb motion, floating/breathing, blinking, gaze changes, gestures, and expressions for idle, curious, happy, talking, sleepy, and surprised states. The earlier spherical mascot has been discarded.
- Explicit voice input through Android speech recognition. The microphone permission is requested only when the user taps **Listen**; there is no always-on recording.
- Spoken responses through Android TextToSpeech using the French locale. Actual voice availability and offline support depend on the speech engine and voice data installed on the phone.
- A small local interaction layer for greetings and a few basic reactions. This is deliberately identified in the app as an early interaction layer, **not** a complete conversational AI brain.
- Existing local SQLite notes memory and one-shot exact-alarm flow remain in place.

This is a development milestone, **not the final product**. The voice loop, animation, alarm behavior, and permissions still need a successful CI build and real-device testing. The current speech recognizer may use an online service depending on the Android provider configuration.

## Build
Requirements: JDK 17, Android SDK 35, Gradle 8.13.

```bash
gradle assembleDebug
```

## Roadmap
1. Android foundation and repeatable CI build.
2. Expressive character animation and interaction state machine.
3. Voice input/output and natural turn-taking.
4. Local profile, preferences, and private memory controls.
5. Alarm and reminder engine with Android lifecycle handling.
6. Floating companion overlay with a bounded touch area.
7. Conversation engine and optional online provider; assess realistic offline models.
8. Accessibility, battery, privacy, and device compatibility testing.

## Privacy and safety
No background audio recording, covert photography, or always-on camera. Voice features start only after a clear user action and Android permission. Alarm screens must retain a system-level emergency escape.
