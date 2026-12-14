# Four smaller gaps — proof

Device: Pixel 7 emulator, Android 15 (API 35), 1080×2400, app `com.aistudio.inkstudio.mlabkx`.
Build: `./gradlew assembleDebug testDebugUnitTest` — exit 0, 55 tests, 0 failures, 0 errors.
All shots are from the installed debug APK, driven by `adb`.

Web source read first:

- `src/ink/services/styleStore.ts` stores named `DesignTokens` in localStorage and replaces a set with the same name.
- `src/ink/services/wheelSettings.ts` stores `WheelPalette = 'goo' | 'heat'`; Settings exposes both wheel cards.
- `src/ink/services/htmlExport.ts` captures live DOM markup and computed CSS, then downloads HTML, CSS and a ZIP.
- `src/ink/services/fileImport.ts` uses `pdfjs-dist` for PDF, accepts AI only when it is PDF-compatible, and uses `ag-psd` for PSD layers.

## Saved style sets

`StyleSetStore` keeps named sets in `files/style-sets.json`. A set holds the current board tokens and, when a component block is selected, that block's real `BlockStyle`. Apply uses the block style on the selected block; with no block style target it applies the tokens.

| Shot or file | What it shows |
|---|---|
| `05-style-set-saved.png` | `SAVED STYLE SETS · 1 SETS`, `Button blueprint`, `Block + board tokens`, Apply and Delete. The set was saved from the `Button` component block. |
| `06-style-set-applied.png` | Apply pressed on the second block (`Tabs`). The announcement reads `Applied Button blueprint to Tabs`. |
| `07-style-set-applied-canvas.png` | The second block on the canvas after the apply. It now renders the saved Button style. |
| `style-sets.json` | The on-device set: `Button blueprint`, block style title `Button`, accent `#4F46E5`, board tokens `Obsidian Cream`. |
| `evidence.txt` | Device read: both `Button` and `Tabs` carry `style.title=Button` and `accent=#4F46E5`. |
| `board-state.json` | The real saved board after the apply. |

## Wheel palette

`AppSettingsStore` keeps `{ "wheelPalette": "GOO" }` in `files/app-settings.json`. Settings has Goo (pink/violet) and Thermal (orange/blue) cards. Both corner wheels read the same state. Thermal stays the default, so earlier phases are unchanged.

| Shot or file | What it shows |
|---|---|
| `01-wheel-thermal.png` | Start state: the orange/blue Thermal wheel. |
| `04-settings-goo.png` | Settings with `WHEEL PALETTE THERMAL`, the Goo card selected and the wheel description. |
| `02-wheel-goo.png` | The canvas corner wheels after choosing Goo: pink/violet glow and crest. |
| `03-wheel-goo-after-restart.png` | After a force-stop and relaunch, the wheel is still Goo. |
| `app-settings.json` | The on-device setting: `{"wheelPalette":"GOO"}`. |

## Block HTML and CSS

The native exporter has no DOM. It writes a real standalone HTML5 card from the selected block's `BlockStyle` and Catalogue record, with the same CSS embedded in the HTML and in a separate CSS file. It does not claim to be the web's live-DOM capture.

| Shot or file | What it shows |
|---|---|
| `09-html-opened.png` | `ml-button.html` opened in the in-app WebView: real card with `BEUI · NAVIGATION`, title, body, accent and CTA. |
| `10-css-opened.png` | `ml-button.css` opened in the CSS viewer: real variables, `html/body`, `.ml-block`, `.ml-title` rules and `#4F46E5`. |
| `11-html-share.png` | The export writes and shares `ml-button.html` and `ml-button.css`. |
| `ml-button.html`, `ml-button.css` | The actual files pulled from the app cache. HTML is 2109 bytes; CSS is 1604 bytes. |
| `evidence.txt` | File sizes and the selected block's real style values. |

## PDF, AI and PSD import

PDF and PDF-compatible AI use the platform `PdfRenderer`. Page 1 is rendered at up to 1400 px and becomes a flat `NodeType.IMAGE` layer. The original pages are not converted into editable vectors. AI without a `%PDF-` header is rejected. PSD is rejected because Android has no built-in PSD layer decoder; the message tells the user to export a PNG composite. No PSD content is faked.

| Shot or file | What it shows |
|---|---|
| `15-import-tab.png` | Import has a real `Choose PDF, AI or PSD` picker and the limits in plain text. |
| `12-pdf-imported.png` | PDF picked from Downloads: `Imported PDF page 1 of 1 as a flat image`; the green page is on the canvas. |
| `13-ai-imported.png` | PDF-compatible AI picked: `Imported AI page 1 of 1 as a flat image`. |
| `14-psd-rejected.png` | PSD picked: `Android has no built-in PSD layer decoder. Export a PNG composite from Photoshop and import that instead.` No layer was added. |
| `fixtures/document-import.pdf`, `.ai`, `.psd` | The real picker fixtures. The AI file is a PDF-compatible AI file. |
| `board-state.json` | The saved board has `PDF page 1` and `AI page 1` image layers. |

## Checks

- `BlockHtmlExporterTest` checks real colours, title, body, embedded CSS, escaped HTML and the safe file base.
- `StyleSetStoreTest` checks style-set round-trip, invalid JSON and app-settings wheel round-trip.
- `assembleDebug testDebugUnitTest` passes with 55 tests.
- The app stayed up through every flow above; no fatal exception was logged during the gap work.
- Phase 0–8 data and proof files were not edited. The existing wheel default stays Thermal and the existing Export formats stay in place.
