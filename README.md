<div align="center">

<img src="assets/feature-graphic.png" width="100%" alt="Digit. — Sculpted 3D math. Built clean from scratch." />

<br/><br/>

<img src="assets/icon.png" width="84" alt="Digit. app icon" />

# Digit.

**A clean, from-scratch 3D Android calculator built with Kotlin, Jetpack Compose, OpenGL ES 3.0, Big Shoulders Display, Schibsted Grotesk, Google Sans Code, and `BigDecimal`.**

[![Version](https://img.shields.io/badge/version-v1.3.0-FFB200?style=flat-square&labelColor=1C202A)](https://github.com/dhritishkalita9-arch/Digit./releases/tag/v1.3.0)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&labelColor=1C202A)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&labelColor=1C202A)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/UI-Compose%20%2B%20OpenGL%20ES%203.0-4285F4?style=flat-square&labelColor=1C202A)](https://developer.android.com/compose)
[![APK Size](https://img.shields.io/badge/APK-4.54%20MB-00C2A8?style=flat-square&labelColor=1C202A)](https://github.com/dhritishkalita9-arch/Digit./releases/tag/v1.3.0)
[![Tests](https://img.shields.io/badge/tests-44%2F44%20passing-34C759?style=flat-square&labelColor=1C202A)](#testing--verification)
[![License](https://img.shields.io/badge/License-MIT-EAEAEA?style=flat-square&labelColor=1C202A)](LICENSE)

*An independent Android calculator inspired by the tactile interaction and visual expressiveness of (Not Boring) Calculator.*

</div>

---

## Screenshots

Store showcase cards rendered in **Swiss Grid Bold** (`1080×1920`, zero Apple bezels) from live **`moto_g54_5G`** captures running **Digit. `v1.3.0`**:

<div align="center">
<table>
  <tr>
    <td align="center"><img src="assets/store/01-hero.png" width="230" alt="Digit. — Sculpted math. Built to be felt." /></td>
    <td align="center"><img src="assets/store/02-tray.png" width="230" alt="Digit. — More power. One tap away." /></td>
    <td align="center"><img src="assets/store/03-materials.png" width="230" alt="Digit. — 19 live 3D materials. Zero textures." /></td>
  </tr>
  <tr>
    <td align="center"><img src="assets/store/04-history.png" width="230" alt="Digit. — History that matches." /></td>
    <td align="center"><img src="assets/store/05-settings.png" width="230" alt="Digit. — Playful sound. Tuned down to the ms." /></td>
    <td align="center"><img src="assets/store/06-index.png" width="230" alt="Digit. — 4.54 MB index and specs" /></td>
  </tr>
</table>
</div>

<details>
<summary>View raw on-device captures (`moto_g54_5G`)</summary>
<br/>
<div align="center">
<table>
  <tr>
    <td align="center"><img src="assets/screenshots/home.png" width="180" alt="Raw Solar Amber home screen" /><br/><sub>Home</sub></td>
    <td align="center"><img src="assets/screenshots/expression.png" width="180" alt="Raw 5+12% evaluated readout" /><br/><sub>Result</sub></td>
    <td align="center"><img src="assets/screenshots/scientific.png" width="180" alt="Raw SCI EDIT QUICK tray" /><br/><sub>Tool Tray</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="assets/screenshots/aurora.png" width="180" alt="Raw Aurora GLSL shader" /><br/><sub>Aurora</sub></td>
    <td align="center"><img src="assets/screenshots/settings.png" width="180" alt="Raw Settings screen" /><br/><sub>Settings</sub></td>
    <td align="center"><img src="assets/screenshots/history.png" width="180" alt="Raw Aurora dynamic History" /><br/><sub>History</sub></td>
  </tr>
</table>
</div>
</details>

---

## Overview

**Digit.** is a lightweight (**4.54 MB** signed release APK), pure-DEX Android calculator pairing three **100% SIL OFL 1.1** typefaces — **Big Shoulders Display ExtraBold** (deep, sculpted 3D numerals with seamless directional studio shadows), **Schibsted Grotesk** (editorial UI & Settings), and **Google Sans Code** (crisp tabular expression tape & keypad) — with **19 curated SoundKit UI Playful** clips (CC0 1.0 Public Domain), bouncy multi-beat hardware haptics, **19 pure-GLSL procedural materials**, zero analytics, zero ads, and zero native `.so` bloat.

| Metric | Value |
| :--- | :--- |
| **Package ID** | `io.github.dhritishkalita.digit` |
| **Version** | `1.3.0` (`versionCode = 104`) |
| **Release APK Size** | `4,762,226` bytes (`4.54 MB`) |
| **Min / Target / Compile SDK** | API `26` / `35` / `35` |
| **3D Assets** | `30` refined `DGT1` `.mesh` + `30` `.edges` (`2,583.5 KB`) |
| **Audio Assets** | `19` CC0 1.0 SoundKit UI Playful `.ogg` clips (`115.5 KB`) |
| **Typography** | `11` static SIL OFL 1.1 `.ttf` weights across 3 families |
| **Native `.so` / `.ktx` / `.mp4` Bloat** | `0` |
| **DEX Count** | `1` (R8 full-mode minified + resource-shrunk) |

---

## Features

- **Fullscreen Edge-to-Edge 3D Display:** OpenGL ES 3.0 canvas spanning behind system bars with zero horizontal seams. Drag inside the hero region to spin digits with momentum, gravity tilt parallax, tap-bounce copy, error shake, density-scaled per-particle spark bursts on `=`, automatic parentheses vertical-bounds fitting, and render pause while overlays cover the screen.
- **3-Font SIL OFL 1.1 Typography System:**
  - **Big Shoulders Display (`700/800/900`)** — Tall, compressed, sculptural **3D extruded hero numerals** (30 watertight `DGT1` meshes generated via exact TrueType non-zero winding & miter-safe chamfer extrusion with zero flipped or degenerate triangles) plus Settings preview cards.
  - **Schibsted Grotesk (`400/600/700/800`)** — Clean neo-grotesque UI headings, toggles, cards, Settings, and dialogs.
  - **Google Sans Code (`400/600/700/800`)** — Crisp tabular monospace for the expression tape, keypad, live previews, and History ledger.
- **19 Pure-GLSL Procedural Materials (Zero External Textures):** *Solar Amber*, *Carbon*, *Aurora*, *Volt*, *Cyber*, *Mercury*, *Prism*, *Ember*, *Jade*, *Blueprint*, *Opal*, *Bullion*, *Crosshatch* (local-space 45° aspect-free ink hatching), *Spectrum*, *Canopy*, *Normals*, *Z-Depth*, *Wireframe*, and secret *Toybox* (evaluate `500` to unlock) — with live miniature preview cards and spotlight banner.
- **High-Precision `BigDecimal` Engine:** Recursive-descent parser (`MathContext(34, HALF_UP)`, 44-digit working precision) supporting operator precedence, smart & auto-closing parentheses, contextual percentage semantics, operand-aware `+/−` negation, scientific notation carry rounding, strict syntax errors (`1.2.3`), and locale-aware formatting.
- **19 CC0 1.0 SoundKit UI Playful Clips:** Preloaded off the main thread via compile-time `R.raw.*` IDs (`SoundPool`) with anti-repeat round-robin and subtle pitch jitter for digits, ploppy operators, delete, clear, sparkle equals, error buzzer, edit ticks, spin detents, copy ding, and unlock fanfare.
- **Bouncy Playful Hardware Haptics:** Multi-beat `VibrationEffect.Composition` signatures (`PRIMITIVE_TICK`, `PRIMITIVE_CLICK`, `PRIMITIVE_THUD`, `PRIMITIVE_LOW_TICK`) matched to the Playful sound pack, with an **Off / Light / Crisp / Strong** selector and API 26–29 `HapticFeedbackConstants` fallbacks.
- **Animated Double-Chevron Tray (`SCI · EDIT · QUICK`) & Live Theme Dial:** Minimal left-aligned pill directly above `C` — tap or swipe up/down to open **`SCI`**, **`EDIT`**, and **`QUICK`** (`+18%` GST, Tips, Discounts, `km↔mi`, `°C↔°F`, `kg→lb`), or **swipe left/right** on the handle bar to cycle all 19 3D materials live.
- **Dynamic Theme-Adaptive History Tape:** Adapts its entire gradient surface, frosted cards, drafting/scan grids, and status bar icons to the active 3D material (*Solar Amber*, *Aurora*, *Blueprint*, *Cyber*, *Crosshatch*, *Volt*, etc.), with `All`/`Pinned` filters, inline search, relative timestamps, pinned accent strips, **Copy Tape**, and **UNDO** for single & batch deletes.
- **Smart Readout & Theme-Matched Chrome:** Tap `= preview` to promote it directly into the expression, tap `M` to peek memory (long-press clears), bidirectional cursor scrolling, hardware keyboard arrow keys (`←`/`→`/`Home`/`End`), token-aware backspace (`sin(`, `cos(`, `√(`, etc.), and theme-matched toast pill & update dialog chrome.
- **Two Finalized App Icons:** **Sunny Wink** (default) and **Sunny Dark** adaptive launcher icons with true `alpha=0` Android 13+ `<monochrome>` cutouts.
- **Verified In-App GitHub Releases Auto-Updater:** Checks `dhritishkalita9-arch/Digit.` over HTTPS with URL normalization, redirect-following across allowlisted GitHub hosts, separate manual (`5 s`) vs auto (`12 h`) cooldowns, delayed launch checks off cold start, `Accept-Encoding: identity` progress tracking, 120 MB cap, and **ZIP magic + package-name verification** before launching Android's installer.

---

## Architecture & Security Hardening

- **Procedural 3D Meshes:** Built via `tools/generate_digit_assets.py` from **Big Shoulders Display Black (`900`)** using exact non-zero winding planar arrangement (`shapely` + `mapbox-earcut`) and miter-safe watertight bevels into compact `DGT1` binary `.mesh` + `.edges` assets (`gap=0.0000`, `flip=0`, `degen=0`, `badN=0` across all 30 glyphs).
- **Pure-GLSL Shaders:** All 19 materials synthesize lighting, reflections, grids, aurora waves, aspect-free local-space crosshatching, and enamel live in `Digit3DRenderer.kt` with shader compile/link error logging.
- **Security:** `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`, `MainActivity` and `FileProvider` set to `android:exported="false"` (only `.LauncherDigit` and `.LauncherDigitDark` exported), zero embedded API keys/trackers/ads. Network permissions (`INTERNET`, `ACCESS_NETWORK_STATE`, `REQUEST_INSTALL_PACKAGES`) are strictly for optional GitHub Releases updates.
- **Signing:** Production APK signed with a dedicated RSA-2048 keystore stored **outside** this repository (`DIGIT_KEYSTORE_*` environment variables).

---

## Installation

Download the signed **`v1.3.0`** APK from [GitHub Releases](https://github.com/dhritishkalita9-arch/Digit./releases/tag/v1.3.0) and install on Android 8.0+ (OpenGL ES 3.0 required). Existing `v1.0.1` / `v1.1.0` / `v1.2.0` installs can update directly via **Settings → Updates → Check for Updates**.

**Release Certificate Fingerprint (SHA-256):**
```
9bee8f7a01d63bdc7c9c9810cb8daadd53b177bf8db7b1e36e05c96a940e1383
```

---

## Build From Source

### Requirements
- **JDK 17+**
- **Android SDK** (`compileSdk 35`, `build-tools 35.0.0`)
- **Gradle Wrapper** (`8.10.2`, bundled) — AGP `8.7.3`, Kotlin `2.0.21`

```bash
git clone https://github.com/dhritishkalita9-arch/Digit..git
cd Digit.

./gradlew testReleaseUnitTest   # Run 44 JUnit 5 unit tests
./gradlew assembleDebug         # Build debug APK
./gradlew assembleRelease       # Build minified release APK
```

Set `DIGIT_KEYSTORE_PATH`, `DIGIT_KEYSTORE_PASSWORD`, `DIGIT_KEY_ALIAS`, and `DIGIT_KEY_PASSWORD` to sign release builds with your own keystore (otherwise Gradle falls back to debug signing).

---

## Testing & Verification

- **Unit Tests:** **`44/44` JUnit 5 passing** (`CalcMathEngineTest`: `39/39`, `UpdateVersionComparatorTest`: `5/5`, `0` failures, `0` errors).
- **3D Mesh QA:** **`30/30` watertight** (`depth=1.72`, 4-step smooth bevels, `degen=0`, `flip=0`, `badN=0`, `vol>0`, `2,583.5 KB` total).
- **APK Audit:** `30` `.mesh`, `30` `.edges`, `19` `.ogg`, `11` `.ttf`, `0` `.ktx`, `0` `.mp4`, `0` `.so`, `1` `classes.dex`.
- **On-Device Check (`moto_g54_5G`):** Cold launch `882 ms`, verified seamless `50/50` ratio, `0°` resting pose, directional studio shadows on light themes, `Solar Amber 0`, `5.6`, `512`, `SCI` tray, dynamic History, Settings previews, `Aurora`, and `0` `DigitGL`/crash entries in `logcat`.

---

## Known Limitations

- Only English (`en`) UI strings are currently bundled (`resourceConfigurations += listOf("en")`).
- Lowercase `'e'` on the 3D display maps to uppercase `'E'` (`ERROR`, `TOO BIG!`, scientific notation) to stay collision-free on case-insensitive filesystems.
- OpenGL ES 3.0 hardware support is required.

---

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md). Ensure `./gradlew testReleaseUnitTest assembleRelease` passes before opening a pull request. Contributions are accepted under the [MIT License](LICENSE).

---

## Credits, Attribution & Legal Notice

### Original Inspiration
- **Original Application:** (Not Boring) Calculator
- **Original Developer:** Not Boring Software Ltd.
- **Official Links:** [https://andy.works](https://andy.works) · [https://notbor.ing/plans](https://notbor.ing/plans)

> This project is an independent, unofficial Android implementation inspired by the functionality and user experience of **(Not Boring) Calculator**. It is **not** affiliated with, endorsed by, sponsored by, or connected to Not Boring Software Ltd. All third-party trademarks and intellectual property belong to their respective owners.

### Third-Party Open-Source Assets
See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and `licenses/` for full notices covering **Big Shoulders Display** (`SIL OFL 1.1`), **Schibsted Grotesk** (`SIL OFL 1.1`), **Google Sans Code** (`SIL OFL 1.1`), **SoundKit UI Playful** (`CC0 1.0 Universal`), Kotlin, AndroidX/Compose, and JUnit Jupiter.

### License
Copyright (c) 2026 `dhritishkalita9-arch`. Released under the [MIT License](LICENSE).
