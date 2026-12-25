# Tapestry

Tap your metro card on your Android phone and see its balance, your trips and what the month cost.

**[Website](https://devnadeemashraf.github.io/tapestry/)** · **[Download the latest APK](https://github.com/devnadeemashraf/tapestry/releases/latest/download/tapestry.apk)**

<p>
<img src="docs/img/home.png" width="240" alt="Card screen with a 3D card stack and balance, sample data">
<img src="docs/img/trips.png" width="240" alt="Trip list, sample data">
<img src="docs/img/insights.png" width="240" alt="Monthly spending, sample data">
</p>
<p>
<img src="site/img/mood-soaring.png" width="240" alt="Widget with a happy kite, sample data">
<img src="site/img/mood-nervous.png" width="240" alt="Widget with a nervous kite, sample data">
<img src="site/img/mood-angry.png" width="240" alt="Widget with an angry kite, sample data">
</p>

## What it does

- Reads RuPay NCMC cards over NFC: balance, recent trips, fares and times.
- Keeps a history that outlasts the card's own short log.
- Finds top-ups by following the balance from trip to trip.
- Shows monthly spending, busiest days and regular routes.
- Estimates what the card discount saved you, 10% by default.
- Warns you before the balance runs out, if you want it to.
- Puts a kite on your home screen that gets nervous, then angry, as trips run out.
- Updates itself when you say so, without a new APK for most changes.
- Holds several cards in a 3D stack you can swipe, tilt and turn over.

It can't pay at a gate or add money. It goes online only to look for its own updates on GitHub, so your cards and trips never leave the phone. It stores the last four digits of a card, never the full number.

> **Status:** the card format isn't public. The reader follows community research and is tested against a simulated card. It hasn't been confirmed on a real card yet. If yours doesn't read, open Settings, copy the scan report and [open an issue](https://github.com/devnadeemashraf/tapestry/issues).

## How it's built

Kotlin, Jetpack Compose and Material 3, with Room and DataStore.

| Module | Job |
|---|---|
| [`:ncmc`](ncmc) | Speaks to the card and decodes it. Plain Kotlin, no Android |
| [`:core`](core) | Turns gate taps into trips, top-ups and insights. Defines the ports storage must fill |
| [`:updates`](updates) | Finds, checks, installs and rolls back updates. The only code that goes online |
| [`:data`](data) | Room and DataStore behind those ports |
| [`:app`](app) | Compose screens, the 3D card, the widget, NFC and wiring |
| [`site`](site) | Landing page: HTML, CSS and JavaScript with no build step |

Boundaries are enforced by the build and by architecture tests. The reader is fuzzed with 20,000 damaged replies and mutation tested, and every store passes one shared contract test.

- [Engineering design](docs/EDD.md) and [decision records](docs/decisions)
- [Card format](docs/CARD_FORMAT.md)
- [How to work on it](CONTRIBUTING.md)

## Build it

You need JDK 21 and the Android SDK.

```
./gradlew :app:installDebug
./gradlew verify
```

`verify` runs formatting, static analysis, every test, coverage and Android lint.

## Release it

1. Once only, from the project folder, run `powershell -ExecutionPolicy Bypass -File scripts\new-signing-key.ps1 -Name "Your Name"`. It creates the signing key and saves it as Actions secrets.
2. For each version, follow [Publishing](CONTRIBUTING.md#publishing). The build says whether a change can go out over the air.

GitHub Actions tests the code, builds and signs the APK, records where it was built and publishes the release. To check a download:

```
gh attestation verify tapestry.apk --repo devnadeemashraf/tapestry
```

## Licence

[MIT](LICENSE). Third-party work is listed in [licenses](licenses/README.md).

Tapestry is an independent project. It isn't affiliated with RuPay, NPCI, any bank or any metro.
