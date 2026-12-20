# Changelog

## 0.3.8 (2026-12-20)

- Update from the app: menu > **Update** checks the latest release on GitHub, shows what changed,
  downloads the APK and starts the installer. The file is installed only when its checksum, package
  name, version and signature match.
- With Shizuku running, the update is installed so that TubeAUTO stays enabled in Android Auto.
  Without Shizuku, tap **Enable in Android Auto** after the update.
- TubeAUTO connects to GitHub only when you tap **Check now** or **Download**.
- This version has to be downloaded by hand once; later versions can be installed from the app.

## 0.3.7 (2026-12-20)

- Settings > YouTube video > **Audio delay**: a slider from -3 s to +3 s in 0.1 s steps for cars
  where sound and picture do not match. Plus plays the sound later, minus plays it earlier,
  0 (default) changes nothing. It works during a video; with minus the video reloads for a moment.
- About > Terms of use: driver responsibility, no warranty, no affiliation with YouTube, Google or
  Mozilla.

## 0.3.6 (2026-11-19)

- Enable in Android Auto from the app: the main screen has an **Android Auto** card with the
  button **Enable in Android Auto** (uses Shizuku). Android Auto 18 shows apps of this type only
  when they come from Google Play; the separate installer app and the Android Auto "Unknown
  sources" option are no longer needed.
- Settings > YouTube video: captions / subtitles (Off, On, YouTube) and quality (Auto, 2160p,
  1440p, 1080p, 720p, 480p, 360p) for every video on the car screen.
- Car screen buttons are now BACK, HOME (YouTube), GOOGLE (google.com) and EXIT. Reload removed.
- Search on Google with the car keyboard opens the results directly. On other pages the typed
  text is entered when the page is back on the car screen (before, it could get lost).
- Page theme setting removed: choose dark or light in YouTube itself (YouTube settings >
  General > Appearance).
- About > Licenses: Shizuku API (Apache 2.0) and UnknownAuto (MIT) added.

## 0.3.0 (2026-11-18)

First release.

- YouTube and other web pages on the Android Auto car screen (GeckoView engine).
- Tap, scroll and pinch to zoom, full-screen video, seek by tapping the progress bar.
- Search with the car's on-screen keyboard.
- Car screen buttons: Back, Home, Reload, Exit.
- Sound through the car speakers.
- uBlock Origin built in, updated from the phone.
- Page theme: Dark, Light or System.
