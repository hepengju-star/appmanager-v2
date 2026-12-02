# Prompt: Optimize the Freeze page (v2) in 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Optimize the EXISTING "冻结" (Freeze) page — do not rebuild it. The page already works (screenshot state: blue header with snowflake icon, "Stellar 已连接 · 可冻结应用", stats 38 应用 / 13 已冻结 / 0 已选, search box, filter chips 全部 / 已冻结 / 未冻结, app rows with checkbox + icon + name + 冻结 button, bottom bar "已选 0 个" + 冻结选中 / 解冻选中). The only success criterion is: the user can pick apps in advance, the selection survives switching filters and searching, and from the 已选中 view he can freeze everything he picked in one tap on a small round snowflake button. Everything else stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the Freeze page file(s) and the app-list / Shizuku shell helper it already uses. One optimisation, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The Freeze page is already in the pager (`SwipePager`) with the unified UI: same layout, typography and spacing as the other pages, only the top 1/3 header block is blue. Keep that header, its colour, its stats and its wording exactly as they are — do not restyle the page.
- Freezing already works through Stellar (the user's Shizuku fork, Shizuku compatibility layer on): freeze = `am force-stop <package>` then `pm disable-user --user 0 <package>` via the existing Shizuku shell helper; unfreeze = `pm enable <package>`. Do NOT change the freeze mechanism, the protected list (应用管家 itself, the Stellar manager, the current launcher), or the confirm dialog before freezing.
- Selection already exists (checkbox per row, bottom bar counts "已选 X 个", buttons 冻结选中 / 解冻选中). Keep the bottom bar exactly as it is.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## Feature spec — the user's idea, exactly as he described it

### 1. Pre-select, and keep the selection (提前选中)
- Selection is the "freeze later" list: the user ticks apps now, and freezes them all in one tap later.
- The selection must SURVIVE: switching between the filter chips, typing / clearing a search, pressing 刷新, and leaving the Freeze page and coming back. Ticking an app, then switching to 已冻结 and back to 全部, must NOT lose the tick.
- Persist the selected package names in `SharedPreferences` (key: the Freeze page's own key, e.g. `freeze_selected_packages`) so the selection also survives closing and reopening the app. On page open, restore the ticks from there. After a successful 冻结选中, clear only the apps that were actually frozen from the saved selection (apps that failed stay ticked).

### 2. Selection buttons in the empty strip at the bottom of the blue header
- There is an empty strip at the bottom of the top-1/3 blue header, just above the white area / search box (the junction between the blue header and the white list). Put ONE row of three small buttons there, same pill style as the filter chips, same font size:
  1. 全选 — ticks every app currently visible in the list (respecting the current filter + search text; e.g. if the 未冻结 chip is on, it ticks only the visible unfrozen apps, not the frozen ones).
  2. 反选 — flips the tick on every app currently visible in the list (ticked becomes unticked, unticked becomes ticked).
  3. 清空 — unticks everything, in every filter, and clears the saved selection.
- After any of these three, the header stat "已选" and the bottom bar "已选 X 个" update immediately to the new count.

### 3. A fourth filter chip: 已选中, with a round snowflake freeze button next to it
- The filter row becomes four chips, in this order: 全部 / 已冻结 / 未冻结 / 已选中.
- Tapping 已选中 shows ONLY the apps the user has ticked (whatever their frozen state), in the same row style. If nothing is ticked, the list shows an empty state: "还没有选中的应用，先勾选要冻结的应用" and nothing else.
- Immediately to the RIGHT of the 已选中 chip, add ONE small round button (same height as the chips, circular, blue filled like the 冻结选中 button) with a snowflake icon inside it (❄, same snowflake as the header icon — use the app's existing snowflake drawable, do not draw a new one, do not use an emoji).
- Tapping that round snowflake button freezes ALL currently selected apps in one tap. It is the same action as the bottom bar's 冻结选中: same confirm dialog first (listing count + app names, "冻结后应用图标将从桌面消失、收不到通知，数据保留，随时点解冻恢复"), same per-app freeze commands, same toast afterwards ("已冻结 X 个", failures named). It does NOT skip the confirm dialog.
- The round button is greyed out / disabled when 0 apps are selected. Tapping it while disabled does nothing (no toast, no dialog).
- The header stat "已选" is also tappable: tapping it switches the filter to 已选中, so the user can jump straight to his picked list.

### 4. Live counts (no stale numbers anywhere)
- The three header numbers update live after every change, with no refresh needed: 应用 = total user apps in the list, 已冻结 = currently frozen count, 已选 = currently ticked count.
- The bottom bar "已选 X 个" shows the same 已选 count as the header at all times.

## Do NOT do
- No new permissions, no internet, no Device Owner, no suspend / hide / uninstall in this page.
- Do not restyle the page, do not move or remove the bottom bar, do not change the freeze mechanism, the protected list, or the confirm dialog text.
- Do not add a fifth filter chip, a settings page, tags/groups, auto-freeze, or a schedule — v2 is selection + the 已选中 chip + the snowflake button only.
- Do not clear the selection when the user only switches filters or searches — that is the bug this optimisation exists to fix.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: tick 抖音 + 豆包输入法 on 未冻结 -> header 已选 shows 2, bottom bar shows 已选 2 个 -> switch to 全部 and back -> both ticks are still there -> tap header 全选 -> all visible unfrozen apps ticked, count jumps -> tap 已选中 chip -> list shows only the ticked apps -> tap the round snowflake button next to it -> confirm dialog lists the apps -> confirm -> all of them show 已冻结, 已选 drops back to 0, and reopening the app does not bring the old ticks back. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
