<img src="screenshots/icon-512.png" width="96" alt="">

# Level

A spirit level in black and white, with nothing on the screen but the instrument. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 12 or later.

| | | | |
|---|---|---|---|
| ![Flat](screenshots/1-flat.png) | ![Both ways at once](screenshots/2-surface.png) | ![Level in dark mode](screenshots/3-dark.png) | ![Settings](screenshots/4-settings.png) |

## Features

- **Any position:** a bullseye lying flat, a tube stood on any edge.
- **Degrees or percent:** press the number to swap.
- **Calibrate:** set each way of holding the phone separately.
- **Sound and buzz:** know it is level without seeing the screen.
- **Clear reading:** it says "Level" only when it is.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- A phone is not a machinist's level. Calibrate against something you trust, and treat the last digit as a hint.

## Install

Download [mizumori.apk](https://github.com/wanderwildwood/mizumori/releases/latest/download/mizumori.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

The app has no internet permission. Its one permission is for the vibration buzz, and nothing is sent anywhere. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

After [Level](https://github.com/avianey/Level) by Antoine Vianey (2014) and the [Bubble](https://github.com/woheller69/level) fork by woheller69, whose orientation math this carries. Interface rebuilt with Mudita's [MMD](https://github.com/mudita/MMD), icons from [Material Symbols](https://fonts.google.com/icons) (Apache 2.0).

[GPL-3.0-or-later](LICENSE), as the work it derives from. Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
