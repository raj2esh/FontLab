# Architecture

Single-module Compose app, package `app.fontlab`.

```
text/UnicodeStyles.kt   pure Kotlin: 69 styles, grapheme clusters, emoji / complex-script detection
design/Model.kt         immutable Design + Layer (TextLayer, ShapeLayer, ImageLayer), Background, CanvasPresets,
                        ExportMath, LayerGeometry (hit-test), History (undo/redo)
design/DesignJson.kt    JSON <-> Design (versioned; unknown/damaged layers are skipped and counted)
design/Fonts.kt         FontCatalog (19 fonts) + FontProvider (Typeface cache, variable `wght` via Typeface.Builder)
design/Renderer.kt      DesignRenderer: THE one renderer. Used by the editor preview, thumbnails and export
design/Builders.kt      Palettes, QuoteBuilder, LogoBuilder (produce ordinary Designs)
data/Stores.kt          PrefsStore (DataStore), DesignStore (files), Exporter (PNG/JPEG, gallery, share)
data/Content.kt         TemplateRepository + SymbolLibrary (read from assets)
ui/                     Container (manual DI), AppRoot (tabs + stack router), EditorState, theme, widgets, screens/
```

Key decisions
1. **One renderer.** Preview, thumbnails and exports all call `DesignRenderer.draw`, so what you see is what you export. All geometry is in canvas pixels and scaled at draw time.
2. **Immutable designs + History.** Edits create new `Design` values; typing and slider drags coalesce into one undo step (same key within 900 ms). Gestures use `peek` while dragging and commit one step on release.
3. **Files, not a database.** `filesDir/designs/<id>/{design.json, thumb.png, images/}`. Writes are atomic; a corrupt file is reported, never crashes the list.
4. **Images are copied** into the design folder (≤2048 px); picker URIs are never stored.
5. **Export memory guard.** `ExportMath` clamps output to 36 M pixels (about 144 MB ARGB); the sheet shows "reduced to fit memory" when it applies.
6. No network layer exists. The manifest declares no permissions.
