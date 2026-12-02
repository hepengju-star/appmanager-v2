# Prompt: Fix the Selected-list logic on the Freeze page (v3) in 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Fix ONLY the selection logic on the EXISTING "冻结" (Freeze) page — do not rebuild the page. The current (v2) logic is wrong, and this prompt corrects it. The only success criterion is: 已选 is a persistent list of its own. Freezing an app NEVER removes it from 已选. The ONLY way an app leaves 已选 is the user explicitly cancelling it at the top. Everything else stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the Freeze page file(s) and the selection code v2 added. One logic fix, one round, verify by building.

## Context (what already exists, and what was wrong in v2)

- The Freeze page already works: blue header, "Stellar 已连接", stats, search box, filter chips 全部 / 已冻结 / 未冻结, app rows with checkbox + icon + name + 冻结 button, bottom bar "已选 X 个" + 冻结选中 / 解冻选中, freezing via Stellar (Shizuku compatibility layer) with `pm disable-user` / `pm enable`.
- **The v2 bug to fix:** v2 said "after a successful 冻结选中, clear only the apps that were actually frozen from the saved selection". That is WRONG and is exactly what the user complained about. It made 已选 disappear the moment an app was frozen, so the user had to re-pick the same apps every time to unfreeze them. Remove that behaviour entirely.
- The user does NOT select in the 全部 filter. Selection happens in the third-party (user-installed) app list itself — tap an app there to select it — and the selection lives in its own 已选 list, independent of which filter chip is on.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## The correct selection model (this replaces v2's selection rules entirely)

There are TWO separate things, and they must never be mixed up:
1. **已选 (the selection):** the set of apps the user picked. It is stored in `SharedPreferences` (same key v2 used, keep it) and survives filter switches, searches, refreshes, leaving the page, and closing/reopening the app.
2. **已冻结 (the frozen state):** whether an app is currently disabled, read live from `PackageManager.getApplicationEnabledSetting()`. It is a fact about the app, not about the selection.

Rules, in order of importance:
- **Freezing NEVER changes 已选.** Freeze an app, and it stays in 已选, now shown with status 已冻结. Unfreeze it, and it stays in 已选, now shown with status 正常使用. Freezing all selected apps leaves the 已选 list exactly as it was, so the user can unfreeze the same set later without re-picking anything.
- **Unfreezing NEVER changes 已选 either.** Same rule, both directions.
- **The ONLY way an app leaves 已选 is an explicit cancel at the top.** That means: tapping the × / 取消选择 button on that app in the top 已选 section (see §1), or unticking its checkbox in the main list. Nothing else — not freezing, not unfreezing, not switching filters, not searching, not refreshing — removes anything from 已选.

## Feature spec

### 1. A 已选 section at the top of the page (this is the user's 已选列表)
- Directly under the blue header, above the search box, add a section titled "已选" with the live count, e.g. "已选 3 个". It is visible ONLY when at least one app is selected; when 0 are selected, the whole section is hidden (no empty box, no placeholder text).
- Inside this section, list the selected apps as rows, same row style as the main list: icon + app name + current frozen status (已冻结 / 正常使用, live from the PackageManager, updated on refresh) + a small "×" / "取消选择" button on the right of each row.
- Tapping that × is the cancel the user described: that ONE app disappears from this 已选 list below it, and its checkbox in the main list below unticks at the same time. It does NOT freeze or unfreeze the app — it only removes it from 已选, whatever its frozen state is.
- The section header row also has two buttons: "清空" (removes ALL apps from 已选 at once, after no confirmation — cancelling a selection is not destructive, the apps themselves are untouched) and the round snowflake button (same as v2: circular, blue filled, snowflake icon, freezes ALL currently selected apps in one tap, with the same confirm dialog as 冻结选中, greyed out when 0 are selected).

### 2. Selecting in the main (third-party) app list
- The main list below is the third-party (user-installed) app list, with the existing search box and filter chips 全部 / 已冻结 / 未冻结. Those chips are for BROWSING only.
- Tapping an app's checkbox in the main list adds it to 已选 (it appears in the top section immediately) or removes it (it disappears from the top section immediately). Tapping the row itself still only toggles the checkbox, as before.
- Selection works from ANY filter chip, not only 全部: the user can tick an app while looking at 未冻结, and tick a frozen app while looking at 已冻结. Switching chips never changes 已选, and 已选 never depends on which chip is on.
- The v2 "已选中" filter chip is REMOVED. There is no fourth chip — 已选 is the top section, not a filter. The filter row goes back to three chips: 全部 / 已冻结 / 未冻结.

### 3. Keep everything else from v2
- Keep the three small buttons in the empty strip at the bottom of the blue header: 全选 / 反选 / 清空. They operate on the apps currently visible in the main list (respecting the current filter + search), and they only change 已选 — 全选 adds the visible apps to 已选, 反选 flips them, 清空 empties 已选. They do NOT freeze or unfreeze anything.
- Keep the bottom bar "已选 X 个" + 冻结选中 / 解冻选中 exactly as it is. Keep the header stats (应用 / 已冻结 / 已选) live and in sync with the top section.
- Keep the freeze mechanism, the protected list (应用管家 itself, the Stellar manager, the current launcher), and the confirm dialog before any freeze.

## Do NOT do
- No new permissions, no internet, no Device Owner, no suspend / hide / uninstall in this page.
- Do NOT clear, shrink, or rebuild 已选 on freeze, unfreeze, refresh, filter switch, or search. Do NOT re-add the "已选中" filter chip.
- Do not restyle the page, do not change the freeze mechanism, the protected list, or the confirm dialog text.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec, in this exact order: (1) in the main list, tick 抖音 -> it appears in the top 已选 section, header 已选 shows 1; (2) tap the round snowflake button in the 已选 section -> confirm -> 抖音 freezes -> the top 已选 section STILL shows 抖音, now with status 已冻结, header 已选 still shows 1; (3) tap 解冻选中 in the bottom bar -> 抖音 unfreezes -> it is STILL in 已选, now 正常使用; (4) tap the × on 抖音's row in the top 已选 section -> 抖音 disappears from 已选, header 已选 shows 0, and the top section hides itself; (5) tick an app while on the 已冻结 chip, then switch to 全部 -> the tick is still there. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
