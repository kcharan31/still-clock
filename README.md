# Still Clock

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A full-screen desk clock for Android 7.0 and newer.

[Download the latest APK](https://github.com/kcharan31/still-clock/releases/latest) · [Build and setup instructions](README.txt)

![Landscape clock](https://github.com/kcharan31/still-clock/releases/download/v1.2.0/StillClock-landscape-preview.png)

## Features

- Large HH:MM:SS desk display, date below, and next-alarm panel.
- Normal screens follow the phone rotation lock. Tapping full screen explicitly switches to landscape; exiting restores the normal preference.
- A prominent DAILY QUOTE panel shows a different original quote each day, from a bundled 64-day collection.
- Flip, digital and analog faces; four themes; app brightness; screen stays awake while visible.
- Alarms with per-alarm sound/relative volume, gradual volume, snooze limits, vibration and maximum ring duration.
- Math, typing and memory dismissal challenges; delayed wake-up checks; skip-next and alarm history.
- Durable ringing queue, persisted snooze/wake checks, reboot and package-update restoration.
- Configurable Pomodoro; configurable Pomodoro; countdown; lap stopwatch; world clocks.
- Optional charging StandBy, inside the open app.
- Automatic daily GitHub release checks while open; checksum and signing-key verification before updates. Android confirms installation.

## Install

Download `StillClock.apk` from Releases and open it on your phone. Install over an existing version to preserve alarms and settings. On MIUI, allow Autostart, notifications, and unrestricted battery use; test an alarm before relying on it.

If the old updater reports a certificate validation error, install 1.2.0 manually once. This version adds domain-scoped public CA roots for GitHub on older Android while retaining certificate and APK signature verification.

The 1.2.0 native alarm screens, real MIUI idle/reboot/audio behavior and on-device update installation still need physical-device testing. Movement, QR and photo missions are deferred.

The clock tools work offline. Internet access is used for optional GitHub update checks and downloads. No advertising, account or analytics service.

## Source and releases

Native Java with an offline WebView interface. Minimum API 24, target API 28. See [README.txt](README.txt) for the Windows build, test commands, limits and signing instructions. Future releases must increment the Android version code and be signed with the same private key. Private keys are never included in this repository.

## License and credits

[MIT License](LICENSE). Focus session and time-formatting logic adapted from [AlexWuYh/ScreenClock](https://github.com/AlexWuYh/ScreenClock), also MIT. Original source and license are retained in `third-party/`.
