# Design system

Dark-first "aurora" look; Light and System themes are supported (`ui/theme/Theme.kt`).

| Token | Value |
|---|---|
| Midnight (bg) | #0A0714 |
| Panel | #15102A |
| Violet / Purple | #7C3AED / #A855F7 |
| Pink | #EC4899 |
| Cyan | #22D3EE |
| Ink / Muted / Faint | #F3F0FF / #A79DCB / #6F6796 |
| Good / Bad | #34D399 / #FB7185 |

- Brand gradient: Pink → Purple → Cyan (buttons, hero headline).
- Components (`ui/components/Widgets.kt`): AuroraBackground, GlassCard, GradientButton, GhostButton, IconBadge, SectionTitle, Chip, EmptyState, ScreenScaffold, GradientText.
- Shapes: 12 / 18 / 28 dp radii; cards 20 dp.
- Type: system sans for UI; bundled fonts only inside previews and designs. The hero headline uses Playfair Display.
- Icon-only buttons carry content descriptions and use Material default touch targets (not formally audited with TalkBack).
- System bars follow the theme (light icons on dark, dark icons on light).
- Direction came from three HTML explorations in `design/` (neon, editorial, aurora). The shipped look combines aurora (home, editor stage) with editorial specimen rows.
