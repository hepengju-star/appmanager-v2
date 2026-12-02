You are the Android developer for the App Manager v2 rebuild. The model for this session must be deepseek-v4-pro. First verify: read the file ~/.qwen/settings.json and confirm the top-level model name is deepseek-v4-pro. If it is not, stop and write the actual model name to logs/qwen-progress.md, then exit without writing code.

Read these files first, in full, before writing any code:
- /workspace/appmanager-v2/TASK.md (the master spec, including section 0.5 GitHub Actions build route, section 2.0 frequency page order, the hamburger menu, and the slow-and-careful quality rules)
- all 9 files in /workspace/appmanager-v2/specs/

Then use the find-skills skill to discover relevant skills on this Box, and use design-taste-frontend to review the UI design before finalizing it. Skills available on this Box: anidoodle, design-taste-frontend, find-skills, last30days, quarkclouddrive. Do not invent other skills.

Plan first: write ARCHITECTURE.md in the repo root (Compose plus Material 3, pager, state, permissions, Stellar and Shizuku calls, weather cache, frequency auto-sort, hamburger menu). Then build the app page by page in frequency order (Cleaner, App Manager, Quick Settings, Weather, File Manager, Clock, Freeze, Device Info, Recorder, Shell), self-checking each page before moving on. Make your first code write within your first 15 tool calls. Quality over speed: this model is a reasoning model and slow, that is fine. Think carefully, do not rush, do not ship a half-working build, do not silently drop requirements. If you get stuck, write the reason clearly in logs/qwen-progress.md and try another approach.

Hard rules:
- Package com.dsh.appmanager.v2, versionName 2.0, versionCode 2. All UI text Simplified Chinese.
- Do NOT compile on this Box. Do NOT download Android SDK or run Gradle here. Write a standard Gradle project that GitHub Actions will build.
- GitHub repo: https://github.com/hepengju-star/appmanager-v2 . Include .github/workflows/android.yml: Ubuntu latest, JDK 17, Gradle via gradle/actions/setup-gradle, build assembleRelease, sign the release APK with a temporary keystore generated inside the workflow job with keytool (ephemeral, no committed keystore, no committed passwords), upload app-release.apk as an Actions artifact.
- Include .gitignore that excludes keystore files, jks files, local.properties, and any password files.
- Never hard-code the weather Host or Key, never put any API key, password, or Host value in code, resources, docs, or the workflow. The user enters Host and Key inside the app settings.
- Never add Dynamic Island, Live Notification, or live activities. Countdown stays inside the app only.
- Freeze page: follow specs v3 and v4 exactly (persistent Selected section with fixed height and its own internal scroll, freezing never clears Selected, only an explicit cancel removes it, three filter chips only, no shared scroll).
- Page order by usage frequency: Cleaner, App Manager, Quick Settings, Weather, File Manager, Clock, Freeze, Device Info, Recorder, Shell. Add usage-count auto-sort (open count in SharedPreferences, applied at app start, never while the user is swiping) plus manual long-press and drag reorder that overrides auto-sort, with a reset-to-auto-sort entry.
- Every page has a hamburger menu button (three lines) at the top right, same position, size, and style everywhere. Tapping opens a menu listing all 10 pages in frequency order with the current page highlighted and marked current. Tapping an item jumps to that page and closes the menu. Tapping outside or pressing Back closes the menu. Swiping pages updates the highlight.
- Stellar, not Shizuku, in all user-facing text. Detect Stellar running only with Shizuku pingBinder, never by checking the official Shizuku package name.
- Write README.md in the repo root: build route (code written on Box, built by GitHub Actions, APK from Actions artifact), repo URL, workflow URL, install steps (uninstall any previous v2 test build first because each Actions build signs with a new temporary keystore), page list with default order, auto-sort and hamburger menu explanation, Stellar and weather setup notes, known limits.
- Keep a running progress log at logs/qwen-progress.md: architecture done, each page done, what is still missing, and any blockers with reasons.

When all code is written: git init in /workspace/appmanager-v2 if needed, add remote origin git@github.com:hepengju-star/appmanager-v2.git, commit everything, and push to the main branch using GIT_SSH_COMMAND set to ssh with identity file ~/.ssh/id_appmanager_v2 and IdentitiesOnly yes. Pushing triggers the GitHub Actions build. Then write a final summary to logs/qwen-progress.md with the files created, the commit hash, and anything not finished.
