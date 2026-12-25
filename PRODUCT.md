# Product

<!-- impeccable:product-schema 1 -->

## Platform

android

## Stack
Delegated: native Kotlin, Jetpack Compose, Material 3, because the product depends on direct ISO-DEP NFC access. The landing page is static HTML/CSS/JS on GitHub Pages.

## Users
People who ride Indian metros on a RuPay NCMC (National Common Mobility Card) from any issuer. They tap in and out most days and want to know what is left on the card and where the money went. First user: the author, a Lucknow Metro rider with an Airtel Payments Bank card. Secondary: recruiters and engineers reviewing the project.

## Product Purpose
Tap an NCMC card on the phone to see its balance, trips, spending and what the NCMC discount has saved. Success: a rider can answer "how much is left?" in one tap and "what did this month cost me?" at a glance.

## Positioning
Reads the physical card directly over NFC and keeps a history that outlives the card's own short log. No account, no server, no bank login.

## Operating Context
Used one-handed, standing, at a gate, on a platform or in a train. Top-ups happen in the issuer's app; the user then taps the card on Tapestry to refresh.

## Capabilities and Constraints
- Reads a card; never writes to it, never adds money, never acts as the card at a gate.
- What an NCMC card exposes varies by issuer and is not yet confirmed on real hardware. Unreadable fields are shown as unknown, never guessed.
- Station names may not be on the card. Riders can tag a trip's stations.
- Savings are an estimate from a user-adjustable discount, 10% by default (Lucknow Metro's NCMC discount).
- Multiple cards. Data stays on the device.
- Full card number is never stored; last four digits only.
- The balance is only known at a scan. Between scans, trips left are an estimate.
- Updates never download, install or restart by themselves.
- Terms: card, balance, trip, top-up, scan, update.

## Brand Commitments
- Name: Tapestry (tap; each tap is a thread).
- User's references: CRED for craft level, a 3D card model with card info, a swipeable stack of cards. Material 3 as in current Android.

## Evidence on Hand
No users, reviews, ratings or press. Demonstration data must be labelled as sample. Not affiliated with NPCI, RuPay, UPMRC or any bank.

## Product Principles
1. The card is the hero; balance answers first.
2. Never invent a number. Label estimates.
3. A scan is the only chore.
4. Private by construction: only the updater goes online, and it can't see card data.

## Accessibility & Inclusion
WCAG AA contrast, TalkBack labels, 48dp targets, font scaling, Remove animations honoured.
