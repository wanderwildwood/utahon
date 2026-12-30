<img src="screenshots/icon-512.png" width="96" alt="">

# Songbook

Chords, words and tablature, saved from a page or typed in, and played from without a connection. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 11 or later.

| | | | |
|---|---|---|---|
| ![The songs](screenshots/1-songs.png) | ![A song](screenshots/2-song.png) | ![A chord](screenshots/3-chord.png) | ![The chord book](screenshots/4-chords.png) |

## Features

- **Save a song:** share its page to Songbook, or type or paste it in.
- **Chord boxes:** press a chord to see it, for guitar, ukulele, mandolin or five-string banjo.
- **Transpose:** move every chord up or down.
- **Auto scroll:** move line by line at your speed, or turn pages with a Bluetooth pedal.
- **Artists and setlists:** songs sorted by who they are by, or in the order you play them.
- **Print and export:** print a song, save a PDF, or save everything to a file.
- **Sync:** optional, with your own Nextcloud.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- A page with no sheet as text, such as official tabs, cannot be saved. There is no search of the web and no sound.
- Uninstalling removes your songs, so save them to a file first if you want them.
- A saved page is for your own use. The song stays its writers', and the sheet whoever wrote it out.

## Install

Download [utahon.apk](https://github.com/wanderwildwood/utahon/releases/latest/download/utahon.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

It goes online only to fetch a song page you give it, and to sync with your Nextcloud once you sign in. Nothing about you is sent to the developer. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

Built with Mudita's [MMD](https://github.com/mudita/MMD) design system. Icons are from Material Symbols (Apache 2.0).

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
