# Team Roles (coding)

Fill in names. Each person edits ONLY the files they own. Need a change in someone
else's file? Ask them or message the group.

| # | Role | Name   | Branch | Files owned | Target |
|---|---|--------|---|---|---|
| 1 | Backend / Auth | Syahmi | `feature/auth` | `LoginActivity`, `activity_login.xml`, `model/*`, `util/Firestore*`, Gradle, manifest, Firestore rules | Sun 13 Dec |
| 2 | Report form | Syahmi | `feature/report-form` | `NewReportActivity`, `activity_new_report.xml`, `util/ImageUtil` | Tue 15 Dec |
| 3 | Student screens | Luther | `feature/student-screens` | `MainActivity`, `ReportDetailActivity`, `StudentReportAdapter`, matching layouts | Wed 16 Dec |
| 4 | Staff screens | Nadzif | `feature/staff-screens` | `StaffQueueActivity`, `StaffReportAdapter`, matching layouts | Wed 16 Dec |
| 5 | Map and location |        | `feature/map-location` | `MapActivity`, `util/LocationHelper`, matching layouts | Thu 17 Dec |
| 6 | AI | Luther | `feature/ai` | everything in `ai/` | Thu 17 Dec |

**Hand-offs**
- AI gives the report form ONE method: `IssueClassifier.suggest(Bitmap photo, Callback cb)`.
  Report form role calls it. Agree on this today so neither side waits.
- Map role gives the report form ONE method: `LocationHelper.getLastLocation(Callback cb)`.
- Everyone reads and writes reports through `model/Report.java`.

**Fri 18 Dec: feature freeze.** Merge everything, test the full flow, fix bugs only.
