<p align="center">
  <img src="logo.png" height="128">
</p>
<h1 align="center">Auto Clicker</h1>
<p align="center">Tap &amp; Swipe Automator</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-GPLv3-blue.svg">
  <img src="https://img.shields.io/badge/Platform-Android%207.0%2B-3DDC84.svg">
  <img src="https://img.shields.io/badge/Mode-Root%20%26%20Non--Root-informational.svg">
  <a href="https://github.com/Sanggi18/Auto-Clicker/actions/workflows/android.yml"><img src="https://github.com/Sanggi18/Auto-Clicker/actions/workflows/android.yml/badge.svg"></a>
</p>

A lightweight, fast, and ad-free auto tap & swipe utility for Android built with **Jetpack Compose** and native Android gesture/root dispatchers.

Clean Material 3 flat UI, zero trackers, supports both **Non-Root (Accessibility)** and **Root (`su`)**, and designed for reliable everyday automation.

---

## Screenshots

![Overlay](screenshots/overlay.webp)

### App Screenshots

<p align="center">
  <img src="screenshots/home.webp" width="24%">
  <img src="screenshots/swipe.webp" width="24%">
  <img src="screenshots/general.webp" width="24%">
  <img src="screenshots/settings.webp" width="24%">
</p>

---

## Features

- **Three Automation Modes** — Single Target tapping, Multi Target sequence with `12`-point pagination, and Auto Swipe (`Up`, `Down`, `Left`, `Right` + free-drag `A → B` handle).
- **Non-Root & Root Modes** — Works seamlessly via Android Accessibility `dispatchGesture` or a persistent Root (`su`) shell dispatcher without requiring Accessibility permissions when rooted.
- **Anti-Detection Engine** — Enabled by default with Gaussian interval jitter, random in-circle spatial offsets, natural dwell-time variation, and curved Bézier swipe paths.
- **Reliable Overlay Controls** — Instant `ACTION_DOWN` Play/Pause/Add/Remove/Hide/Close bar that never drops taps while running, auto-hides targets on Start, and auto-pauses when un-hidden.
- **Flexible Timing & Stop Conditions** — Configure speed (`ms` / `s` / `m`), swipe duration (`ms` / `s` / `m`), and stop conditions (`Unlimited`, `Timer`, or `Cycles`).
- **Presets & Live Sizing** — Save, create, and rename presets per mode; customize target handle size (`28dp–64dp`) and floating bar scale (`100%–300%`) with real-time in-app preview.
- **Themes & Languages** — Follow System, Light, Dark, and pure **AMOLED** themes. Available in English and Bahasa Indonesia.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose (Material 3, edge-to-edge)
- **Automation:** Android `AccessibilityService.dispatchGesture` + Persistent `su` Input Shell (`OverlayHostService`)
- **Min SDK:** Android 7.0 (API 24) · **Target SDK:** Android 15 (API 35)

---

## Download

Grab the latest release APK from the [Releases](https://github.com/Sanggi18/Auto-Clicker/releases) page:

| APK | For |
| --- | --- |
| `SRAutoClicker-arm64-v8a-release.apk` | Most modern Android devices (Recommended) |
| `SRAutoClicker-armeabi-v7a-release.apk` | Older 32-bit ARM devices |
| `SRAutoClicker-universal-release.apk` | Works on all architectures |

---

## Build from Source

```bash
git clone https://github.com/Sanggi18/Auto-Clicker.git
cd Auto-Clicker
./gradlew assembleDebug
```

Every push to `main` is also built automatically by [GitHub Actions](https://github.com/Sanggi18/Auto-Clicker/actions/workflows/android.yml) — the debug APKs are available as build artifacts there.

---

## License

This project is licensed under the **GNU General Public License v3.0 (GPL-3.0)** — see the [LICENSE](LICENSE) file for details.
