<p align="center">
  <img src="ikona/icon.png" width="120" alt="TubeAUTO icon" />
</p>

<h1 align="center">TubeAUTO</h1>

TubeAUTO shows YouTube and other web pages on your Android Auto car screen. It uses GeckoView,
the browser engine of Firefox, with uBlock Origin built in, so pages load without ads.

<p align="center">
  <a href="https://www.youtube.com/watch?v=DecWyfJ8mA4">
    <img src="screenshots/video_bmw.jpg" width="640" alt="Play video: TubeAUTO in a BMW" />
    <br />TubeAUTO in a BMW
  </a>
</p>

<p align="center">
  <a href="https://www.youtube.com/watch?v=mOyIUk1e9mo">
    <img src="screenshots/video_cupra.jpg" width="640" alt="Play video: TubeAUTO in a CUPRA" />
    <br />TubeAUTO in a CUPRA
  </a>
</p>

![TubeAUTO on the car screen](screenshots/car-youtube.jpg)

- YouTube (m.youtube.com) on the car screen, in the right scale for the car display
- Tap, scroll and pinch to zoom on the car screen, full-screen video, seek by tapping the progress bar
- Search with the car's on-screen keyboard (YouTube and Google open the results directly)
- Buttons on the car screen: BACK, HOME (YouTube), GOOGLE (google.com), EXIT
- Sound through the car speakers
- YouTube video settings on the phone (menu > Settings): captions / subtitles Off, On or as set by
  YouTube; quality Auto, 2160p, 1440p, 1080p, 720p, 480p or 360p
- Audio delay slider (menu > Settings): moves the sound from -3 s to +3 s in 0.1 s steps when sound
  and picture do not match in your car
- uBlock Origin built in, updated from the phone (menu > uBlock)
- Enabling in Android Auto from the app itself (needs Shizuku, see Install)
- Updating from the app (menu > Update)

Watch only when parked. While driving, keep your attention on the road. The driver alone is
responsible for following the traffic laws of their country.

## Screenshots

| Main screen | Menu | Settings | uBlock |
|---|---|---|---|
| <img src="screenshots/phone-main.jpg" width="200" alt="Main screen" /> | <img src="screenshots/phone-menu.jpg" width="200" alt="Menu" /> | <img src="screenshots/phone-settings.jpg" width="200" alt="Settings" /> | <img src="screenshots/phone-ublock.jpg" width="200" alt="uBlock" /> |

<img src="screenshots/android-auto-apps.png" width="600" alt="TubeAUTO in the Android Auto app list" />

## Download

Download the [latest TubeAUTO](../../releases/latest).

Requirements: Android 8.0 or higher, 64-bit ARM phone (arm64-v8a), Android Auto and
[Shizuku from Google Play](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api).

## Install

**Step-by-step guide with screenshots: [INSTALL.md](INSTALL.md)**

You need two apps: Shizuku and TubeAUTO.

1. Install [Shizuku from Google Play](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api).
2. Open Shizuku and start it with **Start via Wireless debugging** (Shizuku shows you how).
3. Download the [latest TubeAUTO](../../releases/latest), open it and tap **Install**.
4. Open TubeAUTO, tap **Enable in Android Auto**, allow what Android asks, then tap **Update**.
   The card shows **Ready**.
5. Connect the phone to the car and open **TubeAUTO** from the car's app list.

Shizuku is needed for step 4 and for updates from the app (see Updates).

<details>
<summary>Problems?</summary>

- **Shizuku does not start without a computer:** connect the phone by USB to a computer with
  [adb](https://developer.android.com/tools/releases/platform-tools), turn on USB debugging, open
  **Start by connecting to a computer** in Shizuku and run the command shown there.
- **"Enable in Android Auto" says Shizuku is not running:** start Shizuku again (step 2). Shizuku
  stops after every phone restart.
- **TubeAUTO is not in the car's app list:** on the phone open Android Auto settings >
  **Customize launcher** and turn TubeAUTO on. Check that the card in TubeAUTO shows **Ready**.
- **The car screen stays black:** briefly turn on the phone screen (press the power button once).

</details>

## Updates

**From the app (0.3.8 and newer):** start Shizuku (step 2), then in TubeAUTO open menu > **Update**,
tap **Check now**, **Download** and **Install**, and tap **Update** in the installer. TubeAUTO stays
enabled in Android Auto. About 600 MB of free space is needed during the update.

**By hand:** download the new APK from Releases and install it over the old one. Then open TubeAUTO
and do step 4 again (start Shizuku first, step 2), because installing the APK by hand removes the
Google Play mark and Android Auto hides the app until it is enabled again. The same applies to an
update from the app without Shizuku.

Settings, cookies and uBlock settings stay.

## Known issues

- Sometimes the car screen stays black after TubeAUTO starts. Briefly turn on the phone screen
  (press the power button once); the picture appears right away.
- Captions and quality from Settings are applied a few seconds after a video starts. Changes to
  them apply from the next video.

## Changes

See [CHANGELOG.md](CHANGELOG.md).

## Open source components

| Component | Author | License |
|---|---|---|
| GeckoView | Mozilla | Mozilla Public License 2.0 |
| uBlock Origin | Raymond Hill | GNU General Public License v3 |
| Android for Cars App Library | Google | Apache License 2.0 |
| Jetpack Compose, AndroidX | Google | Apache License 2.0 |
| Shizuku API | RikkaApps | Apache License 2.0 |
| UnknownAuto (install method) | GitMag | MIT License |
| Inter (font) | Rasmus Andersson | SIL Open Font License 1.1 |

## Disclaimer

TubeAUTO is provided "as is", without any warranty. The author accepts no liability for any damage
resulting from the use or misuse of the app - you use it at your own risk.

TubeAUTO is an independent app, not affiliated with, endorsed or sponsored by YouTube, Google or
Mozilla. YouTube, Google, Android and Android Auto are trademarks of Google LLC.

## License

© 2026 Tomasz Pieczara. TubeAUTO is free software, licensed under the
[GNU General Public License v3.0](LICENSE). Parts from other open source projects keep their own
licenses (see above).

## Contact

Bugs, ideas and questions: [Issues](../../issues) or tomasz.pieczara@gazeta.pl.
