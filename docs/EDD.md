# Tapestry engineering design

The one document to read before changing the code. Decisions with lasting consequences have their own records in [decisions](decisions).

## 1. Goals and non-goals

**Goals**

- Tap a RuPay NCMC card and see its balance, trips, spending and estimated savings.
- Keep a longer history than the card does.
- Keep card data on the phone, and make that checkable rather than promised.
- Warn before the balance runs out.
- Fix and improve the installed app without a new APK, but only when the rider says so.
- Survive any card: a strange reply ends in a clear message.

**Non-goals**

- Paying at a gate, adding money, or writing anything to a card.
- Accounts, sync, analytics or ads.
- iOS, which does not let apps read these cards freely.

## 2. System

```mermaid
flowchart LR
  rider([Rider]) --> app[Tapestry on Android]
  card[(NCMC card)] -- NFC, read only --> app
  app --> disk[(Private storage on the phone)]
  release -- "update feed and patch, when asked" --> app
  tag[Version tag] --> actions[GitHub Actions] --> release[Signed APK on GitHub Releases]
  site[Landing page on GitHub Pages] --> release --> rider
```

There is no server of ours. The app goes online for one thing: fetching its own updates from GitHub Releases.

## 3. Modules and dependency rules

```mermaid
flowchart TD
  app[":app<br/>screens, view model, NFC, wiring"] --> core
  app --> data[":data<br/>Room and DataStore"]
  data --> core[":core<br/>rules, use cases, ports"]
  core --> ncmc[":ncmc<br/>card protocol"]
  app --> updates[":updates<br/>feed, download, patch folder"]
```

| Module | Job | Start reading at | May depend on |
|---|---|---|---|
| `:ncmc` | Speak to a card and decode it. Plain JVM | `NcmcReader`, `CardChannel` | Nothing |
| `:core` `domain` | Trips, top-ups, insights, station names, money | `TimelineBuilder`, `Insights` | `:ncmc` types |
| `:core` `wallet` | What a rider can do, and the ports it needs | `Wallet`, `CardStore`, `Settings` | `domain`, `:ncmc` |
| `:core` `mood` | How the kite feels, what it says, when to warn | `Moods`, `Alerts`, `Lines` | `domain`, `wallet` |
| `:updates` | Finds, downloads, installs and rolls back updates. Plain JVM. The only module that goes online | `Updater`, `Release`, `PatchFolder` | Nothing |
| `:data` | Implements the ports | `RoomCardStore`, `DataStoreSettings` | `:core` |
| `:app` `nfc` | Offers the phone's reader as a `CardChannel` | `CardReaderMode` | `presentation`, `:ncmc` |
| `:app` `presentation` | Screen state and scan outcomes | `AppViewModel` | `:core` |
| `:app` `ui` | Compose screens. State in, callbacks out | `TapestryApp` | `presentation`, `:core` |
| `:app` `mascot` | Draws the kite and the widget on a plain canvas | `Mascot`, `WidgetPainter` | `mood`, `domain`, `wallet` |
| `:app` `companion` | The widget, the notification and their wake-ups | `KiteCompanion` | `mascot`, `:core` |
| `:app` `update` | Runs a patch, checks its signature, restarts the app | `PatchFactory`, `Patches` | `:updates` |
| `:app` root | Builds the object graph | `AppContainer` | Everything |

How the rules are enforced:

- `:ncmc` and `:core` are JVM modules, so Android code there does not compile.
- `:data` keeps its database types `internal`.
- `ArchitectureTest` checks the rest on compiled code: who may use storage, no cycles, screens never touch NFC, only `GitHubReleases` opens a network connection, updates know nothing about cards.

## 4. Contracts

- **`CardChannel`**: one command in, one raw reply out. Implemented by Android's `IsoDep` and, in tests, by `FakeCard`.
- **`CardStore`**: defined by `CardStoreContract`. The Room store and the in-memory fake run the same tests, so tests that use the fake can be trusted.
- **`Settings`**: what the rider chose, and a per-install secret. Defined by `SettingsContract`.
- **`update.properties`**: published with every release. `Release.parse` refuses anything unexpected.
- **The client contract**, in `client/`: everything Android reads from the installed APK, so a patch can't change it. See section 9.
- **Money** is whole paise in a `Long`. **Time** is Indian local time, because that is what gates write.
- The card's byte layout is in [CARD_FORMAT.md](CARD_FORMAT.md).

## 5. Data

| Table | Key | Notes |
|---|---|---|
| `cards` | Keyed hash of the card number | Last four digits, name, design, balance, scan time |
| `taps` | Card, time, gate, kind | Append only. Scanning again adds only new rows |
| `station_tags` | Operator, terminal | The rider's own names |

Trips, top-ups and insights are never stored. They are worked out from taps, so a better rule improves old history too. The schema is exported to `data/schemas`. Any change needs a new version, a migration and a migration test.

## 6. Security and privacy

| Risk | Control | Proof |
|---|---|---|
| Card number leaks from the phone | Only an HMAC-SHA256 of it, keyed per install, and four digits are stored | `the card number never reaches the disk` |
| Data leaves the phone | One class may use the network and it can't see card code. Backups off, fixed permission list | `only the update source goes online`, `updates know nothing about cards`, CI |
| A fake or damaged update runs | HTTPS, SHA-256, then the signing certificate, app, version and client must match the installed app | `an unsigned or foreign file is never installed` |
| A bad update stops the app opening | Three starts that don't settle drop the patch and bring back the installed app | `PatchFolderTest` |
| The app changes or spends from a card | Only SELECT, GET PROCESSING OPTIONS and READ RECORD can be built | `only ever sends read commands` |
| A malicious card crashes the app | Length-checked parsing, one failure path | `HostileCardTest` |
| A shared scan report identifies a card | Reports hold names, sizes and status codes | `diagnostics never contain the card number` |
| Tampered build or action | Actions pinned by commit, signed APK, provenance record | `release.yml` |

The device itself is trusted. A rooted or unlocked phone can read the app's files, which contain trip history but no card number.

## 7. Budgets

| Budget | Limit | Checked by |
|---|---|---|
| APK size | 5 MB | CI |
| Coverage of `:ncmc`, `:core` and `:updates` | 90% of lines | Kover |
| Deliberate bugs caught in `:ncmc` | 80% | Pitest |
| Text contrast on cards | 4.5 to 1 | `ContrastTest` |
| Card read | Two seconds held still | By hand, not measured yet |

## 8. Testing

New behaviour starts with a failing test, at the lowest level that can show it.

| Level | Where | What |
|---|---|---|
| Unit | `:ncmc`, `:core`, `:updates` | Decoding, rules, use cases, updates against a local web server |
| Fuzz | `HostileCardTest` | 20,000 random and damaged replies |
| Contract | `CardStoreContract` | Every store behaves the same |
| Architecture | `ArchitectureTest` | Section 3 |
| App | `LaunchTest`, `ScanFailureTest`, `UpdateFlowTest`, `KiteCompanionTest` | The real activity and database, scan errors, update steps, widget and notification |
| Screens | `ScreenshotTest` | Every screen drawn, light, dark, large text and tablet |

Not covered automatically: a real card, NFC hardware, motion, and a patch being loaded by a real phone.

## 9. Delivery

`./gradlew verify` runs every pull-request check locally. CI runs the same tasks. A tag like `v1.2.3` builds, signs and publishes one APK. That APK is used in two ways:

- **Patch.** A phone on the same client downloads it into private storage. At the next start `PatchFactory` puts its code and resources in front of the installed ones.
- **New client.** When `client/client.properties` names a new version, every phone needs the APK installed the normal way. So do phones older than Android 11.

`./gradlew :app:checkClient` decides which one a change is, by comparing the build with `client/`. How to publish each kind is in [CONTRIBUTING.md](../CONTRIBUTING.md).

If a release is bad, fix it and publish a higher version, because neither path goes backwards.

## 10. Assumptions and trade-offs

- The card format comes from community research and has not been confirmed on a real card. The scan report exists to close that gap.
- Top-ups are inferred. A top-up and a ride that cancel out between two scans go unseen.
- Lucknow's gates are not mapped, so riders name each one once.
- The balance is only known at a scan. Between scans, trips left are estimated from the last four weeks of riding.
- Patched code isn't compiled ahead of time at first, so the first few starts after an update can be slower.
- Google Play doesn't allow apps that load their own code. Tapestry is published on GitHub, so this only matters if that changes.
- detekt is an alpha, because the stable version does not support this Kotlin release. It only runs at build time.
