<img src="screenshots/icon-512.png" width="96" alt="">

# Go

A game of Go on a 9x9 board, against GNU Go or with two people sharing one device. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 11 or later.

| | | | |
|---|---|---|---|
| ![A game in progress](screenshots/1-playing.png) | ![A hint](screenshots/2-hint.png) | ![Setting up a game](screenshots/3-new-game.png) | ![The score](screenshots/4-result.png) |

## Features

- **Opponents:** GNU Go at two strengths, or another person, pass-and-play.
- **Handicap:** 2 to 5 stones, to make a fair game.
- **No stray stones:** tap to preview, tap again to place.
- **Hints and take-backs:** ask what the engine would play, or undo a move.
- **Problems:** set up a position from a book and play it out.
- **Scoring:** two passes end the game, and dead stones are marked.
- **Keeps your place:** the game is still there after the phone is turned off.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Good to know

- The board is 9x9 only.

## Install

Download [kuroban.apk](https://github.com/wanderwildwood/kuroban/releases/latest/download/kuroban.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

The app asks for no permissions and has no network, so nothing leaves the phone. No account, no ads and no tracking. The full list is in the [privacy policy](PRIVACY.md).

## Building

Needs the Android SDK, plus the NDK and a C compiler to rebuild the engine.

```
./engine/build-gnugo.sh     # only needed if the bundled libgnugo.so is missing or stale
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

Written from scratch, with Mudita's [MMD](https://github.com/mudita/MMD). The engine is [GNU Go](https://www.gnu.org/software/gnugo/), Copyright 1999-2009 Free Software Foundation, Inc., GPL version 3 or later; its source is in `engine/` ([notes](engine/README.md)). To learn the small board, read [*81 Little Lions*](https://archive.org/details/81LittleLions) by Immanuel deVillers, free online and not part of the app.

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
