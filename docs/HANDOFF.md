# Handoff

Stage: ship · Mode: mvp-first · Baseline: existing

## In progress
None.

## Fix first
None.

## Questions for the human
- Does a real NCMC card read correctly? Everything so far ran against a simulated card.

## Gotchas
- Screens are drawn on the JVM, so NFC, system bars, gestures and motion have not been seen running.
- Inside a Compose draw block, `center` means the canvas centre. Name your own points something else.
- After the first confirmed scan, remove the "Early version" line from `site/index.html` and the status note in `README.md`.

## Next
Run `scripts/new-signing-key.ps1`, then tag `v1.0.0`.
