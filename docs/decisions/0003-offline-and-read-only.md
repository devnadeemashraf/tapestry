# Stay offline and never write to a card

Status: accepted, 2026-12-25. The offline half is replaced by [0006](0006-online-for-updates-only.md). Reading only still stands.

## Context and problem

Tapestry handles a payment card. People have no reason to trust an app from the internet with one.

## Considered options

1. Online features such as sync and crash reports, with a privacy policy
2. No internet permission and no command that can change a card

## Decision outcome

Option 2. Anyone can check it: the manifest has no internet permission, and `Apdu` has three builders that all read. CI and tests keep both true.

## Consequences

- Good: the promise can be verified and does not depend on trust.
- Bad: no crash reports. Riders copy a scan report by hand, and it leaves out the card number.
- Bad: no update notice inside the app.
