# Plan status

## Phase 0 — clone and map, APK opens — DONE

- **Done:** cloned `Composite-ink` (`23d97eb`) into `ink-native/`; wrote `FILE-MAP.md`; built the debug APK; installed and opened it on an Android 35 emulator.
- **Checked:** `./gradlew assembleDebug` exit 0; `adb install` said `Success`; `MainActivity` is `topResumedActivity`; boot shot at `proof/phase0-boot.png`.
- **Left:** Phase 1 (artboards and scene ownership).
