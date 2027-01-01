# GoreeCloud Dispatch

| Document control | Value |
| --- | --- |
| Internal document revision | rev.14 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-27T05:17:39+00:00 |
| Status | Development preview |

**Your links. Your apps. Your choice.**

Dispatch is an open-source, local-first universal link, file and application routing utility designed around native operating-system capabilities, user choice and privacy. The development branch introduces a native Android debug application for HTTP(S) links and eligible handler selection. No accepted release, service or deployment exists.

The first target is native Android (Kotlin and Jetpack Compose). Users will be able to choose compatible handlers, remember or reset preferences, define routing rules and inspect or clean supported links. Android's verified App Links, platform visibility and permission constraints apply; universal interception is not promised.

- [Implemented features](docs/IMPLEMENTED%20FEATURES.md)
- [Planned features](docs/PLANNED%20FEATURES.md)
- [Roadmap](docs/ROADMAP.md)
- [Changelogs](docs/CHANGELOGS.md)
- [Integrations](docs/INTEGRATIONS.md)
- [Competitive objectives](docs/COMPETITIVE-OBJECTIVES.md)
- [Security scope](SECURITY.md)

Licensed under Apache-2.0; see [LICENSE](LICENSE) and [NOTICE](NOTICE.md). The only copied code is GoreeCloud UI, in `vendor/gc-ui`. Independent deployments must use their own infrastructure, endpoints and credentials. Local routing must not require an account or server.
