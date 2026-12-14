<p align="center">
  <img src="results/banner.svg" alt="Compose Tetris Animated Banner" width="100%" />
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF.svg?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4.svg?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Min%20SDK-21-orange.svg?style=flat-square&logo=android&logoColor=white" alt="Min SDK 21" />
  <img src="https://img.shields.io/badge/Package-com.brick.puzzell.boom-brightgreen.svg?style=flat-square" alt="Package Name" />
  <img src="https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square" alt="MIT License" />
</p>

## Description

**Compose Tetris** is a classic handheld-style Tetris game built with **Jetpack Compose** and Kotlin. Almost all visual elements—including the retro LCD matrix, segmented LED scoreboard, beveled screen frame, and tactile game buttons—are drawn directly in Compose.

<img src="app/src/main/res/drawable/ic_launcher.png" width="100" align="left" hspace="12" vspace="6" alt="Compose Tetris App Icon" />

- Unidirectional MVI state architecture powered by `GameViewModel`
- Retro Brick Game LCD screen aesthetic with LED digits and live clock
- Sound effects via `SoundPool` with mute toggle
- Responsive layout with hold-to-repeat D-pad and instant hard drop
- Inspired by [react-tetris](https://github.com/chvin/react-tetris/blob/master/README-EN.md)

<br clear="left"/>

## Gameplay Animation

<p align="center">
  <img src="results/screenshot.gif" width="360" alt="Compose Tetris Gameplay Animation" />
</p>

## Game Rules

- **Line Clearing Score**:
  - `1` line: **100** points
  - `2` lines: **300** points
  - `3` lines: **700** points
  - `4` lines: **1500** points
- **Level Progression**: Speed increases every **20** cleared lines (up to Level 10).
- **Controls**:
  - **Left / Right / Down**: Move piece (hold for continuous movement)
  - **Up**: Hard drop
  - **Rotate**: Rotate piece 90°
  - **Sounds / Pause / Reset**: Toggle audio, pause/resume, or start/reset the game

## MVI Architecture

<p align="center">
  <img src="results/mvi_arch.png" alt="MVI Architecture Diagram" width="640" />
</p>

## Build & Download APK

### GitHub Actions CI
Every push or pull request to `main`/`master` (or manual workflow dispatch) runs `.github/workflows/android.yml` to execute unit tests and build a downloadable `app-debug.apk` artifact. Tag pushes matching `v*` also attach the `.apk` directly to the GitHub Release.

### Build Locally
```bash
bash ./scripts/build-apk.sh
```
The compiled APK is output to:
```text
app/build/outputs/apk/debug/app-debug.apk
```

## License

```text
MIT License

Copyright (c) 2027 fundroid

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```