<div align="center">

<img src="assets/icon.png" width="108" alt="Digit. app icon" />

# Digit.

**A clean, from-scratch 3D Android calculator built with Kotlin, Jetpack Compose, OpenGL ES 3.0, and `BigDecimal`.**

[![Version](https://img.shields.io/badge/version-v1.0.0-FFB200?style=flat-square&labelColor=1C202A)](https://github.com/dhritishkalita9-arch/digit/releases/tag/v1.0.0)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&labelColor=1C202A)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=flat-square&labelColor=1C202A)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/UI-Compose%20%2B%20OpenGL%20ES%203.0-4285F4?style=flat-square&labelColor=1C202A)](https://developer.android.com/compose)
[![APK Size](https://img.shields.io/badge/APK-3.79%20MB-00C2A8?style=flat-square&labelColor=1C202A)](https://github.com/dhritishkalita9-arch/digit/releases/tag/v1.0.0)
[![Tests](https://img.shields.io/badge/tests-41%2F41%20passing-34C759?style=flat-square&labelColor=1C202A)](#testing--verification)
[![License](https://img.shields.io/badge/License-MIT-EAEAEA?style=flat-square&labelColor=1C202A)](LICENSE)

*An independent Android calculator inspired by the tactile interaction and visual expressiveness of (Not Boring) Calculator.*

</div>

---

## Screenshots

All screenshots below were captured directly from a physical Android device (`moto_g54_5G`) running **Digit. `v1.0.0`**:

<div align="center">
<table>
  <tr>
    <td align="center"><img src="assets/screenshots/home.png" width="210" alt="Digit. Solar Amber home screen" /><br/><sub><b>Solar Amber</b> — Default</sub></td>
    <td align="center"><img src="assets/screenshots/expression.png" width="210" alt="Digit. 5+12% expression readout" /><br/><sub><b>Expression Readout</b> (`5+12%`)</sub></td>
    <td align="center"><img src="assets/screenshots/scientific.png" width="210" alt="Digit. scientific drawer open" /><br/><sub><b>Scientific &amp; Edit Tools</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="assets/screenshots/aurora.png" width="210" alt="Digit. Aurora GLSL shader material" /><br/><sub><b>Aurora</b> — Procedural GLSL</sub></td>
    <td align="center"><img src="assets/screenshots/settings.png" width="210" alt="Digit. Settings with live theme previews" /><br/><sub><b>Settings &amp; Previews</b></sub></td>
    <td align="center"><img src="assets/screenshots/history.png" width="210" alt="Digit. calculation history tape" /><br/><sub><b>History Tape</b></sub></td>
  </tr>
</table>
</div>

---

## Overview

**Digit.** is a lightweight (**3.79 MB** signed release APK), pure-DEX Android calculator where every 3D glyph mesh, shader material, foley sound effect, and haptic signature is generated or written cleanly from scratch with zero proprietary assets, zero analytics, zero ads, and zero native `.so` bloat.

| Metric | Value |
| :--- | :--- |
| **Package ID** | `io.github.dhritishkalita.digit` |
| **Version** | `1.0.0` (`versionCode = 100`) |
| **Release APK Size** | `3,969,849` bytes (`3.79 MB`) |
| **Min / Target / Compile SDK** | API `26` / `35` / `35` |
| **Cold Start (`moto_g54_5G`)** | `705 ms` |
| **3D Assets** | `30` procedural `DGT1` `.mesh` + `30` `.edges` (`1,912.6 KB`) |
| **Audio Assets** | `57` synthesized `.ogg` foley clips (`240.4 KB`) |
| **Typography** | `6` static SIL OFL 1.1 `.ttf` fonts (`537.9 KB`) |
| **Native `.so` / `.ktx` / `.mp4` Bloat** | `0` |
| **DEX Count** | `1` (R8 minified + resource-shrunk) |

---

## Features

- **Fullscreen Edge-to-Edge 3D Display:** OpenGL ES 3.0 canvas spans behind system bars with zero horizontal seams. Touch-drag inside the hero region to spin digits with momentum, tilt parallax via gravity/accelerometer sensors, tap-bounce impulses, shake on errors, and spark bursts on `=`.
- **19 Pure-GLSL Procedural Materials (Zero External Textures):**
  - *Solar Amber*, *Carbon*, *Aurora*, *Volt*, *Cyber*, *Mercury*, *Prism*, *Ember*, *Jade*, *Blueprint*, *Opal*, *Bullion*, *Crosshatch*, *Spectrum*, *Canopy*, *Normals*, *Z-Depth*, *Wireframe*, and secret *Toybox* (evaluate `500` to unlock).
  - Live miniature material preview cards and a spotlight preview banner inside Settings.
- **High-Precision `BigDecimal` Engine:** Recursive-descent parser using `MathContext(34, HALF_UP)` public precision (44-digit working precision) supporting operator precedence, smart parenthesis pairing, auto-closing parens, percentage semantics, unary operators, scientific notation, and locale-aware number formatting.
- **Scientific & Editing Drawer:** Expandable toolbar with scientific operations and inline expression editing, alongside the floating 5×4 keypad (`C % ⌫ ÷ / 7 8 9 × / 4 5 6 − / 1 2 3 + / 0 . +/− =`).
- **Calculation History Tape:** Persistent history ledger with pinned/recent sections, tap-to-reuse, swipe actions, and clear-unpinned controls.
- **57 Synthesized Mechanical Foley Sounds:** Loaded off the main thread into `SoundPool` with round-robin anti-repeat selection (`key_num_1..16`, `key_op_1..4`, `key_clear_1..4`, `key_del_1..4`, `key_eq_1..6`, `key_edit_1..4`, `spin_slow_1..8`, `spin_fast_1..6`, `copy_snap_1..4`, `unlock_chime`).
- **Multi-Tier Hardware Haptics:** `VibrationEffect.Composition` primitives on Android 11/12+ (`PRIMITIVE_TICK`, `PRIMITIVE_CLICK`, `PRIMITIVE_THUD`, `PRIMITIVE_LOW_TICK`) with distinct signatures for digits, operators, equals latch, clear drop, copy snap, velocity-scaled spin detents, and unlock fanfare — plus a user-selectable **Off / Light / Crisp / Strong** strength setting.
- **Two Finalized App Icons:** **Sunny Wink** (default) and **Sunny Dark** adaptive launcher icons with true `alpha=0` Android 13+ `<monochrome>` cutouts via manifest activity aliases.
- **Optional GitHub Releases Auto-Updater:** Hardened HTTPS updater targeting `dhritishkalita9-arch/digit` with strict repo-slug regex validation, manual redirect host allowlisting (`github.com`, `api.github.com`, `*.githubusercontent.com`), 120 MB download cap, and 30s manual / 12h auto-check rate limits.
- **Adaptive & Accessible:** Edge-to-edge insets, Predictive Back (`enableOnBackInvokedCallback="true"`), hardware keyboard support, Baseline Profile (`androidx.profileinstaller`), and offline-first operation.

---

## Architecture & Asset Pipeline

### 1. Procedural 3D Glyph Extrusion (`tools/generate_digit_assets.py`)
Instead of bundling large extracted 3D files, `tools/generate_digit_assets.py` reads **SIL OFL 1.1** font contours (primarily **Oswald Bold**, with **Antonio** and **JetBrains Mono** fallbacks for math symbols), computes even-odd nested Shapely polygons, generates rounded multi-step CNC bevel chamfers, triangulates caps via `mapbox-earcut`, and writes compact **`DGT1`** binary `.mesh` + CAD `.edges` files loaded directly by `MeshLoader.kt`.

### 2. Synthesized Foley Audio (`tools/generate_digit_assets.py`)
All 57 tactile sound effects are synthesized from scratch in Python (`numpy` + FFT bandpass noise + harmonic envelopes) and encoded to Vorbis `.ogg` (`-q:a 4`) via `ffmpeg`.

### 3. Pure-GLSL Procedural Shaders (`Digit3DRenderer.kt`)
All 19 materials synthesize studio reflections, aurora ribbons, cyanotype grids, magma fissures, ink crosshatching, paper grain, oil-slick iridescence, and per-glyph candy enamel live on the GPU — eliminating all `.ktx` and bitmap textures.

### 4. Security & Release Hardening
- `android:allowBackup="false"`, `android:usesCleartextTraffic="false"`
- `MainActivity` and `FileProvider` set to `android:exported="false"`; only `.LauncherDigit` and `.LauncherDigitDark` aliases are exported.
- `INTERNET`, `ACCESS_NETWORK_STATE`, and `REQUEST_INSTALL_PACKAGES` are used solely for optional GitHub Releases update checks and in-app APK installation.
- Zero embedded API keys, secrets, analytics, crash reporters, or ad SDKs.
- Production release APK signed with a dedicated RSA-2048 keystore stored **outside** this repository (`DIGIT_KEYSTORE_*` environment variables).

---

## Installation

Download the signed `v1.0.0` APK from [GitHub Releases](https://github.com/dhritishkalita9-arch/digit/releases/tag/v1.0.0) and sideload it on Android 8.0+ (OpenGL ES 3.0 required).

> **Note:** While this repository is set to **Private**, downloading releases and unauthenticated in-app update checks require the repository to be **Public**.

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
- *(Optional, only to regenerate meshes/audio)* Python 3 with `numpy`, `fonttools`, `shapely`, `mapbox-earcut`, plus `ffmpeg`

### Commands
```bash
git clone https://github.com/dhritishkalita9-arch/digit.git
cd digit

# Run JUnit 5 unit tests
./gradlew testReleaseUnitTest

# Build debug APK
./gradlew assembleDebug

# Build minified release APK (falls back to debug signing if DIGIT_KEYSTORE_* env vars are unset)
./gradlew assembleRelease
```

To sign release builds with your own keystore, set:
- `DIGIT_KEYSTORE_PATH`
- `DIGIT_KEYSTORE_PASSWORD`
- `DIGIT_KEY_ALIAS`
- `DIGIT_KEY_PASSWORD`

---

## Testing & Verification

Verified with `./gradlew testReleaseUnitTest assembleRelease` and on-device testing (`moto_g54_5G`):

- **`CalcMathEngineTest`:** `37/37` passed (`0` failures, `0` errors)
- **`UpdateVersionComparatorTest`:** `4/4` passed (`0` failures, `0` errors)
- **Total:** **`41/41` JUnit 5 tests passing**
- **APK Zip Audit:** `30` `.mesh`, `30` `.edges`, `57` `.ogg`, `6` `.ttf`, `0` `.ktx`, `0` `.mp4`, `0` `.so`, `1` `classes.dex`

---

## Known Limitations & Roadmap

- Only English (`en`) UI resources are currently bundled (`resourceConfigurations += listOf("en")`).
- Lowercase `'e'` in the 3D display maps to uppercase `'E'` (used for scientific notation, `ERROR`, and `TOO BIG!`) so filenames remain collision-free on case-insensitive filesystems.
- Unauthenticated `GitHubUpdater` checks return `404` while the GitHub repository is private.
- OpenGL ES 3.0 hardware support is required.

---

## Contributing

Contributions are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md). Open an issue or fork the repository, create a feature branch, and ensure `./gradlew testReleaseUnitTest assembleRelease` passes before opening a pull request. Contributions are accepted under the [MIT License](LICENSE).

---

## Credits, Original Inspiration & Legal Notice

### Original Inspiration
- **Original Application:** (Not Boring) Calculator
- **Original Developer:** Not Boring Software Ltd.
- **Official Links:** [https://andy.works](https://andy.works) · [https://notbor.ing/plans](https://notbor.ing/plans)

> This project is an independent, unofficial Android implementation inspired by the functionality and user experience of **(Not Boring) Calculator**. It is **not** affiliated with, endorsed by, sponsored by, or connected to Not Boring Software Ltd. All third-party trademarks and intellectual property belong to their respective owners.

### Third-Party Open-Source Credits
See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and `licenses/*.txt` for complete license texts covering Kotlin, AndroidX / Jetpack Compose, JUnit Jupiter, and the **SIL OFL 1.1** fonts (*Antonio*, *Oswald*, *Plus Jakarta Sans*, and *JetBrains Mono*).

### License
Copyright (c) 2026 `dhritishkalita9-arch`. Released under the [MIT License](LICENSE).
