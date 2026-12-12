# Git Rules (6 people, keep it simple)

1. Never work directly on `main`. Make your branch: `git checkout -b feature/report-form`
2. Every morning: `git checkout main && git pull`, then `git checkout <your-branch> && git merge main`
3. Commit small and often, with a clear message: "Add photo picker to report form".
   Your commits are your evidence for the Team Contributions section.
4. When your screen works (even roughly), open a Pull Request into `main` on GitHub.
   Ask one other person to look at it, then merge.
5. Only edit your own files (see `TEAM_ROLES.md`). Shared files (Gradle, manifest,
   `Report.java`) go through Backend.
6. API keys go in `local.properties`, which is git-ignored. Never paste a key into code.
7. Keep the GitHub repo PRIVATE (it contains `google-services.json`). Add the lecturer
   as a collaborator if they ask to see it.
8. Merge conflict? Don't panic and don't delete other people's code. Message the file's owner.
