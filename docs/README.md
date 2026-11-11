# FontLab

Offline typography and text-design studio for Android (`app.fontlab`, v1.0.0, minSdk 26, targetSdk 36). No account, no ads, no analytics and **no INTERNET permission**: everything runs on the phone.

## Features (all implemented)
- **Stylish text** – 69 Unicode styles (math alphanumerics, enclosed, decorated, small caps, fun, frames); copy, share, favourite.
- **Fonts** – 19 bundled SIL OFL fonts, live preview text, size/weight/spacing controls, font detail with licence text.
- **Studio / editor** – layered canvas (text, shapes, images), drag / pinch-zoom / rotate, undo-redo, canvas presets and custom size, solid/gradient/transparent background, layer list (reorder, hide, lock, duplicate, delete).
- **Text effects** – gradient fill, shadow, 2 outlines, glow, 3D depth, highlight, emboss, outline-only, curved text, vertical text.
- **Social tools** – per-platform character counters on styled text.
- **Symbols** – 224 searchable symbols, favourites, recents, collection tray.
- **Templates** – 18 ready designs in 8 categories, opened as normal editable designs.
- **Quote maker** (7 styles) and **Logo maker** (4 layouts, transparent PNG).
- **My Designs** – saved as plain JSON files + thumbnail; rename, duplicate, delete.
- **Export** – PNG (optional transparency) or JPEG, 0.5×–3×, saved to Pictures/FontLab or shared.
- Light / Dark / System theme, reduce-motion switch.

## Documents
ARCHITECTURE · DESIGN_SYSTEM · TYPOGRAPHY_ENGINE · UNICODE_SUPPORT · FONT_LICENSES · TEMPLATE_FORMAT · PRIVACY · TEST_REPORT · BUILD_GUIDE · RELEASE_GUIDE (all in this folder).

## Quick build
See BUILD_GUIDE.md. Local sources are in `~/FontLab`; builds run on the `himtenduh` server (`./sync.sh`, `./gw.sh <task>`).
