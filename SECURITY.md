# Dispatch security scope

| Document control | Value |
| --- | --- |
| Internal document revision | rev.16 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-27T05:17:39+00:00 |
| Status | Development preview |

Development preview: local HTTP(S) handling and explicit eligible component selection; no server or accepted release. No Internet permission is declared. No arbitrary external file-intent forwarding or nested intent parsing implemented; selected-document grants are described below. Treat links, files, shared text, intent data and imports as untrusted. Validate eligible schemes and target capabilities; reject unsafe or unsupported requests, redact diagnostics, preserve signed and auth-sensitive URLs and use scoped temporary URI grants. No root, hidden interception, arbitrary intent execution, cross-profile escape or automatic install. Local inspection by default; optional redirect checks need consent and safe network boundaries. Device handoff requires explicit scoped enrollment, revocation and receive consent; no remote arbitrary execution.

Report security problems privately to GoreeCloud Support, the one address for everything that GoreeCloud makes. Until Support itself runs, that is the [private form of its repository](https://github.com/GoreeCloud/support/security/advisories/new). It needs a GitHub account. Name Dispatch and its version. Do not put security problems or private data in public issues.

## 0.1.0-dev.2

Domain preferences contain the exact domain, component ID and optional expiry only; private app-sandbox SharedPreferences, not independently encrypted. No URL history, auto-launch, network, account or sync. Bounds and schema validation apply; stale/expired preferences do not grant eligibility.

## 0.1.0-dev.3

Lens never performs network requests or automatically alters a URL. Cleanup offered only for unique literal allowlisted tracking names, bounded unambiguous values and no fragment; unknown or mixed query, encoded name, duplicate or ambiguous delimiter is not changed. Original remains available. This is not a guarantee of signed-link detection, URL safety or server equivalence; users must choose explicitly. No new link history or telemetry.

## 0.1.0-dev.4

Studio accepts only validated exact hosts, bounded literal path prefixes and eligible component identifiers; no arbitrary actions or query fields. Rules may contain user-chosen sensitive path segments and are stored locally in private app storage, not independently encrypted. No network, auto-launch, or sync. No claim of runtime qualification.

## 0.1.0-dev.5

File routing accepts only Android document-picker results with a temporary read grant, a bounded validated content URI and a supported provider-reported MIME type. It does not read or copy file contents, trust caller-supplied MIME hints, request broad storage, persist URI grants, or forward write grants. MIME is a provider declaration, not content verification; recipients may retain copies or use their own permissions. No guarantee of content safety.

## 0.1.0-dev.6

Support drafts remain in memory until the user explicitly shares or discards them. No automatic diagnostics, current links, file content, account or device identifiers. Warn about public issues; private vulnerability reporting unavailable until verified. The Android chooser transfers the reviewed text only; no submission acknowledgement. Test-only recipient APK must not be distributed as a product.

## 0.1.0-dev.7

First-run guidance stores only a versioned completion/dismissal enum and tip visibility in app-private preferences. The guide does not request permissions, transmit information, or automatically launch a handler. Incoming web links remain in memory during setup.

## 0.1.0-dev.8

Personal retains the legacy stores; Family, Learning and Development use distinct fixed app-private namespaces. No automatic copying, cross-profile rule fallback, user authentication, cross-user access or security-boundary claim. The currently selected profile controls rule and preference writes and clearing. Switching resets transient routing state.

## 0.1.0-dev.9

External shared file intake accepts only a single bounded content URI with explicit read flag and actual read permission, consistent stream/data/clip and exact supported declared/provider MIME. Reject nested clip intents, missing grants, prefix grants and multiple items. Only a newly constructed explicit VIEW intent with a single read-only URI is forwarded, not caller extras, selector, flags or nested intents. Provider MIME is not content verification. Test-only source exposes only fixed synthetic data and must not be distributed as a product.

## Local routing state and file-handoff hardening

Android automatic backup remains disabled; explicit legacy full-backup, cloud-backup and device-transfer exclusions cover all nine documented storage domains. The static configuration regression tests verify these rules. See [Android Auto Backup](https://developer.android.com/identity/data/autobackup). No cross-platform transfer is configured; platform-specific backup and restore behavior still requires device qualification. Explicit user-controlled export/recovery is not implemented. File handler results are deduplicated by component, and the read grant and provider-reported MIME are checked again before opening. A recipient may retain a copy or possess other permissions; a read-only grant is not a digital rights management restriction. Provider checks remain synchronous and are not content verification.

For a manually requested web chooser, query matching DEFAULT activities using the documented MATCH_ALL option to avoid narrowing the result to a preferred browser. Existing scoped package visibility remains unchanged; self, disabled and non-exported handlers remain excluded, and launch rechecks eligibility. Android still enforces permissions and verified app-link behavior before Dispatch receives a link. This does not change system defaults. Hosted qualification pending.

## 0.1.0-dev.10

Provider MIME lookups and read-grant checks during intake and final handoff run in a shared two-worker pool with a bounded two-task queue. Main-thread request generation rejects superseded, timed-out and cancelled results. A five-second UI wait bound is not a guarantee that the OS provider transaction terminates; blocked workers may remain occupied, and further requests fail safely. No automatic handoff after leaving the foreground. No persistence or extra permissions. Picker results invalidated on new incoming intent; rotation may require picking again.

## 0.1.0-dev.11

File-type preferences persist only a supported MIME type, validated component identity and optional expiry in a distinct app-private store for each profile. No URI, filename, content, caller identity or raw file history is persisted. Invalid, unsupported, expired or unavailable preferences cannot select a recipient. An explicit current selection and final permission/MIME revalidation remain required. A provider-reported MIME type is not content verification.

## 0.1.0-dev.13

Web links and shared files from other apps are received by `OpenActivity`, a separate translucent screen that is not kept in recent apps. `MainActivity` no longer declares intake filters. The incoming intent is never forwarded: each hand-over is a newly built, explicit intent, after the person taps. Read permission and the provider's file type are checked at arrival and again before opening. The sheet shows the full link only under “Inside this link”. Copied links carry Android's sensitive flag; other apps may still read the clipboard as Android allows. Sharing a link hands it to the app chosen in Android's share sheet.

## 0.1.0-dev.14

The widget holds no link and cannot see the clipboard. A tap starts `PasteActivity`, which other apps cannot start. It reads the clipboard once, when it is in front, takes only text or an address that is already a web link, and passes it to the sheet. Copied files are never opened. Nothing is stored. The widget's intent is explicit and immutable. Dispatch only reads whether Android has chosen it for web links; the person changes that in Android's own settings.

## 0.1.0-dev.15

`MainActivity` no longer reads links or files from the intent that started it. A file from Android's picker goes to the sheet with read permission for that one file, and the sheet checks its type and that permission again. The screenshot setting covers every screen of the app. “Allow until I leave” ends when the app is left. Saved values that cannot be read count as blocked. A bug report holds only what the person typed and, if chosen, the version. Links inside Dispatch open through its own sheet, after a tap. The report page leads to the private form above for security problems.
