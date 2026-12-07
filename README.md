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
- A dedicated MY LIFE AI voice playback client now replaces Android TextToSpeech completely. It sends text to a configurable HTTPS voice service using the stable `MYLIFE_COMPANION_V1` voice-profile ID and plays the returned audio directly; it never falls back to the phone's installed TTS voice.
- The dedicated voice service itself is **not deployed/configured yet**. Until `-PmylifeVoiceApiUrl=https://your-service.example/speak` is supplied at build time and a compatible backend is deployed, the app deliberately stays silent rather than speaking with the device voice.
- A small local interaction layer for greetings and a few basic reactions. This is deliberately identified in the app as an early interaction layer, **not** a complete conversational AI brain.
- A user-started floating overlay foundation: after the Android “display over other apps” permission is granted, the full-body character wanders in two dimensions across the display, turns toward its direction of travel, can be dragged by touch, and can be dismissed from the app. Android shows an ongoing system notification while the overlay service is active. This implementation still needs real-device interaction and battery testing.
- The alarm screen now also requests its spoken wake-up line from the same dedicated MY LIFE AI voice profile when the HTTPS voice service is configured.
- Existing local SQLite notes memory and one-shot exact-alarm flow remain in place.

This is a development milestone, **not the final product**. The latest overlay implementation still needs a successful CI build and real-device interaction, permission, battery, and compatibility testing. Speech recognition still uses Android's selected recognition provider and may use its network service.

## Build
Requirements: JDK 17, Android SDK 35, Gradle 8.13. The custom voice endpoint is optional at compile time; configure it with a Gradle property when the backend is available:

```bash
gradle assembleDebug -PmylifeVoiceApiUrl=https://your-service.example/speak
```

The original voice identity is specified in [`voice-service/VOICE_DESIGN.md`](voice-service/VOICE_DESIGN.md). Its real synthesis model and endpoint remain a separate deployment task.

## Dedicated voice-service contract
- Method: `POST` over HTTPS; request header `X-Voice-Profile: MYLIFE_COMPANION_V1`.
- JSON request: `{"text":"...","locale":"fr-FR","voice_profile":"MYLIFE_COMPANION_V1","delivery":"playful_conversational"}`.
- Response: raw playable MP3 or WAV bytes with the matching `Content-Type`; non-2xx responses are treated as voice-service errors.
- Keep provider credentials on the server, never in the APK. The profile must be an original licensed character voice, not a clone of a real person's voice.

## Roadmap
1. Android foundation and repeatable CI build.
2. Expressive character animation and interaction state machine.
3. Voice input/output and natural turn-taking.
4. Local profile, preferences, and private memory controls.
5. Alarm and reminder engine with Android lifecycle handling.
6. Floating companion overlay with a bounded touch area (initial implementation now in place; device validation remains).
7. Conversation engine and optional online provider; assess realistic offline models.
8. Accessibility, battery, privacy, and device compatibility testing.

## Privacy and safety
No background audio recording, covert photography, or always-on camera. Voice features start only after a clear user action and Android permission. Alarm screens must retain a system-level emergency escape.
