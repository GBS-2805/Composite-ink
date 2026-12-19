# Emulator setup check — 2026-12-19

Device: `emulator-5554` (AVD `apk`, `sdk_gphone64_x86_64`, Android 15 / API 35,
1080 x 2400, density 420). Package `com.aistudio.inkstudio.mlabkx`.
Emulator PID 28826 (`-avd apk -no-window -no-audio -no-boot-anim
-no-snapshot-save -gpu guest`).

Commands run:

```
cd ink-native
./gradlew assembleDebug --no-daemon                 # BUILD SUCCESSFUL (up to date)
adb -s emulator-5554 install -r ../ink-canvas-fixes-debug.apk
adb -s emulator-5554 shell am force-stop com.aistudio.inkstudio.mlabkx
adb -s emulator-5554 shell am start -W -n com.aistudio.inkstudio.mlabkx/com.example.inkstudio.MainActivity
python3 tools/emulator_check.py --serial emulator-5554 --out-dir proof/emulator-setup-2026-12-19
python3 tools/emulator_check.py --serial emulator-5554 --out-dir proof/emulator-setup-2026-12-19 --only-flow flow_wheel_panels
```

APK md5: `3e889197dfadfa45ec47a0bed32cd24b` (same as `ink-canvas-fixes-debug.apk`).

The latest full run passed all five flows in one run (`ALL PASS`, exit 0). An
earlier full run failed Flow 5 only at the double-tap Select step. That was a
test timing issue: the test tapped Select while the wheel was still turning
after the Pen Tool tap. The flow now double-taps the active orb at the crest
and uses longer uiautomator timeouts (the dump can take 10-16 s while the wheel
animates). After that fix, the `--only-flow flow_wheel_panels` run passed and
then the full five-flow run passed. App code was not changed.

## Results (all real adb taps, swipes, text input)

- PASS drag: block moved x 15 -> 30, y 20 -> 32 (`02-dragged.png`); Undo put it
  back (`03-after-undo.png`).
- PASS selection: ATOMS pill shown clear of the tag chips, above the block
  (`04-selected.png`); tapping it enters ATOMS mode (`05-atoms-mode.png`).
- PASS atom edit: tap on the row icon opened Inspector > Block piece >
  SWAP ICON (`06-icon-inspector.png`); Star applied and the DOM icon changed
  (`07-icon-star-applied.png`).
- PASS text typed: tap on the heading atom opened "Edit block text"
  (`09-text-hud.png`); `adb shell input text " 2"` + Done saved
  `atomEdits` text `"Priority queue 2"` (`10-text-done.png`).
- PASS restart: after force-stop and restart the heading reads
  "Priority queue 2" and the Star icon stays (`11-after-restart.png`).
- PASS AI Sidebar icon atom edit: Heart saved, DOM updated
  (`12` ... `15`).
- PASS ATOMS pill on rotated -45, right-edge and right-fit blocks: on screen,
  clear of chips, tap enters ATOMS mode (`16`, `17`).
- PASS Kits drop is a live HTML node (`beui-button-base`, `blockStyle=None`);
  a real tap edits the Button atom text to "Button 2" in DOM and board
  (`18-drop-kits-button.png`, `19-drop-kits-live.png`,
  `20-drop-kits-button-edited.png`).
- PASS Bench "Drop on board" is a live HTML node (`bencho-heat-word`,
  `blockStyle=None`); live page measured 173.0 dp, no STATIC badge
  (`21-bench-drop-button.png`, `22-bench-dropped-live.png`).
- PASS ASSETS wheel panels open by tapping the orb: Shapes
  (`24-wheel-shapes.png`, "ASSETS / SHAPES"), Kits (`24-wheel-kits.png`,
  "ASSETS / BLOCK KITS"), Images (`24-wheel-images.png`,
  "LIBRARY / ALL MEDIA").
- PASS TOOLS wheel: double-tap Select -> Direct Select
  (`26-wheel-direct-select.png`) and back to Select (`27-wheel-select.png`);
  tap Pen Tool selects it and the wheel snaps (`25-wheel-pen.png`).

## Limits

- Emulator only. No physical phone was attached.
- The active board (`b43293db4d41243d4`) was backed up and restored; only its
  `savedAt` timestamp changed.
- The check writes fixture boards to the active board during the run.
