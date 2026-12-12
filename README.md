# AirWatch UM

Campus issue reporting app for Universiti Malaya. WIA2007 Mobile Application Development
group project, SDG 6.b.

Students report problems (leaks, broken lights, litter) with a photo and location.
Staff see the queue and update the status. AI suggests the issue type from the photo.

**Deadlines:** video 12pm Sun 3 Jan 2027, report 12pm Sun 10 Jan 2027.
**Feature freeze:** Fri 18 Dec 2026.

## First-time setup
1. Create the Android Studio project (Empty Views Activity, Java, min SDK 26) with the
   package name `com.example.airwatchum`. Only ONE person does this (Mobile).
2. Copy everything from this skeleton into the project root and push. Do not overwrite
   `AndroidManifest.xml` or the Gradle files; follow `docs/LOGIN_SETUP.md` for those.
3. Everyone else: `git clone`, open the folder in Android Studio, Sync Gradle, run.

## Where things go
| Folder | What goes there |
|---|---|
| `app/src/main/java/com/example/airwatchum/` | Activities (one per screen) |
| `.../model/` | Data classes (`Report.java`). Backend only. |
| `.../ai/` | AI code (issue classifier, chatbot) |
| `.../util/` | Helpers (location, image resize, Firestore helpers) |
| `app/src/main/res/layout/` | XML layouts |
| `docs/` | Logs, notes, evidence for the report |
| `docs/screenshots/` | App screenshots for the report |
| `docs/evidence/` | Survey results, photos, emails to UM units |

## Naming
- Activity: `NewReportActivity.java`, its layout: `activity_new_report.xml`
- List item layout: `item_report.xml`
- Branch: `feature/<name>` (see `docs/TEAM_ROLES.md`)

Read `docs/GIT_RULES.md` before your first push.
