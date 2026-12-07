STILL CLOCK 1.3.1
==============
A quiet, full-screen Android clock for the Redmi Note 4 and Android 7.0+.

FEATURES
 - Flip, digital, and analog faces; 12/24-hour time, date, optional seconds.
 - Screen stays awake while the app is visible, on battery or while charging.
 - Full-screen HH:MM:SS with date below and next alarm beside it.
 - Optional charging-triggered StandBy while the app is open, and orientation lock.
 - Moss, Paper, Ember and Night palettes; per-window brightness; gentle pixel shift.
 - Multiple alarms, repeat weekdays, labels, snooze, system sound picker and vibration.
 - Pomodoro with adjustable focus/short/long breaks, today's total and session count.
 - Countdown with named presets, custom seconds, pause/resume and +1 minute.
 - Stopwatch with laps, split times, fastest/slowest highlighting and persistence.
 - World clocks, including daylight-saving adjustments.
 - Clock tools work offline. No ads, accounts or tracking. Optional GitHub update checks use the internet.

QUICK START
1. Transfer StillClock.apk to the phone and open it in File Manager.
2. Android 7 may ask you to allow Unknown sources. This is separate from USB debugging.
3. Open Still Clock. Keep screen awake is enabled by default.
4. Tap the expand icon for desk mode. The full-screen button explicitly switches to landscape; normal screens follow the phone rotation lock. Tap the clock to reveal
   Leave desk mode if its controls have faded. Android Back also leaves desk mode.
5. Settings > StandBy while charging enables the charging-triggered view while the
   app is open. It does not launch over another app or bypass a secure lock screen.
6. Settings > Screen orientation selects Follow phone, fixed Portrait or fixed Landscape.
7. Use the five bottom tabs for Clock, Focus, Alarms, Timer and Stopwatch.

MIUI ALARM SETUP
 - Security > Permissions > Autostart: enable Still Clock.
 - Battery & performance > Manage apps' battery usage > Still Clock: No restrictions.
   On some MIUI builds this is named Battery saver instead.
 - Allow Still Clock notifications and lock-screen notifications.
 - Turn up Alarm volume; permit alarms through Do Not Disturb if needed.
 - Use Test sound in Still Clock settings, and test an alarm one minute ahead.
Menu names may vary. A powered-off phone cannot run this app's alarms. Force-stop
or clearing app data cancels Android's scheduled alarms. Reopen the app to re-arm
saved alarms after force-stop. Normal Android restarts re-arm alarms automatically.

SCOPE AND LIMITS
 - Keep-awake operates while this app is visible. It does not prevent an intentional
   press of the phone's power button and does not force the screen on over other apps.
 - Full-screen clock mode is implemented inside the app; no firmware changes needed.
 - Focus segments do not auto-chain: after one completes, dismiss the alert, then
   tap Skip for the next segment and Start when ready. Long break after four sessions.
 - Focus/countdown deadlines survive closing the app. After a reboot, future
   countdowns are restored; a countdown that expired while off is reported on reopen.
 - A stopwatch paused after a detected phone reboot retains its saved paused total.
 - One countdown runs at a time. No weather, home-screen widgets or cloud sync.
 - Sound/ringing, physical charging changes, MIUI background permissions and display
   wake behavior still require a real-device test. Browser tests do not prove those.
 - The app has not been installed on the user's phone by this build task.

BUILD FROM SOURCE (Windows)
Requires JDK 17, Node.js, Android SDK Platform 35, and Android Build-Tools 35.0.0.
Run build.ps1 with -JdkDir, -BuildToolsDir, -AndroidJar, -BuildDir, -ApkPath and
-KeyStore parameters to use your own toolchain locations. In this workspace the
script automatically locates the downloaded tools under work/toolchain.

This is a dependency-free native Java shell with an offline WebView UI. Android
AlarmManager, a broadcast receiver and a ringing foreground service handle alarms;
JavaScript is not relied on for background alarm delivery. The APK minimum SDK is
24 (Android 7), and target SDK is 28. It is locally signed, not Play Store published.
To publish on Play Store, update target SDK, permission handling and release signing
to meet the then-current Play requirements and re-test modern Android versions.

The first build creates a local signing key in work/stillclock-signing.jks. Keep it
if you want future builds to install as updates. The private key is deliberately
not included in the source archive. A newly generated key requires reinstalling.

BUILD-TOOL WORKAROUND
On this Windows host, native Android ZIP writers crash after emitting all local
entries but before writing the central directory. The build invokes repair-zip.cjs
only for that exact access-violation exit code. It rejects truncated entries, checks
every size and CRC32, verifies required APK resources/assets, and reconstructs only
the ZIP directory. Resource compilation is not bypassed. Java APK signing and
signature verification then validate the finished archive independently.

TESTS
 - node tests/core.test.cjs
 - Compile AlarmMath.java with tests/AlarmMathTest.java, then run AlarmMathTest.
 - tests/ui.test.cjs uses playwright-core and a fresh headless Brave profile. Adjust
   its executablePath and playwright-core module location for your own PC.
Full run results are in TEST-RESULTS.txt beside the APK.

LICENSE / REUSE
Original application: MIT License, see LICENSE.
Focus session and clock formatting are adapted from AlexWuYh/ScreenClock (MIT).
See third-party/NOTICES.txt for attribution and original upstream source files.
The adapted JavaScript also contains the upstream MIT license within the APK.

VERSION 1.1.0 CHANGES
 - Auto rotation respects Android rotation lock, including in desk mode.
 - Desk mode always shows large HH:MM:SS, fitted to the available width.
 - Date sits directly below time; next alarm gets a smaller side panel in landscape.
 - An original daily thought changes at local midnight (64-day rotating collection).
 - Update checks use https://github.com/kcharan31/still-clock/releases .
 - Checks run once per day while the app is open; can be disabled in Settings.
 - Downloads require confirmation, verify SHA-256, package, version and signing key,
   then open Android's installer. Silent installation is not attempted.
 - Internet and request-install permissions are used only by the updater.
 - Releases must contain StillClock.apk and StillClock.apk.sha256.
 - Publish future releases from the same local signing key to preserve updates.

VERSION 1.1.1 CHANGES
 - Entering full-screen desk mode always requests landscape, even with phone rotation locked.
 - Exiting desk mode restores the normal-screen orientation preference.
 - Daily quotes have a prominent DAILY QUOTE heading and larger text.
 - The bundled 64 original daily quotes change by local calendar day.
 - Versioned assets and disabled WebView resource caching prevent stale interface code after an update.

VERSION 1.2.0 CHANGES
 - Per-alarm tone, relative volume, gradual volume, vibration and ring duration.
 - Snooze intervals and limits, skip-next, math/typing/memory challenges and previews.
 - Optional wake-up confirmation rings again after dismissal; alarm history.
 - Persisted FIFO ringing and deferred alarms; sticky service recovery, reboot and app-update restoration.
 - Emergency stop is deliberate; Back and notification actions do not dismiss a challenge.
 - Added app-scoped Sectigo E46 and ISRG X1 roots for GitHub HTTPS on older Android.
 - Keep phone date/time correct. TLS/hostname verification and APK signing checks remain enabled.
 - Install this APK manually once if the old updater reports CertPathValidatorException.
 - Android 7/API 24 retained. Real Redmi idle/reboot/audio and on-device updater checks remain pending.
 - Movement/QR/photo missions are deferred until hardware testing is available.

VERSION 1.3.0 CHANGES
 - Low-power desk mode defaults on, including for existing installations.
 - Desk brightness is capped at 10%; 22:00–07:00 caps at 3% and uses a darker palette.
 - Normal clock wakes once per second, rather than polling ten times per second.
 - Hidden timer/focus controls and hidden analog clock are not repainted.
 - Paused/background WebView timers stop; native AlarmManager alarms are unchanged.
 - Rewritten original daily quotes rotate at local midnight, including while open.
 - Focus prompt removed entirely from full screen.
 - Full-screen next alarm only appears when due within seven hours; otherwise clock fills the width.
 - Overnight battery savings need measurement on the phone; display remains on.

Version 1.3.1: 64 short, original morning pep talks focused on rising and taking action, with the same local-midnight daily rotation.
