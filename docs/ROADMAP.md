# Dispatch roadmap

| Document control | Value |
| --- | --- |
| Internal document revision | rev.12 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-15T07:48:21+00:00 |
| Status | Development preview |

| Milestone | Acceptance |
| --- | --- |
| M0 planning | Licensed repository, roadmap, feature and objective records; no runtime |
| M1 Android foundation | Kotlin/Compose native chooser, pure deterministic rule engine, scoped input adapters; emulator/device evidence |
| M2 core | Eligible links and user-granted files, persistence, temporary defaults, reset and fallback; offline operation |
| M3 privacy | Local URL inspection and cleanup, explicit consent for bounded network checks; sensitive links preserved |
| M4 rules and experience | Visual builder, profiles, explanations, conflict detection and accessible settings/support |
| M5 optional integrations | Verified UI, interoperability, identity, state sync, security, privacy, optional AI and notification contracts; no forced account |
| M6 expansion | Optional self-hosted and web configuration, platform-specific desktop/mobile, Firefox then Chrome, TV and wearable handoff |
| M7 release qualification | Exact-revision tests, accessibility, security, performance, recovery, reproducible build and release gates |

M1 is partially implemented; runtime and remaining acceptance gates are outstanding. M2 onward remain planned. No dates or production claims. Each platform requires independent qualification of capabilities and permissions.

## 0.1.0-dev.2

M1/M2 partial: local remembered-app preferences implemented; persistent store runtime tests, rule editor, profiles, file intake and cleaning remain outstanding.

## 0.1.0-dev.3

M3 partial: conservative local tracking-only preview and explicit selection. Mixed/unknown queries and fragments are preserved; broader domain-specific rules, copy/decode and consented redirect checks remain outstanding.

## 0.1.0-dev.4

Studio partial: persistent local rules, editing, simulation and conflict detection implemented. Runtime persistence, accessibility, profile support, revision history, export/import and complete editor qualification remain outstanding.

## 0.1.0-dev.5

File routing partial: user-initiated single-file selection and scoped handoff. Provider/grant runtime acceptance, incoming share and VIEW file intents, multiple files, MIME rules, extension verification and broader formats remain planned.

## 0.1.0-dev.6

Support initial local composer and explicit share-sheet handoff implemented; direct authorized support intake, private vulnerability channel, attachment consent, full accessibility and shared UI integration remain outstanding. Hosted file-recipient acceptance added; results pending.

## 0.1.0-dev.7

First-run guide and initial contextual tip implemented. Hosted runtime, visual quality, accessibility, localization and full shared GoreeCloud UI integration remain outstanding.

## 0.1.0-dev.8

Initial four-profile routing state implemented. Actual rule/preference isolation across restart, profile migration, custom profiles, scoped sync, multi-user identity and accessibility require further qualification.

## 0.1.0-dev.9

External single-file routing implemented in development; isolated source/recipient acceptance pending. Multiple items, MIME rules and content/extension qualification remain planned.

## 0.1.0-dev.10

Provider responsiveness implemented; hosted slow-provider, cancel and timeout acceptance pending. Device-specific provider and lifecycle behavior requires additional testing.

## 0.1.0-dev.11

Exact MIME preferences are implemented in development. More expressive conditional MIME rules, extension handling, centralized preference management, import/export, and runtime acceptance remain pending.
