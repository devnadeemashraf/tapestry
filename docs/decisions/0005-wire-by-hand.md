# Wire objects by hand

Status: accepted, 2026-12-25

## Context and problem

Something has to connect adapters to use cases.

## Considered options

1. Hilt
2. Koin
3. A small `AppContainer` class

## Decision outcome

Option 3. The graph has five objects and one screen model. A framework would add a plugin and generated code to save about ten lines.

## Consequences

- Good: the whole graph is visible in one file and checked by the compiler.
- Revisit when there are several view models with different lifetimes.
