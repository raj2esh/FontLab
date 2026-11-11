# Unicode support

"Stylish text" converts letters/digits to real Unicode look-alikes (for example 𝓕𝓸𝓷𝓽). It is **not a font** and cannot be guaranteed to render the same everywhere.

Rules (`text/UnicodeStyles.kt`, 15 JVM tests):
- Input is split into **grapheme clusters** (`BreakIterator`), so combining marks and emoji sequences are never cut.
- Only ASCII letters/digits with a genuine equivalent are converted. Emoji, Devanagari and other scripts, punctuation and spaces are kept unchanged and counted in `Styled.kept`.
- The Mathematical Alphanumeric block has **reserved holes** (for example script "h", fraktur "C"); those letters use the correct Letterlike-Symbols code points (ℎ, ℭ, ℬ …) instead of unassigned positions.
- Styles with no equivalent for a character leave it as typed; the UI says how many characters were kept.
- Case styles (UPPER, lower, Title) are plain transformations.

Caveats shown in the app: some apps show boxes for rare blocks; screen readers may read styled text letter-by-letter; platforms may count styled characters as 2 units (Social tools counts grapheme clusters).
