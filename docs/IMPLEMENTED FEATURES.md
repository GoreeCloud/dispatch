# Dispatch implemented features

| Document control | Value |
| --- | --- |
| Internal document revision | rev.6 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-27T15:33:08+00:00 |
| Status | Development preview |

These capabilities exist in source on development branches. None is on `main` or released. Platform: Android only.

| Capability | What it does | Since |
| --- | --- | --- |
| App chooser | Lists the compatible apps that Android lets Dispatch see for one HTTP or HTTPS link. Opens only the app the user picks | dev.1 |
| Remembered apps | One preferred app for an exact domain, for one hour, one day or until forgotten. It is suggested, never opened automatically | dev.2 |
| Dispatch Lens | Shows the parts of a link on the device. Offers a cleaned copy only when every query field is a known tracking field | dev.3 |
| Dispatch Studio | Up to 128 rules by exact domain and path prefix, written as a sentence, with a preview of the effect, a switch to win over other rules, editing, switching off and deletion. Conflicts ask the user | dev.4 |
| File routing | One PDF, text, JPEG, PNG, WebP, MP3 or MP4 file, passed on with temporary read access only | dev.5 |
| Support | Version, help links and a bug report that the user reviews and shares | dev.6 |
| Your choices | Every remembered app and rule of a profile in one list. Each can be changed, limited in time or forgotten without opening its link or file | dev.15 |
| Appearance | Light, dark or like the phone. Frosted glass can be switched off | dev.15 |
| Screenshots | Always, until leaving, or blocked. The picture in recent apps has its own switch on Android 13 and later | dev.15 |
| First-use guide | Four steps that can be skipped and opened again, and three tips at the real controls | dev.7 |
| Profiles | Four separate sets of remembered apps and rules. They are not separate accounts or Android work profiles | dev.8 |
| Shared files | Accepts one supported file from Android's share and open-with menus | dev.9 |
| Bounded file checks | Other apps' file providers are asked in the background, with cancel and a five-second limit | dev.10 |
| Remembered apps by file type | One preferred app for each supported file type in each profile | dev.11 |
| Launcher icon | The approved icon as an adaptive icon, with a layer for themed icons | dev.12 |
| Setup | Four steps with a practice hand, the way to Android's default apps, and a check whether links come to Dispatch | dev.14 |
| Widget | “Paste link” in two sizes. A tap shows the apps for the copied link | dev.14 |
| Arrival sheet | A tapped link or shared file slides over the current app: hand of cards, plain list, look inside, waiting and refusal, in light and dark. Nothing opens without a tap | dev.13 |

## Evidence

Each change runs unit tests, lint, a package check that fails on Internet permission, and test suites on disposable Android 15 and 16 emulators in GitHub Actions. The result of each revision is on its pull request.

## Known limitations

- Android opens verified App Links directly, before Dispatch can offer a choice.
- One file at a time. The file type is what the providing app declares, not a check of the content.
- Rules and remembered apps are in private app storage without separate encryption. They are not synchronized, backed up or exportable.
- A remembered app set from the sheet has no end. An hour or a day is set afterwards, in Your choices.
- Tablets show the phone layout in the middle of the screen. Their own layout is not drawn yet.
- The launcher icon was not seen on a physical phone yet.
- On a physical phone, 0.1.0-dev.15 was checked for web links and for light and dark. Large text, a screen reader, files and the widget were not.
- Accessibility, performance and recovery are untested.
