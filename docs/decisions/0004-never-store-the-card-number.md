# Recognise a card without storing its number

Status: accepted, 2026-12-25

## Context and problem

A second scan has to find the same card, but a stored card number is a liability.

## Considered options

1. Store the number encrypted
2. Store a plain hash
3. Store an HMAC keyed with a random secret made at install

## Decision outcome

Option 3, plus the last four digits for display. Encryption still keeps the number. Card numbers are few enough that a plain hash can be guessed.

## Consequences

- Good: the database is useless for recovering a number without the secret.
- Bad: reinstalling makes a new secret, so history starts again.
- Limit: the secret sits in the app's private storage, so a rooted phone exposes both.
