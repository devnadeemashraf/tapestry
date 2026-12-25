# Go online for updates and nothing else

Status: accepted, 2026-12-25. Replaces the offline half of [0003](0003-offline-and-read-only.md).

## Context and problem

Fixes should reach phones without a trip to GitHub and a new APK each time. That needs the internet permission, which 0003 ruled out so that people could check the privacy promise themselves.

## Considered options

1. Stay offline and keep asking riders to look for new APKs
2. A separate updater app
3. Internet access for updates only, with the limit enforced in code

## Decision outcome

Option 3. The promise becomes: the app only contacts GitHub for updates, and card data never leaves the phone. It stays checkable. `GitHubReleases` is the only class that may open a connection, it lives in a module that can't see card code, and tests fail if either stops being true.

Looking for a version happens when the app opens and can be turned off. Downloading, installing and restarting each wait for a tap.

## Consequences

- Good: fixes reach riders in a minute.
- Bad: the claim now rests on the source and its tests, not on a missing permission anyone can see in the APK.
- Bad: GitHub sees the phone's IP address when it looks for an update. The request carries nothing else about the phone.
