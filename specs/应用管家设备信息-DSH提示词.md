# Prompt: Add a Device Info page to 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Add ONE new page, "设备" (Device Info), to the existing 应用管家 app (`com.dsh.appmanager`, Kotlin), so the user can see all key facts about his phone on one page — model, system, screen, storage, memory, battery, CPU — and copy them all in one tap to paste when asking someone for help. Everything else in the app stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the pager/main activity, the existing list-row UI, and the storage/battery code the Cleaner page already uses. One feature, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The app is a multi-page tool app with a swipeable pager (`SwipePager`): App Manager, File Manager, Cleaner, Shell, Clock, Recorder, Quick Settings. Add "设备" as one more page in the same pager.
- UI is unified across all pages: same layout, same typography and spacing, only the top 1/3 header block changes color per page. Keep that rule: the Device Info page uses the same layout and components, with its own header color (pick a distinct one, e.g. a dark blue/grey, not already used by another page).
- All UI text is Simplified Chinese, matching the rest of the app.
- Storage and memory numbers already exist somewhere in the app (Cleaner / App Manager) — reuse those exact helpers and formatting (GB with one decimal, e.g. "已用 68.4 GB / 共 256 GB") instead of writing new ones that disagree with the other pages.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## Feature spec

### 1. Layout: grouped rows, no new screen
One scrollable list, grouped under small section titles. Each row: label on the left, value on the right. Long-press any row copies just that value. A "刷新" button at the top re-reads all live values (battery, storage, memory). No new Activity, no detail screen.

### 2. Sections and fields (use exactly these sources — do not guess values)

**手机**
- 品牌 / 型号： `Build.MANUFACTURER` + `Build.MODEL` (e.g. "HONOR X80 Pro Max")
- 设备代号： `Build.DEVICE`
- 系统版本： Android `Build.VERSION.RELEASE` + API `Build.VERSION.SDK_INT` (e.g. "Android 15 / API 35")
- 安全补丁： `Build.VERSION.SECURITY_PATCH`
- 运行时长： `SystemClock.elapsedRealtime()` formatted as "X 天 X 小时 X 分钟"

**屏幕**
- 分辨率： from `DisplayMetrics` width × height in px (e.g. "2800 × 1264")
- 屏幕密度： `DisplayMetrics.densityDpi` dpi + `density` (e.g. "480 dpi / 3.0x")
- 刷新率： `Display.getRefreshRate()` Hz

**处理器**
- 芯片： `Build.HARDWARE` (e.g. "qcom" — show as-is, do not try to translate it into a marketing name)
- 核心数： `Runtime.getRuntime().availableProcessors()` (e.g. "8 核")
- 架构： `Build.SUPPORTED_ABIS` first entry (e.g. "arm64-v8a")

**存储 (reuse the Cleaner's helpers)**
- 内部存储： used / total + a thin progress bar under the row (same bar style as the Cleaner page if it has one)
- 可用： free space, same GB formatting

**内存**
- 运行内存： total RAM and currently available RAM from `ActivityManager.MemoryInfo` (`totalMem` / `availMem`), formatted the same way as storage
- 已用： total − available, shown as "已用 X GB / 共 Y GB"

**电池 (live values, from the `ACTION_BATTERY_CHANGED` sticky broadcast — register it when the page opens, unregister when it closes)**
- 电量： level %
- 状态： 充电中 / 未充电 / 已充满 (`BatteryManager.EXTRA_STATUS`)
- 充电方式： 交流电 / USB / 无线 (`BatteryManager.EXTRA_PLUGGED`, show "—" if unknown)
- 健康： `BatteryManager.EXTRA_HEALTH` mapped to Chinese: GOOD=良好, OVERHEAT=过热, DEAD=损坏, OVER_VOLTAGE=电压过高, UNSPECIFIED_FAILURE=未知, COLD=过冷
- 温度： `BatteryManager.EXTRA_TEMPERATURE` / 10, one decimal + "°C"
- 电压： `BatteryManager.EXTRA_VOLTAGE` mV, shown as e.g. "4200 mV"
- 技术： `BatteryManager.EXTRA_TECHNOLOGY` (e.g. "Li-ion")
- Do NOT show battery capacity in mAh: there is no reliable public API for it, and a guessed number would be wrong. Leave it out entirely.

### 3. One-tap copy all
- A big button at the bottom of the page: "复制全部信息".
- Tapping it builds one plain-text block and copies it to the clipboard, then shows a toast "已复制全部设备信息". The block format (use the real values, in this exact order and wording):
```
设备信息（应用管家）
品牌型号：HONOR X80 Pro Max
系统：Android 15 / API 35
安全补丁：2026-01-01
屏幕：2800 × 1264，480 dpi，120 Hz
芯片：qcom，8 核，arm64-v8a
存储：已用 68.4 GB / 共 256 GB，可用 187.6 GB
内存：已用 5.2 GB / 共 12 GB，可用 6.8 GB
电池：85%，充电中，良好，32.5°C，4200 mV
```
- If a field is genuinely unavailable on this phone, write "未知" for that field — never leave it blank and never invent a value.

## Do NOT do
- No new permissions (no internet, no location, no phone state). In particular: do NOT show IMEI, serial number, MAC address, phone number, or any account — those need extra permissions and are private. If a value needs such a permission, leave that row out.
- No new Activity, no settings page, no export-to-file, no share sheet (clipboard only), no benchmark / speed test, no ads.
- Do not change any existing page, string, color, or behavior outside the Device Info page.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: open the 设备 page -> every row shows a real value (not blank, not a placeholder); tap 刷新 while charging -> battery % / status update; long-press a row -> only that value is copied; tap 复制全部信息 -> clipboard holds the full block in the format above and the toast shows. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
