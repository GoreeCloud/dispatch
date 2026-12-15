# Dispatch features

| Document control | Value |
| --- | --- |
| Internal document revision | rev.12 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-15T07:48:21+00:00 |
| Status | Development preview |

## Implemented

Development preview: bounded HTTP(S) link parsing, exact-host/path rule evaluation in memory, deterministic eligible handler resolution, explicit chooser and scoped Android VIEW/SEND intake. The app has no Internet permission. Persistent rules, file routing, cleaning, integration and runtime qualification remain outstanding.

## Planned

- Native app chooser, supported links and deep links, user-granted file/MIME routing, share-menu intake, one-time choice and remembered or temporary defaults.
- Deterministic rules by host, path, type and profile; optional time and trustworthy source context. Visual rule builder, conflict preview and dry run (Studio).
- Local link parsing, tracking cleanup, original/cleaned comparison and consented bounded inspection (Lens); supported privacy-friendly rewrites and browser modes.
- Profiles, reasoned routing diagnostics (Explain), compatible handler fallback (Fallback), and explicitly enrolled device handoff (Relay).
- Versioned export/import, rollback, accessible UI, searchable settings, support and build provenance; ordinary routing offline.
- Optional qualified ecosystem integrations, scoped CLI/API/MCP/SDK, extensions and optional AI-assisted rule drafts.

Platform boundaries: Android approved App Links may bypass a chooser; use supported intents and user-controlled settings. No hidden interception, broad package inventory, automatic installation, arbitrary remote execution or privileged bypass. Other OS adapters are planned only.

## 0.1.0-dev.2

Development preview 0.1.0-dev.2: exact-domain local preferred component, permanent/one-hour/one-day duration, explicit open, reset and unavailable target fallback. Stores no original link, path, query or fragment. Private platform SharedPreferences (not encrypted or synchronized); runtime qualification outstanding.

## 0.1.0-dev.3

Dispatch Lens development preview: local query inspection, recognized tracking-only cleanup candidate, original/cleaned choice, preserved mixed or ambiguous queries, and re-evaluation of eligible handlers. No network lookup or automatic rewrite.

## 0.1.0-dev.4

Studio preview: create rules for the current domain and eligible selected component, specify literal path prefix and priority 0–100, simulate, edit with matching current link/eligible component, enable/disable and delete with confirmation. Rules precede remembered preferences; equal-priority/equal-path different-target conflicts and unavailable targets prompt manual selection. Maximum 128 local rules.

## 0.1.0-dev.5

File routing development preview: Choose a file through the Android system document picker, provider MIME validation against seven explicit types, content URI validation, read-grant checks, eligible handler discovery and explicit Open file once. No imported URI history, write or persistent grant, auto-launch, or external file-intake filters.

## 0.1.0-dev.6

Support preview: help and repository links, version information, bounded summary/description/reproduction/expected/actual report fields, optional version, preview/edit/discard and explicit share sheet. No automatic submission, diagnostics, attachments or private intake; actual delivery not confirmed.

## 0.1.0-dev.7

Onboarding: automatic first-use guide, local completion/dismissal preference, returning-user bypass, contextual dismissible routing tip and explicit revisit from Settings. No account, network or new permissions.

## 0.1.0-dev.8

Profiles: explicit local context selector, persisted active profile, separate preference and rule stores, per-profile clearing and rule edits. Switching discards unsaved selection/draft state and restores the incoming link. This is not a separate authenticated user or Android work profile.

## 0.1.0-dev.9

Single-file SEND and content VIEW intake: validate one content URI, exact matching clip/stream, explicit and actual read grant, supported matching provider MIME, no nested-intent or prefix grants. Multiple items are not supported; invalid inputs receive clear feedback.

## 0.1.0-dev.10

File provider checks: bounded worker pool, five-second wait limit, cancel and back handling, stale-result rejection, and final user-confirmed read/MIME revalidation.

## 0.1.0-dev.11

File routing can remember one compatible application per supported exact MIME type in each local profile. Choose Until forgotten, 1 hour or 1 day; forget at any time while viewing that type. Suggestions only reorder eligible apps and never launch automatically.
