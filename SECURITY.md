# Dispatch security scope

| Document control | Value |
| --- | --- |
| Internal document revision | rev.2 |
| External document version | 1.0.0 planning edition |
| Last edited | 2027-01-02T02:43:24+00:00 |
| Status | Planning baseline |

Planning baseline: no runtime or service is available. Treat links, files, shared text, intent data and imports as untrusted. Validate eligible schemes and target capabilities; reject unsafe or unsupported requests, redact diagnostics, preserve signed and auth-sensitive URLs and use scoped temporary URI grants. No root, hidden interception, arbitrary intent execution, cross-profile escape or automatic install. Local inspection by default; optional redirect checks need consent and safe network boundaries. Device handoff requires explicit scoped enrollment, revocation and receive consent; no remote arbitrary execution.

Report security problems to GoreeCloud Support, as described under [Report a problem](#report-a-problem). Do not assume a service is deployed.

## Report a problem

Security problems in Dispatch go to **GoreeCloud Support**, like those of every GoreeCloud product. Please don't open a public issue.

1. Open the [private form](https://github.com/GoreeCloud/support/security/advisories/new). Only GoreeCloud can read what you write there. You need a GitHub account.
2. Write "Dispatch", and the version or the commit.
3. Say what happens and how to make it happen again. Leave out passwords, keys and personal data, yours and those of other people.

Support has no server of its own yet. Until it has, this form on GitHub takes its place.
