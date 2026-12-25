# Tapestry engineering design

The one document to read before changing the code. Decisions with lasting consequences have their own records in [decisions](decisions).

## 1. Goals and non-goals

**Goals**

- Tap a RuPay NCMC card and see its balance, trips, spending and estimated savings.
- Keep a longer history than the card does.
- Work offline, always, and make that checkable rather than promised.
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
  tag[Version tag] --> actions[GitHub Actions] --> release[Signed APK on GitHub Releases]
  site[Landing page on GitHub Pages] --> release --> rider
```

There is no server. The app has no internet permission.

## 3. Modules and dependency rules

```mermaid
flowchart TD
  app[":app<br/>screens, view model, NFC, wiring"] --> core
  app --> data[":data<br/>Room and DataStore"]
  data --> core[":core<br/>rules, use cases, ports"]
  core --> ncmc[":ncmc<br/>card protocol"]
```

| Module | Job | Start reading at | May depend on |
|---|---|---|---|
| `:ncmc` | Speak to a card and decode it. Plain JVM | `NcmcReader`, `CardChannel` | Nothing |
| `:core` `domain` | Trips, top-ups, insights, station names, money | `TimelineBuilder`, `Insights` | `:ncmc` types |
| `:core` `wallet` | What a rider can do, and the ports it needs | `Wallet`, `CardStore`, `Settings` | `domain`, `:ncmc` |
| `:data` | Implements the ports | `RoomCardStore`, `DataStoreSettings` | `:core` |
| `:app` `nfc` | Offers the phone's reader as a `CardChannel` | `CardReaderMode` | `presentation`, `:ncmc` |
| `:app` `presentation` | Screen state and scan outcomes | `AppViewModel` | `:core` |
| `:app` `ui` | Compose screens. State in, callbacks out | `TapestryApp` | `presentation`, `:core` |
| `:app` root | Builds the object graph | `AppContainer` | Everything |

How the rules are enforced:

- `:ncmc` and `:core` are JVM modules, so Android code there does not compile.
- `:data` keeps its database types `internal`.
- `ArchitectureTest` checks the rest on compiled code: who may use storage, no cycles, screens never touch NFC, nothing opens a network connection.

## 4. Contracts

- **`CardChannel`**: one command in, one raw reply out. Implemented by Android's `IsoDep` and, in tests, by `FakeCard`.
- **`CardStore`**: defined by `CardStoreContract`. The Room store and the in-memory fake run the same tests, so tests that use the fake can be trusted.
- **`Settings`**: the discount and a per-install secret.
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
| Data leaves the phone | No internet permission, backups off | CI fails if the permission appears |
| The app changes or spends from a card | Only SELECT, GET PROCESSING OPTIONS and READ RECORD can be built | `only ever sends read commands` |
| A malicious card crashes the app | Length-checked parsing, one failure path | `HostileCardTest` |
| A shared scan report identifies a card | Reports hold names, sizes and status codes | `diagnostics never contain the card number` |
| Tampered build or action | Actions pinned by commit, signed APK, provenance record | `release.yml` |

The device itself is trusted. A rooted or unlocked phone can read the app's files, which contain trip history but no card number.

## 7. Budgets

| Budget | Limit | Checked by |
|---|---|---|
| APK size | 5 MB | CI |
| Coverage of `:ncmc` and `:core` | 90% of lines | Kover |
| Deliberate bugs caught in `:ncmc` | 80% | Pitest |
| Text contrast on cards | 4.5 to 1 | `ContrastTest` |
| Card read | Two seconds held still | By hand, not measured yet |

## 8. Testing

New behaviour starts with a failing test, at the lowest level that can show it.

| Level | Where | What |
|---|---|---|
| Unit | `:ncmc`, `:core` | Decoding, rules, use cases |
| Fuzz | `HostileCardTest` | 20,000 random and damaged replies |
| Contract | `CardStoreContract` | Every store behaves the same |
| Architecture | `ArchitectureTest` | Section 3 |
| App | `LaunchTest`, `ScanFailureTest` | The real activity and database, and scan errors |
| Screens | `ScreenshotTest` | Every screen drawn, light, dark, large text and tablet |

Not covered automatically: a real card, NFC hardware and motion.

## 9. Delivery

`./gradlew verify` runs every pull-request check locally. CI runs the same tasks. A tag like `v1.2.3` builds, signs and publishes. If a release is bad, fix it and publish a higher version, because Android will not install an older one over it.

## 10. Assumptions and trade-offs

- The card format comes from community research and has not been confirmed on a real card. The scan report exists to close that gap.
- Top-ups are inferred. A top-up and a ride that cancel out between two scans go unseen.
- Lucknow's gates are not mapped, so riders name each one once.
- detekt is an alpha, because the stable version does not support this Kotlin release. It only runs at build time.
