# Handoff

Stage: ship · Mode: mvp-first · Baseline: existing

## In progress
1.1.0: low-balance warnings, the widget, and updates inside the app.

## Fix first
None.

## Questions for the human
- Does a real NCMC card read correctly? Everything so far ran against a simulated card.
- Does a real phone load a patch, restart into it and show the new version? The first patch after 1.1.0 is that test.

## Gotchas
- Screens are drawn on the JVM, so NFC, system bars, gestures, motion, the widget in a launcher and patch loading have not been seen running.
- Debug builds never patch themselves. Test updates with a signed release build.
- `variant.androidResources.aaptAdditionalParameters` ignores `addAll()` without a word. Use `set()`.
- Inside a Compose draw block, `center` means the canvas centre. Name your own points something else.
- After the first confirmed scan, remove the "Early version" line from `site/index.html` and the status note in `README.md`.

## Next
Tag `v1.1.0`, install it by hand once, then ship the next fix as `v1.1.1` over the air.
