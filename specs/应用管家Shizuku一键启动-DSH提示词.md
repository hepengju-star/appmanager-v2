# Prompt: Add Shizuku status + one-tap start guide to 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.
> This is STEP 1 only — it does NOT embed the Shizuku server. It makes the existing external Shizuku app one tap away, with live status inside 应用管家.

---

## GOAL (the only success criterion)

Add a "提权" (Shizuku) section to the existing 应用管家 app (`com.dsh.appmanager`, Kotlin), so the user can see at a glance whether Shizuku is running and authorised, and start it in as few taps as possible — without leaving 应用管家 to hunt through Settings and the Shizuku app. Everything else in the app stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the pager/main activity, the Shell page (where Shizuku is already used), and the existing Shizuku call code. One feature, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The app is a multi-page tool app with a swipeable pager (`SwipePager`): App Manager, File Manager, Cleaner, Shell, Clock, Recorder, Quick Settings. The Cleaner and Shell pages already call system functions through Shizuku — reuse that exact Shizuku client code and permission flow, do not write a second one.
- UI is unified across all pages: same layout, same typography and spacing, only the top 1/3 header block changes color per page.
- All UI text is Simplified Chinese, matching the rest of the app.
- The user's phone is Honor, MagicOS (Android 11+, wireless debugging available). Shizuku must be re-started after every reboot — that is an Android limit, not a bug in our app.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## Feature spec

### 1. Where it lives
- Add the section at the TOP of the existing Shell page (do not add a new pager page for this step). Title: "提权状态". Same row/card style as the rest of the app.

### 2. Status card (live, checked on page open and on tap of a refresh button)
Show these four lines, each with a green / red dot:
- Shizuku 服务： 运行中 / 未运行 (`Shizuku.pingBinder()`)
- 授权： 已授权 / 未授权 (`Shizuku.checkPermission()` — 0 = granted, -1 = denied, 1 = waiting; show "等待授权" for the waiting state)
- 运行身份： `shell (2000)` / `root (0)` / 未知 — from `Shizuku.getUid()` when the binder is alive, else "—"
- Shizuku App： 已安装 / 未安装 (check `packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)`, catch `NameNotFoundException`)

Add a small "刷新状态" button that re-checks all four lines.

### 3. Buttons (in this order, each one tap)
1. 请求授权 — only enabled when the service is running and not yet authorised. Calls the app's existing `Shizuku.requestPermission()` flow (the system Shizuku permission dialog). If already authorised, show it greyed out with text "已授权".
2. 打开 Shizuku — opens the installed Shizuku app (`packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")`). If not installed, the button is greyed out and the note under it says "未安装 Shizuku，请先装官方版或 Shizuku-Next".
3. 打开无线调试 — opens Developer Options (`Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS`). Note under it, in small text: "先在里面打开 无线调试，再回 Shizuku 里点 配对 / 启动；重启手机后要重新启动一次".
4. 打开电池优化 — opens `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (so the user can set Shizuku itself to "不优化", otherwise the system may kill the server).

### 4. Honest behaviour (mandatory)
- Do NOT claim the app can start the Shizuku server by itself. A normal app cannot give itself shell/root privileges — the server must be started by wireless debugging (Android 11+) or root, and that step still happens in the Shizuku app / Developer Options. Our job is only status + one-tap jump to the right place.
- If the binder is dead, every privileged button in the app (Cleaner force-stop, Shell) must keep its existing behaviour — do not change it, do not add a second "start server" attempt that silently fails.
- All `Shizuku.*` calls must be guarded: if the Shizuku API is not available, show "未运行" instead of crashing.

## Do NOT do
- Do NOT embed the Shizuku server (`shizuku_server`, `app_process`, `libshizuku.so`, ADB pairing code) in this step. That is a separate, much larger fork project — not this prompt.
- No new permissions in this step (no INTERNET, no location). Auto-start via wireless debugging would need INTERNET for the localhost ADB connection — that is explicitly out of scope here.
- No new Activity, no new pager page, no settings page, no download of Shizuku inside the app.
- Do not change any existing page, string, color, or behavior outside the Shell page's new top section.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: Shizuku running + authorised -> all four lines green, 请求授权 greyed out; Shizuku stopped -> "未运行" in red, 打开 Shizuku still works, 打开无线调试 opens Developer Options; Shizuku not installed -> that line says 未安装 and 打开 Shizuku is greyed out. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
