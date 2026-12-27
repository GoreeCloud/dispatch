# Dispatch changelogs

| Document control | Value |
| --- | --- |
| Internal document revision | rev.6 |
| External document version | 1.0.0 planning edition |
| Last edited | 2026-12-27T15:33:08+00:00 |
| Status | Development preview |

No version has been released. Every entry is a development preview on a branch. Dates are UTC.

## Unreleased

- Tests: runtime evidence is collected before the test packages are stopped, and lists every package on screen.
- Tests: the slow-provider check no longer races the five-second wait limit.
- Documentation: the six records that every GoreeCloud repository keeps are complete.

## 0.1.0-dev.16 — 2026-12-27

- Changed: step 2 of the setup says what Android calls the setting, “Browser app”, and how files come to Dispatch.
- Fixed: a long link in “Try a link” ran right up to the button beside it.

## 0.1.0-dev.15 — 2026-12-27

- New home screen from the founder-approved drawings: every remembered app and rule of a profile in one list, to change, limit in time or forget.
- A rule is one sentence, and shows what it would do before it is saved.
- Settings with profiles, appearance, frosted glass, screenshots, AI, setup and tips, bug report and about.
- Three tips point at the real controls the first time a link arrives.
- A picked file opens in the same sheet as a shared one.
- GoreeCloud UI brings the frosted glass and the screenshot setting.
- Security problems have a private way: the report page leads to GoreeCloud Support.
- Fixed: the rest of a very quick swipe was lost when a busy phone reported it only as the finger lifted.
- Changed: a rule has “Wins over other rules” in place of a number from 0 to 100. Older rules keep their number until that switch is used.
- Changed: a bug report leaves out empty parts, and its version line starts switched on.
- Removed: the old single-page screen.

## 0.1.0-dev.14 — 2026-12-26

- The setup has its approved look: four steps, with a practice hand of the apps on the phone. Nothing is opened there.
- The setup opens Android's page for default apps and notices when Dispatch was chosen.
- New widget “Paste link”, in a wide and a small size, light and dark. Only a tap reads the copied text, once.
- Changed: Dispatch's own help links open in Dispatch's own sheet.
- Fixed: a very quick swipe over the cards could be lost while the phone was busy.

## 0.1.0-dev.13 — 2026-12-26

- A tapped link or shared file now opens a sheet over the app you are in, built from the founder-approved drawings. The home screen still has its old look.
- The apps lie in a hand of cards. Swipe to bring another one to the front, or use the plain list. The picked card grows into the app.
- “Inside this link” shows each part of a link and explains known tracking tags. The original link stays chosen until you decide otherwise.
- Light and dark, large text, and own screens for waiting, refused links and files, and links that no app opens.
- Changed: the first-use guide no longer stands in the way of a tapped link. It appears when Dispatch itself is opened.
- Changed: cancelling a file check closes the sheet.
- Fixed: the chosen app opens in its own task. Before, tapping the same link again brought that app back without asking.
- Copied links are marked as sensitive, so Android does not show them in its clipboard preview.

## 0.1.0-dev.12 — 2026-12-26

- The approved icon, Pick a card, is the app's launcher icon, with a one-color layer for themed icons.

## 0.1.0-dev.11 — 2026-12-15

- One remembered app for each supported file type, kept apart by profile, with an optional expiry and removal.

## 0.1.0-dev.10 — 2026-12-15

- Checks with another app's file provider left the main thread. They show progress, can be cancelled and stop waiting after five seconds.

## 0.1.0-dev.9 — 2026-12-15

- Accepts one supported file from Android's share and open-with menus, with explicit read permission and a matching file type.
- Security: Android backup and device transfer exclude all routing data. The grant and the file type are checked again before opening.
- Fixed: the web chooser asks Android for all matching apps, so a preferred browser no longer hides the others.

## 0.1.0-dev.8 — 2026-12-15

- Four local profiles: Personal, Family, Learning and Development. Each has its own remembered apps and rules.

## 0.1.0-dev.7 — 2026-12-15

- First-use guide in four steps, one dismissible tip, and a way back to the guide from Settings.

## 0.1.0-dev.6 — 2026-12-15

- Settings and Support, with a bug report that is written, reviewed and shared by the user. Nothing is sent automatically.

## 0.1.0-dev.5 — 2026-12-15

- Opens one file chosen in Android's document picker. The receiving app gets temporary read access only.

## 0.1.0-dev.4 — 2026-12-15

- Dispatch Studio: saved rules by exact domain and path, with priority, a dry run and conflict warnings.

## 0.1.0-dev.3 — 2026-12-15

- Dispatch Lens: offline link inspection, with an optional copy without known tracking fields. The original stays selected.

## 0.1.0-dev.2 — 2026-12-15

- Remembered app for an exact domain, for one hour, one day or until forgotten.

## 0.1.0-dev.1 — 2026-12-15

- First native Android preview: takes a web link, lists compatible apps and opens the chosen one.
