# Split the app into four modules

Status: accepted, 2026-12-25

## Context and problem

The card reader, the money rules, storage and screens all lived in one Android module. Nothing stopped a screen from querying the database, and rules could only be tested alongside Android.

## Decision drivers

- Boundaries should fail the build, not rely on memory.
- Tests of the reader and the rules should take seconds.
- One developer has to be able to hold it all in mind.

## Considered options

1. One module with packages
2. Four modules by role: `:ncmc`, `:core`, `:data`, `:app`
3. A module per feature

## Decision outcome

Option 2. Option 1 enforces nothing. Option 3 pays off with several teams or slow builds, and Tapestry has neither.

## Consequences

- Good: `:ncmc` and `:core` cannot use Android, and `:ncmc` can be reused elsewhere.
- Good: storage can be replaced without touching rules or screens.
- Bad: four build files. Rules between packages inside `:app` still need `ArchitectureTest`.
