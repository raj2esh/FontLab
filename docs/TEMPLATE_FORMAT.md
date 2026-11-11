# Template and design file format

Templates (`assets/templates/*.json`, indexed by `index.json`) and saved designs (`design.json`) use the same versioned JSON.

```json
{ "version": 1, "id": "quote_minimal", "name": "Minimal quote", "w": 1080, "h": 1080,
  "background": { "type": "solid", "color": -659482 },           // or {"type":"linear","gradient":{...}} / {"type":"transparent"}
  "layers": [
    { "type": "text", "id": "l1", "text": "...", "font": "playfair_display", "weight": 600, "size": 76, "color": -15265265,
      "x": 540, "y": 500, "align": "CENTER", "ls": 0, "line": 1.25, "rot": 0, "opacity": 1, "box": 0 },
    { "type": "shape", "kind": "RECT", "w": 120, "h": 6, "x": 540, "y": 740, "fill": -45683 }
  ] }
```
- Colours are signed ARGB ints. Sizes and positions are canvas pixels. Layers are listed back to front.
- Optional text keys: `gradient`, `shadow`, `outline`, `outline2`, `glow{c,r}`, `highlight`, `curve`, `vertical`, `depth{c,n,dx,dy}`, `outlineOnly`, `emboss`, `visible`, `locked`.
- **Missing optional keys must default to 0/false.** (Regression: `JSONObject.optDouble(key)` without a default returns NaN and silently hid text; covered by `ModelTest`.)
- Unknown or broken layers are skipped and reported (`LoadResult.skippedLayers`); invalid files never crash the app.
- `tools/gen_assets.py` regenerates the 18 templates and the symbol list (8 categories, 224 symbols).
