# Prompt: Add a Quick Settings page to 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Add ONE new page, "快捷" (Quick Settings), to the existing 应用管家 app (`com.dsh.appmanager`, Kotlin), so the user can open deep system settings in one tap instead of digging through Settings step by step. The three must-haves are: 电池优化, 自启动管理, 无障碍设置. Everything else in the app stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the pager/main activity, the existing list-row UI, and the app-list code you need to reuse. One feature, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The app is a multi-page tool app with a swipeable pager (`SwipePager`): App Manager, File Manager, Cleaner, Shell, Clock, Recorder. Add "快捷" as one more page in the same pager.
- UI is unified across all pages: same layout, same typography and spacing, only the top 1/3 header block changes color per page. Keep that rule: the Quick Settings page uses the same layout and components, with its own header color (pick a distinct one, e.g. blue/teal, not already used by another page).
- All UI text is Simplified Chinese, matching the rest of the app.
- An app list with icons, names and search already exists (App Manager). Reuse it for the per-app section below — do not build a second app list from scratch.
- The user's phone is Honor, MagicOS (Android). Autostart / App launch on Honor lives at Settings > Apps > App launch, or Settings > Battery > App launch, or Optimizer > App launch — the path moves between versions.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## Feature spec

### 1. System shortcuts (top section, one tap = open that system page)

A simple list, each row: icon + name + one-line note saying where it goes. Tapping a row opens the system page directly with an Intent. No confirmation dialog, no extra step inside our app.

Include at least these rows, in this order:
1. 电池优化 — `Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` — opens the list of all apps, user picks an app and sets "不优化"
2. 自启动管理 — see §3 below (Honor OEM page, try candidates in order)
3. 无障碍设置 — `Settings.ACTION_ACCESSIBILITY_SETTINGS`
4. 省电模式 — `Settings.ACTION_BATTERY_SAVER_SETTINGS`
5. 通知设置 — `Settings.ACTION_NOTIFICATION_SETTINGS`
6. 应用管理 — `Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS`
7. 默认应用 — `Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS`
8. 悬浮窗权限 — `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`
9. 开发者选项 — `Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS`
10. 存储空间 — `Settings.ACTION_INTERNAL_STORAGE_SETTINGS`

Every row must be wrapped in try/catch (`ActivityNotFoundException`). If a page cannot be opened on this phone, do NOT crash: show a short toast ("这台手机打不开这个设置页") and do nothing else.

### 2. Per-app quick settings (bottom section)

- A search box on top, then the installed-app list (reuse the App Manager list: icon + app name, user apps first, system apps last or hidden behind a toggle — keep whatever the App Manager already does).
- Tapping an app expands a small row of buttons directly under it (no new Activity, no new screen). Buttons:
  - 应用信息 — `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`, data `Uri.parse("package:" + packageName)`
  - 通知 — `Settings.ACTION_APP_NOTIFICATION_SETTINGS`, extra `Settings.EXTRA_APP_PACKAGE = packageName`
  - 电池优化状态 — show text first, then the button: use `PowerManager.isIgnoringBatteryOptimizations(packageName)` to show "已忽略优化" or "正在优化". The button opens the battery-optimization list (§1 row 1) so the user can change it there.
  - 自启动 — same as §3, but if the OEM page cannot be opened, fall back to that app's 应用信息页 (the user then taps 电池 > 应用启动管理 inside it).
  - 悬浮窗 — `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`, data `Uri.parse("package:" + packageName)`
- Only one app expanded at a time. Tapping another app collapses the previous one.

### 3. Autostart (Honor) — the tricky one, do it exactly this way

There is NO standard Android intent for autostart. Do NOT invent one, and do NOT claim the app can toggle autostart on/off by itself — no third-party app can. Our job is only to open Honor's own App launch page in one tap; the user flips the three switches there (关掉自动管理, 打开 自启动 / 关联启动 / 后台运行).

Implementation: try these `ComponentName` candidates IN ORDER, launch the first one `PackageManager.resolveActivity()` says exists:
1. `com.huawei.systemmanager` / `com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity`
2. `com.huawei.systemmanager` / `com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity`
3. `com.huawei.systemmanager` / `com.huawei.systemmanager.optimize.process.ProtectActivity`
4. `com.hihonor.systemmanager` / `com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity`
5. `com.huawei.systemmanager` / `com.huawei.systemmanager.startupmgr.ui.StartupAppControlActivity`

If NONE resolves: toast "没找到自启动页，已打开应用信息，在里面点 电池 > 应用启动管理", then open that app's 应用信息页 if we came from §2, or the all-apps list if we came from §1 row 2.

Each row's note must say this honestly, e.g. 自启动管理 note: "打开荣耀的应用启动管理，在里面手动打开开关".

### 4. Pin to top (nice to have, keep it simple)

- Long-press any system-shortcut row to pin it to the top of the list (show a small "已置顶" mark). Long-press again to unpin.
- Pinned order is saved in `SharedPreferences` and survives restarts. No settings page for this.

## Do NOT do
- No new permissions (the battery-optimization list intent needs none; do NOT add `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` and do NOT use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` — that needs a Play-restricted permission and is not what the user asked for).
- No internet, no location, no contacts, no new Activity, no settings page, no floating window of our own.
- Do not change any existing page, string, color, or behavior outside the Quick Settings page.
- Do not hard-code a single Honor activity and crash if it is missing — the ordered try-list + fallback in §3 is mandatory.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: tap 电池优化 -> system list opens; tap 自启动管理 -> Honor App launch page opens (or the honest fallback toast + app info page); tap 无障碍设置 -> accessibility page opens; pick an app -> its buttons expand, 应用信息 / 通知 / 悬浮窗 each open the right page for THAT app, 电池优化状态 shows the correct 已忽略/正在优化 text. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
