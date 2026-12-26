# Third-Party Notices

**Digit.** is 100% open-source and bundles **zero** proprietary fonts, extracted meshes, textures, or sound effects.

## Open-Source Libraries & Assets

| Component | Author | License | Source |
| :--- | :--- | :--- | :--- |
| Kotlin (`2.0.21`) | JetBrains s.r.o. | Apache 2.0 | https://github.com/JetBrains/kotlin |
| AndroidX & Jetpack Compose (`BOM 2024.12.01`) | Google / AOSP | Apache 2.0 | https://developer.android.com/jetpack |
| JUnit Jupiter (`5.11.4`, test only) | JUnit Team | EPL 2.0 | https://junit.org/junit5/ |
| Antonio (font) | Vernon Adams | SIL OFL 1.1 (`licenses/Antonio-OFL.txt`) | https://github.com/google/fonts |
| Oswald (3D glyph extrusion source) | Vernon Adams, Kalapi Gajjar, Cyreal | SIL OFL 1.1 (`licenses/Oswald-OFL.txt`) | https://github.com/google/fonts |
| Plus Jakarta Sans (font) | Tokotype | SIL OFL 1.1 (`licenses/PlusJakartaSans-OFL.txt`) | https://github.com/google/fonts |
| JetBrains Mono (font) | JetBrains s.r.o. | SIL OFL 1.1 (`licenses/JetBrainsMono-OFL.txt`) | https://github.com/JetBrains/JetBrainsMono |

## Original Generated Assets

- **3D beveled glyph meshes (`app/src/main/assets/meshes/*.mesh`, `*.edges`):** Generated procedurally via `tools/generate_digit_assets.py` from SIL OFL 1.1 Oswald / Antonio / JetBrains Mono contours.
- **Tactile mechanical foley audio (`app/src/main/res/raw/*.ogg`):** Synthesized procedurally in Python (`numpy` + `ffmpeg` libvorbis) via `tools/generate_digit_assets.py`.
- **19 GLSL shaders:** Written from scratch in `Digit3DRenderer.kt` with zero external texture files.
- **App icons (`Sunny Wink` & `Sunny Dark`):** Original Digit. artwork.

## Design Inspiration

**Digit.** is an independent, unofficial Android calculator inspired by the tactile experience and expressive minimalism of **(Not Boring) Calculator** by **Not Boring Software Ltd.** (https://andy.works / https://notbor.ing/plans). It is not affiliated with, endorsed by, sponsored by, or connected to Not Boring Software Ltd.
