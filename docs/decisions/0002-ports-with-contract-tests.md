# Put storage behind a port that is defined by tests

Status: accepted, 2026-12-25

## Context and problem

Use cases need storage. Testing them against Room is slow, and a hand-written fake can quietly behave differently from the real thing.

## Considered options

1. Use Room directly everywhere
2. Mock the store in each test
3. A `CardStore` port, a fake, and one contract test suite that both must pass

## Decision outcome

Option 3. `CardStoreContract` is the definition of the port. A new store is finished when it passes.

## Consequences

- Good: use-case tests run in milliseconds and still mean something.
- Good: one query now returns a card with its taps, so a screen never shows half an update.
- Bad: a new store method needs a contract test, a fake and a Room version.
