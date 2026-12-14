# Dispatch security scope

| Document control | Value |
| --- | --- |
| Internal document revision | rev.1 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-14T22:55:49+00:00 |
| Status | Planning baseline |

Planning baseline: no runtime or service is available. Treat links, files, shared text, intent data and imports as untrusted. Validate eligible schemes and target capabilities; reject unsafe or unsupported requests, redact diagnostics, preserve signed and auth-sensitive URLs and use scoped temporary URI grants. No root, hidden interception, arbitrary intent execution, cross-profile escape or automatic install. Local inspection by default; optional redirect checks need consent and safe network boundaries. Device handoff requires explicit scoped enrollment, revocation and receive consent; no remote arbitrary execution.

Report suspected vulnerabilities through a private GitHub vulnerability reporting channel when available; do not publish sensitive data in issues. Do not assume a service is deployed.
