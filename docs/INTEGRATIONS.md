# Dispatch integrations

| Document control | Value |
| --- | --- |
| Internal document revision | rev.2 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-27T05:17:39+00:00 |
| Status | Development preview |

Only GoreeCloud UI is in use. Dispatch has no Internet permission, account or server, and ordinary routing must keep working without them.

## GoreeCloud platform systems

| System | Intended role | State and limits |
| --- | --- | --- |
| GoreeCloud UI | Look, components and accessibility | Used since dev.15 for the frosted glass and the screenshot setting, as an unchanged copy in `vendor/gc-ui`. The look comes from the approved drawings of Dispatch |
| Mesh | Handing a link to another enrolled device | Not assessed. Needs consent on both devices and a way to revoke |
| Identity | Enrollment for that handoff | Not assessed. Never required for local use |
| Open Sync | Rules and settings on several devices | Not assessed. Needs conflict, offline and restore tests. Not for files |
| Wardveil | Warnings about dangerous links | Not assessed. A link may not leave the device without consent |
| GoreeShield | Privacy rules for link cleaning | Not assessed. Changes stay visible and reversible |

Every row must be assessed with evidence before a Stable or Anchor claim.

## Android and third parties

| Interface | Use | Boundary |
| --- | --- | --- |
| Android intents | Receives links and single files, and opens the chosen app | A new explicit intent is built. Extra data from the sender is not passed on |
| Android document picker and file providers | Reads the declared type of one chosen file | Temporary read access only. Content is not read or copied |
| Jetpack Compose, AndroidX and Kotlin | Interface and build | Open source under Apache-2.0. Versions are pinned in the build files |
| GitHub Actions | Builds and emulator tests | Synthetic data only. No secrets |

Opening a file or link in another app gives it to that app, which follows its own permissions and privacy rules.
