# Patch the app with a whole APK and Android's own loading hooks

Status: accepted, 2026-12-25

## Context and problem

An edit should reach the installed app by download and restart, with a new install only when the client itself changes.

## Considered options

1. Rewrite the screens in a runtime with built-in updates, such as React Native or Flutter with Shorebird
2. A hot-fix framework that swaps methods through private Android internals
3. Download the full APK and open Android's installer every time
4. Load the new APK's code and resources from private storage, through `AppComponentFactory` and `ResourcesLoader`

## Decision outcome

Option 4. Both hooks are public APIs, so there is nothing to break with a new Android version. The APK is about 2 MB, so sending all of it is simpler than sending differences, and each release has one file, one signature and one checksum.

Code from an APK that isn't installed has limits. Android reads the manifest, the widget's layout, icons and themes from the installed APK. `client/` records those, and `checkClient` fails when one changes. Resource IDs are frozen, so a number means the same thing in both APKs.

## Consequences

- Good: screens, rules, text and pictures all update, and a rollback is deleting a file.
- Good: whether something needs a new client is decided by the build, not by memory.
- Bad: works from Android 11. Older phones are sent to the APK.
- Bad: not allowed on Google Play.
- Bad: starts are a little slower until Android compiles the patch in the background.
- Bad: `PatchFactory` and `PatchFolder` run from the installed APK, so a bug there needs a new client.
