# Prompt: Add a Freeze page (like Hail) to 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Add ONE new page, "冻结" (Freeze), to the existing 应用管家 app (`com.dsh.appmanager`, Kotlin), like Hail (雹): freeze apps the user is not using so they stop running and disappear from the launcher, and unfreeze them in one tap to bring them back exactly as they were. Freezing is NOT uninstalling — the app and its data stay on the phone. Everything else in the app stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the pager/main activity, the App Manager list code, and the Shizuku shell code the Cleaner / Shell pages already use. One feature, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The app is a multi-page tool app with a swipeable pager (`SwipePager`): App Manager, File Manager, Cleaner, Shell, Clock, Recorder, Quick Settings, Device Info. Add "冻结" as one more page in the same pager.
- UI is unified across all pages: same layout, same typography and spacing, only the top 1/3 header block changes color per page. Keep that rule: the Freeze page uses the same layout and components, with its own header color (pick a distinct icy blue, fitting the freeze theme, not already used by another page).
- All UI text is Simplified Chinese, matching the rest of the app.
- An app list with icons, names and search already exists (App Manager). Reuse it — do not build a second app list from scratch.
- The Cleaner / Shell pages already run privileged commands through Shizuku. Reuse that exact Shizuku shell helper for freezing — do not write a second privileged path.
- The user's phone is Honor, MagicOS, unrooted, privileged service started via wireless debugging. Shizuku must be re-started after every reboot.
- **IMPORTANT — the user runs Stellar, NOT official Shizuku.** Stellar is a fork of Shizuku with a built-in Shizuku compatibility layer (enabled by default): apps written against the Shizuku API work with Stellar without any code changes, and the layer covers `pingBinder()`, `getUid()`, `checkSelfPermission()`, `requestPermission()` and `newProcess()`. So the freeze commands below work exactly the same — BUT do NOT detect "is it installed / running" by checking for the official Shizuku package `moe.shizuku.privileged.api`: Stellar's manager has a different package name, so that check will falsely say "not installed" while Stellar is running. Detect running state ONLY with `Shizuku.pingBinder()`, and detect authorisation ONLY with `Shizuku.checkPermission()`.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## How freezing works (do it exactly this way)

Freezing here means **Disable** only, in Hail's sense: a disabled app disappears from the launcher and is shown as Disabled, and enabling it reverts the change. That is the whole mechanism for v1.

- Freeze one app = first `am force-stop <package>` (so it stops right now), then `pm disable-user --user 0 <package>` through the app's existing Shizuku shell helper.
- Unfreeze one app = `pm enable <package>` through the same Shizuku shell helper.
- Do NOT use Suspend in v1: a suspended app only greys out its icon and blocks interaction, it does NOT stop the app running in the background — that would mislead the user.
- Do NOT use Hide in v1: it needs root on Shizuku mode.
- Do NOT set Device Owner, do NOT use `DevicePolicyManager`, do NOT ask the user to run any `dpm set-device-owner` command. Shizuku mode only.

## Feature spec

### 1. The list (v1: user apps only)
- Show installed USER apps only (`ApplicationInfo.FLAG_SYSTEM == 0`). System apps are hidden in v1 — freezing the wrong system app can break the phone, and v1 is not the place to risk it.
- Query the list so frozen apps still appear: frozen apps are disabled, so the query must include disabled components (e.g. `PackageManager.MATCH_DISABLED_COMPONENTS`); a plain query that drops disabled apps will make frozen apps vanish from our own list.
- Each row: app icon + app name + small status text. Frozen rows are greyed out and show a "已冻结" tag; unfrozen rows are normal.
- Top of the page: a search box, and three filter chips: 全部 / 已冻结 / 未冻结.
- Frozen state for a row comes from `PackageManager.getApplicationEnabledSetting(package)`: `COMPONENT_ENABLED_STATE_DISABLED_USER` = frozen, anything else = unfrozen. Do not keep a separate frozen list in our own storage that can drift from the real state — always read the real state.

### 2. Freeze / unfreeze (single + batch)
- Each row has a checkbox on the left and a small button on the right: "冻结" on unfrozen apps, "解冻" on frozen apps. Tapping the button acts on that one app immediately (freeze asks for confirmation first, see §3; unfreeze needs no confirmation).
- Tapping the row itself (not the button) only toggles its checkbox — it must NOT freeze/unfreeze by accident.
- Bottom bar, always visible: two buttons — "冻结选中" and "解冻选中" — plus a small text showing how many are checked (e.g. "已选 3 个"). Both buttons do nothing (with a toast "请先选择应用") when nothing is checked.
- "冻结选中" runs the freeze command for each checked app one by one, then refreshes the list and toasts the result (e.g. "已冻结 3 个"). If any app fails, the toast must say which one failed (e.g. "已冻结 2 个，XX 冻结失败"), not a silent success.

### 3. Confirmation (mandatory for freezing, because the icon disappears)
- Before any freeze (single or batch), show a confirm dialog: title "冻结应用", body lists what will happen — "冻结后应用图标将从桌面消失、收不到通知，数据保留，随时点解冻恢复。" For a batch, the body also lists the count and the app names (e.g. "将冻结以下 3 个应用：A、B、C").
- Buttons: "取消" and "冻结". No confirmation for unfreezing.

### 4. Protected apps (never freezable, never shown with a freeze button)
- 应用管家 itself (`com.dsh.appmanager`) and the privileged manager itself must never appear in the freeze list at all — freezing either one would break the tool itself. The manager here is Stellar, not official Shizuku: exclude `moe.shizuku.privileged.api` AND the Stellar manager package — find Stellar's package at runtime by scanning installed apps for the app whose label is "Stellar" (do not hard-code a guessed Stellar package name), and exclude whatever that package is. If the scan finds nothing, still exclude `moe.shizuku.privileged.api`.
- The current launcher (the package that handles `Intent.ACTION_MAIN` + `Intent.CATEGORY_HOME`) must also never appear — freezing the desktop leaves the user with no home screen.
- Implement this as a hard-coded exclusion by package name, checked before the row is built, not as a warning the user can tap through.

### 5. Shizuku gating (show the truth, don't fake it)
- At the top of the page, if `Shizuku.pingBinder()` is false or the app is not authorised (`Shizuku.checkPermission() != 0`), show a banner: "需要 Stellar 运行才能冻结" + a button "打开 Stellar" (opens the Stellar manager app — find its package at runtime by scanning installed apps for the label "Stellar", falling back to `moe.shizuku.privileged.api` if that is what is installed; if neither is found, the button is greyed out). Everywhere in this page, the user-facing wording says "Stellar", not "Shizuku" — the user does not have official Shizuku installed.
- While Shizuku is not running/authorised, all 冻结 / 解冻 buttons are greyed out. Tapping one shows a toast "请先启动 Shizuku" instead of running a command that will fail.
- If Shizuku dies mid-batch, stop the batch, refresh the list, and toast which apps were done and which were not — do not report the whole batch as done.

## Do NOT do
- No new permissions (no internet, no location, no Device Owner / device admin, no new runtime permission).
- No new Activity, no settings page, no tags/groups, no auto-freeze on lock screen, no scheduled freeze, no widget — v1 is manual freeze/unfreeze only.
- No suspend, no hide, no uninstall in this page. Do not add a "彻底卸载" button here — uninstalling lives in the App Manager page, not here.
- Do not change any existing page, string, color, or behavior outside the Freeze page.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: open the 冻结 page with Shizuku running -> user apps list, frozen ones greyed with 已冻结; check 2 apps -> 冻结选中 -> confirm dialog lists both names -> confirm -> both disappear from the launcher and show 已冻结 in our list; tap 解冻 on one -> its icon comes back; Shizuku stopped -> banner shows, buttons greyed, tapping one only toasts. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
