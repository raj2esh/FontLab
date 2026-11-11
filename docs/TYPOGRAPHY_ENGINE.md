# Typography engine (`design/Renderer.kt`)

Text is drawn with Android `StaticLayout` + `TextPaint` onto a `Canvas`, in canvas pixels.

Effect passes (back to front): highlight boxes → 3D depth steps → glow (two shadow-layer passes) → 2nd outline → outline → emboss (white offset up-left, dark offset down-right) → fill (solid or linear-gradient shader) / outline-only stroke. The drop shadow is attached to the outermost stroke when outlines exist, otherwise to the fill.
- **Curved text**: `drawTextOnPath` along an arc; `curve` is the arc angle in degrees (negative = opposite direction). Measured size accounts for chord and sag.
- **Vertical text**: one grapheme cluster per line.
- **Letter spacing** in em; **line spacing** is a multiplier; `boxWidth` > 0 wraps.
- **Variable fonts**: `Typeface.Builder(...).setFontVariationSettings("'wght' n")`; static fonts ignore weight and report one weight.
- **Fallback**: characters the chosen font lacks (for example Hindi in a Latin font) are drawn by the system fallback font.
- Layers are drawn translated/rotated about their centre, with opacity applied as a layer alpha.

Known limits: emboss is a two-pass highlight/shadow approximation, not a true bevel; curved text is single-line (newlines become spaces); complex-script shaping relies on the platform.
