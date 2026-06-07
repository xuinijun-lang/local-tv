# Privacy

Local TV is designed for offline, local-first playback.

## Data collection

The app does not include analytics, advertising SDKs, crash reporting SDKs, update checks, or remote API calls. The Android manifest does not request internet access.

## Local data

The app reads local video files from device storage or attached USB storage so it can build channels and play media. It stores only local app state in private app preferences, including:

- playback position, keyed by a SHA-256 hash of the playback key;
- last channel and episode indexes;
- user settings such as boot launch, channel direction, favorites, scan paths, and UI/player preferences.

These values stay on the device unless a modified build or the operating system exports app data.

## Backups

App backup is disabled in `AndroidManifest.xml`, and backup/data extraction rules explicitly exclude app preferences, files, databases, and external app data.

## Permissions

Local TV requests storage permissions because Android TV devices expose USB drives and local videos through different storage APIs across Android versions. The broad storage permission is used only for local media discovery and playback.

The app also requests boot completed permission to support optional auto-launch after device startup, and wake lock permission for uninterrupted TV playback.

## Sensitive issue reports

When reporting bugs, do not paste private file names, media titles, mounted drive names, screenshots containing personal media, keystores, signing passwords, or local machine paths.
