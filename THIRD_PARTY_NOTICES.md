# Third-Party Notices

**Digit.** is 100% open-source and bundles **zero** proprietary fonts, extracted meshes, textures, or sound effects.

## Open-Source Libraries & Assets

| Component | Author | License | Source |
| :--- | :--- | :--- | :--- |
| Kotlin (`2.0.21`) | JetBrains s.r.o. | Apache 2.0 | https://github.com/JetBrains/kotlin |
| AndroidX & Jetpack Compose (`BOM 2024.12.01`) | Google / AOSP | Apache 2.0 | https://developer.android.com/jetpack |
| JUnit Jupiter (`5.11.4`, test only) | JUnit Team | EPL 2.0 | https://junit.org/junit5/ |
| Big Shoulders Display (3D glyph extrusion & hero preview font) | Patric King / The Big Shoulders Display Project Authors | SIL OFL 1.1 (`licenses/BigShouldersDisplay-OFL.txt`) | https://github.com/google/fonts/tree/main/ofl/bigshouldersdisplay |
| Schibsted Grotesk (UI, headings & Settings font) | Schibsted Media / The Schibsted Grotesk Project Authors | SIL OFL 1.1 (`licenses/SchibstedGrotesk-OFL.txt`) | https://github.com/google/fonts/tree/main/ofl/schibstedgrotesk |
| Google Sans Code (expression tape, keypad & technical readout font) | The Google Sans Code Project Authors | SIL OFL 1.1 (`licenses/GoogleSansCode-OFL.txt`) | https://github.com/googlefonts/googlesans-code |
| SoundKit UI (19 curated Playful `.ogg` clips) | Soundza / Orange Lake, LLC | CC0 1.0 Universal (Public Domain) | https://soundza.com/soundkit/ui · https://github.com/soundza/soundkit |

## Original Generated Assets

- **3D beveled glyph meshes (`app/src/main/assets/meshes/*.mesh`, `*.edges`):** Generated procedurally via `tools/generate_digit_assets.py` from SIL OFL 1.1 **Big Shoulders Display ExtraBold (`800`)** contours using an exact TrueType non-zero winding planar arrangement solver, `1.72` extrusion depth, and smooth 4-step analytical circular-arc CNC bevels.
- **UI audio (`app/src/main/res/raw/pf_*.ogg`):** 19 curated Playful clips from SoundKit UI (`https://soundza.com/soundkit/ui`), dedicated to the public domain under **CC0 1.0 Universal** (trimmed and encoded to Vorbis `.ogg` for low-latency `SoundPool` playback). Not covered by the MIT repository license where CC0 1.0 already places them in the public domain.
- **19 GLSL shaders:** Written from scratch in `Digit3DRenderer.kt` with zero external texture files.
- **App icons (`Sunny Wink` & `Sunny Dark`):** Original Digit. artwork.

## Design Inspiration

**Digit.** is an independent, unofficial Android calculator inspired by the tactile experience and expressive minimalism of **(Not Boring) Calculator** by **Not Boring Software Ltd.** (https://andy.works / https://notbor.ing/plans). It is not affiliated with, endorsed by, sponsored by, or connected to Not Boring Software Ltd.
