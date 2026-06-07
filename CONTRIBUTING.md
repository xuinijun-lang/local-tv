# Contributing to Local TV

Thanks for your interest in contributing! Local TV is a simple, focused app — the contribution process reflects that.

## Getting Started

1. Fork the repo and clone it locally
2. Open in Android Studio or build from command line:
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. Install on a device or emulator:
   ```bash
   adb install app/build/outputs/apk/debug/app-debug.apk
   ```

**Requirements**: JDK 17, Android SDK (API 34 target, API 21 minimum).

## Project Principles

- **Offline-first**: No internet, no streaming, no external APIs. All media is local.
- **TV-first UX**: Designed for remote control navigation (d-pad), not touch.
- **Simple**: No file picker, no seek bar, no complex settings. It should "just work".
- **Minimal dependencies**: Avoid adding new libraries unless absolutely necessary.

## Before Submitting

- Test on a real Android TV device or TV emulator with actual video files on a USB drive (or emulated storage)
- There is no automated test suite — testing is done manually
- Keep changes focused and minimal
- Follow existing code style and naming conventions
- Do not commit private media names, local machine paths, screenshots containing personal files, keystores, `key.properties`, `local.properties`, or generated APK/AAB files
- If adding a dependency or bundled binary, document its source and license impact
- Run `./scripts/open-source-audit.sh` before publishing a public branch or release artifact

## Release

Releases are triggered by pushing a `v*.*.*` tag. The CI workflow builds a signed release APK. See `.github/workflows/release.yml` for details. Publish from a sanitized history, not from a local development history that may contain removed experiments or personal commit metadata.
