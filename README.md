# GoreeCloud Dispatch

| Document control | Value |
| --- | --- |
| Internal document revision | rev.12 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-15T07:48:21+00:00 |
| Status | Development preview |

**Your links. Your apps. Your choice.**

Dispatch is an open-source, local-first universal link, file and application routing utility designed around native operating-system capabilities, user choice and privacy. The development branch introduces a native Android debug application for HTTP(S) links and eligible handler selection. No accepted release, service or deployment exists.

The first target is native Android (Kotlin and Jetpack Compose). Users will be able to choose compatible handlers, remember or reset preferences, define routing rules and inspect or clean supported links. Android's verified App Links, platform visibility and permission constraints apply; universal interception is not promised.

- [Roadmap](docs/ROADMAP.md)
- [Features](docs/FEATURES.md)
- [Objectives](docs/OBJECTIVES.md)
- [Security scope](SECURITY.md)

Licensed under Apache-2.0; see [LICENSE](LICENSE). No third-party code is imported. Independent deployments must use their own infrastructure, endpoints and credentials. Local routing must not require an account or server.

## 0.1.0-dev.2

The 0.1.0-dev.2 preview adds device-local exact-domain preferred apps, one-hour/day/permanent expiry, individual forgetting and confirmed reset. Preferences rank eligible apps but never auto-launch.

## 0.1.0-dev.3

The 0.1.0-dev.3 preview introduces Dispatch Lens: offline inspection and optional cleanup of queries containing only recognized tracking fields. Original remains selected by default.

## 0.1.0-dev.4

The 0.1.0-dev.4 preview adds Dispatch Studio: local exact-domain/path rules, priority, rule simulation and conflict warnings. No automatic launch.

## 0.1.0-dev.5

The 0.1.0-dev.5 preview adds single-file routing through the Android document picker for PDF, plain text, JPEG, PNG, WebP, MP3 and MP4. A selected application receives a temporary read-only URI grant.

## 0.1.0-dev.6

The 0.1.0-dev.6 preview adds Settings > Support, local bug-report composition, review and explicit Android share-sheet handoff. A test-only recipient and hosted fixture check selected document bytes and read-grant scope.

## 0.1.0-dev.7

The 0.1.0-dev.7 preview adds a four-step non-card first-use guide with progress, Back, Continue, Finish and Skip; a contextual dismissible tip, and Settings > View setup guide.

## 0.1.0-dev.8

The 0.1.0-dev.8 preview adds four local routing contexts: Personal, Family, Learning and Development. Each has separate remembered apps and Studio rules. Existing data remains in Personal.

## 0.1.0-dev.9

The 0.1.0-dev.9 preview accepts single supported content files from Android share and open-with flows, with explicit read permission, matching MIME declarations, and a fresh user-confirmed handler selection.

## 0.1.0-dev.10

The 0.1.0-dev.10 preview moves document provider metadata checks off the UI thread, shows progress, permits cancellation and limits waiting.

## 0.1.0-dev.11

The 0.1.0-dev.11 preview adds exact file-type application preferences, isolated by routing profile, with temporary expiry, manual override and removal.
