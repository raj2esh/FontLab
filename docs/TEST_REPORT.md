# Test report (2026-11-09)

Verification levels: **device-verified** = run on a real phone; **tested** = automated test passes; **implemented** = code exists, not exercised.
Only one physical device was available: vivo V2312, Android 15.

## Automated
| Suite | Where | Result |
|---|---|---|
| `UnicodeStylesTest` (15) | JVM | pass |
| `ModelTest` (9): JSON round trip, NaN regression, all 18 templates parse, History, ExportMath, LayerGeometry, layer ops, canvas clamp | JVM | pass |
| `EngineInstrumentedTest` (14): all 19 fonts load, variable weight, renderer pixels, scale consistency, PNG alpha, JPEG flatten, export size, effects/curved text, Unicode+Hindi, store save/reopen/duplicate/rename/delete, corrupt file, all templates render, symbols, **share URI readable through FileProvider**, **image import copies + scales to ≤2048 px** | vivo | pass |
| `EditorUiTest` (11) Compose UI-flow tests on the real `EditorScreen` with synthesized touch: **pinch-out, pinch-in, two-finger rotate**, drag + undo/redo, tap-to-deselect, typing = one undo step, Add panel (text, shape), effect chips, layer hide/lock, export sheet (JPEG quality, size labels), unsaved-changes dialog | vivo | pass |
Total on device: **25/25**. JVM: **24/24**.

## Manual, on the vivo
- Screens reviewed visually: Home, Fonts, Font detail, Templates, Stylish, Social, Symbols, Quote maker, Logo maker, Editor, Export sheet, My Designs, About (dark); Home, Templates, My Designs, Editor in Light.
- **Photo picker import**: picked a known test image through the system photo picker; the image was placed with the right aspect ratio and its four corner colours matched the source gradient.
- **PNG export**: 1200×1200 RGBA, 94 % transparent pixels (decoded).
- **JPEG export**: Save to gallery produced a valid 1080×1080 JPEG, 3 colour components, no alpha (parsed SOF header).
- **Share**: the system chooser opens with the exported image attached ("Sharing image"). Nothing was sent to anyone; the receiving side of a share was not exercised.
- Saving a design shows it in My Designs with its thumbnail.
- Signed release APK installed and run (templates, font detail) under R8.

## Bugs found by this testing (all fixed)
1. Template/quote text invisible (`optDouble` NaN) → defaults + regression tests.
2. Navigation bar overlapped bottom content on secondary screens.
3. System bars unreadable / forced dark → follow theme.
4. Nav labels and buttons too wide / wrapping.
5. **Light theme: editor tool panel was hard-coded dark so labels and fields were nearly invisible**; symbol tiles/borders also used dark-only colours → theme colours.
6. **A two-finger pinch/rotate that began outside the selected layer deselected it** (found by `pinchInShrinks…`) → selection is kept unless the touch ends as a plain tap on empty canvas.
7. Poppins / Poppins Bold were listed as Latin only (and "Devanagari*"); font inspection showed both include Devanagari → metadata corrected.
8. My Designs grid touched its title; the overflow icon was invisible on light thumbnails.

## Still NOT verified
- Any device other than the vivo, any Android version other than 15, tablets/landscape. (Android 8–9 "save as" fallback is implemented but untested.)
- The receiving side of share (what other apps do with the file) and the photo picker's behaviour on other OEM pickers.
- Real finger pinch/rotate feel on glass: the gestures were verified with synthesized multi-touch events (Compose test + code path), not by hand.
- TalkBack / accessibility audit; low-memory behaviour on large 3× exports.
- Pixel-level screenshot (golden) tests do not exist; visual review was manual.
