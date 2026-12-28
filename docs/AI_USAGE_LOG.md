# AI Usage Log

The assignment requires documenting how AI tools were used and what we verified ourselves.
Add a row every time you use an AI tool for this project. Paste the actual prompt.

| Date        | Who    | Tool                 | Prompt (paste it)                                             | What we used from the answer                              | How we checked it works                             |
|-------------|--------|----------------------|---------------------------------------------------------------|-----------------------------------------------------------|-----------------------------------------------------|
| 28 Dec 2026 | Syahmi | Claude               | "Help me setup Firebase and Authentication in Android Studio" | Firebase console and Gradle setup steps, manifest changes | App built; registration and staff role login tested |
| 28 Dec 2026 | Syahmi | Android Studio agent | Clicked "Fix with AI" on the missing Firebase package errors  | Firebase dependencies in app/build.gradle.kts             | Build succeeded and app ran                         |
| 29 Dec 2026 | Syahmi | Claude               | "Lets work on my part first, finishing it them give the rest to my teammates", then uploaded the project zip and asked "What are we doing exactly? Developing a report feature because I want to create a git branch for this" | FirestoreReportRepository.java, Firestore security rules, Git branch commands | Student create and load, and staff queue and status update, tested with Logcat |
| 29 Dec 2026 | Syahmi | Claude               | "Can you tell me what the code does and how to test it to make sure it's working before writing the ai usage and other feature." | Explanation of the code and temporary test code (not committed) | Ran the tests and read the Logcat output |
| 29 Dec 2026 | Syahmi | Claude               | "The staff screen isnt showing up." and pasted Logcat output | A log line to print the role; found a line break in the role value and fixed it in Firestore | Logcat showed role=[staff] and "Staff update allowed" |