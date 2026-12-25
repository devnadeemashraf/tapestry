# Working on Tapestry

Read [docs/EDD.md](docs/EDD.md) first. It has the modules, the rules between them and the reasons.

## Set up

You need JDK 21 with `JAVA_HOME` pointing to it, and the Android SDK. Then turn on the git hooks once:

```
git config core.hooksPath .githooks
```

## The loop

1. Write a test that fails for the right reason, in the lowest module that can show the problem.
2. Make it pass with the least code.
3. Tidy up while it stays green.
4. Run `./gradlew verify`.

| Command | Does |
|---|---|
| `./gradlew verify` | Everything a pull request must pass, except mutation tests |
| `./gradlew :app:checkClient` | Says whether a change can go out over the air |
| `./gradlew spotlessApply` | Fixes formatting |
| `./gradlew detekt` | Static analysis, including Compose rules |
| `./gradlew koverHtmlReport` | Coverage report |
| `./gradlew :ncmc:pitest` | Plants small bugs in the reader and checks that tests catch them |
| `./gradlew :app:testDebugUnitTest -Proborazzi.test.record=true` | Draws every screen to `app/build/outputs/roborazzi` |

## Publishing

1. Add a `## 1.1.1` section to `CHANGELOG.md`. Riders read those lines in the app.
2. Merge to `main` once CI is green.
3. Tag it: `git tag v1.1.1`, then `git push origin v1.1.1`.

Phones find it the next time the app is opened. Whether they patch themselves or ask for the APK depends on `client/client.properties`:

| `checkClient` says | What to do |
|---|---|
| Nothing | Keep the client version. It goes out over the air |
| New resources need a fixed ID | Run `./gradlew :app:freezeIds` and commit. It still goes out over the air |
| This change can't reach phones over the air | Set `version` in `client/client.properties` to the version you will tag, then run `./gradlew :app:freezeClient` and commit |

The last one covers the manifest, permissions, the widget's layout file, the launcher icon, native libraries, the database schema and the patch loader itself. Everything else, such as screens, rules, text, pictures, the kite and what the widget shows, goes over the air.

## House rules

- Commits follow [Conventional Commits](https://www.conventionalcommits.org). A hook checks the first line.
- A change to a stored table needs a new schema version, a migration and a test.
- A new `CardStore` or `Settings` method starts in its contract test.
- Never commit a real card number or an unedited card dump, even in a test.
- A lasting decision gets a short record in `docs/decisions`.

## Reporting a card that doesn't read

Open Settings in the app, copy the scan report and paste it into an issue with your bank and metro. The report has no card number in it.
