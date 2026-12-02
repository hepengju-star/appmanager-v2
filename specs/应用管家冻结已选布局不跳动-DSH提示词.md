# Prompt: Fix the Freeze page layout jump (v4) in 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Fix ONLY the layout jumping on the EXISTING "冻结" (Freeze) page — do not rebuild the page, do not change the freeze logic, do not change the selection logic. The only success criterion is: selecting or deselecting an app in the main list NEVER moves the main list up or down. The 已选 section changes size inside its own box only; the main list stays exactly where it was. Everything else stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the Freeze page layout file(s). One layout fix, one round, verify by building.

## Context (what already exists, and what DeepSeek got wrong last time)

- The Freeze page already works: blue header, "Stellar 已连接", stats, a 已选 section at the top, search box, filter chips 全部 / 已冻结 / 未冻结, the main third-party app list below, bottom bar. Freezing works via Stellar (Shizuku compatibility layer). Selection logic is already correct per the v3 prompt: 已选 is persistent, freezing never clears it, only an explicit cancel at the top removes an app from it. Do NOT touch any of that.
- **The bug, in the user's own words:** the previous change put 已选 and 全部 in the SAME scrolling page, connected together. So when he ticks an app in 全部, the 已选 section above grows by one app, and the whole page below is pushed down a bit. When he unticks an app, the 已选 section above shrinks by one app, leaving a gap, and the page below jumps up to fill that gap. The whole screen keeps shifting up and down with every tap.
- **What the user actually wants:** the filling must happen INSIDE the top section only. When an app is added to 已选, it fills downward inside the 已选 box; when one is removed, the apps below it inside the 已选 box move up to fill its spot — inside that box only. The main list below must NOT move up to fill a gap, and must NOT be pushed down when 已选 grows.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## The correct layout (do it exactly this way — this is the whole fix)

The page must NOT be one long scroll. It is TWO independent zones, stacked, each with its own fixed position:

```
┌─────────────────────────────┐
│ Blue header (fixed height)  │  <- never moves
├─────────────────────────────┤
│ 已选 section (FIXED height, │  <- height NEVER changes
│  its own internal scroll)   │     items fill inside it only
├─────────────────────────────┤
│ Search + filter chips       │  <- fixed position, never moves
│ (fixed height)              │
├─────────────────────────────┤
│ Main app list (its own      │  <- starts at a FIXED Y,
│  scroll, fills the rest     │     scrolls independently,
│  of the screen)             │     never moves up or down
├─────────────────────────────┤
│ Bottom bar (fixed)          │  <- never moves
└─────────────────────────────┘
```

Implementation rules — all of them are mandatory, not suggestions:
1. **No single shared scroll.** Do NOT put the header + 已选 + search + filters + main list inside one `LazyColumn`, one `ScrollView`, or one `Column` with `verticalScroll`. That single-scroll structure is the cause of the bug. Use a root `Column` with NO scroll, and give the main list `Modifier.weight(1f)` so it takes the remaining screen height and scrolls by itself.
2. **已选 section has a FIXED height, always.** Set it to a fixed value that fits the title row + 3 app rows (for example 196dp total — pick the exact number from the existing row height, title height + 3 × row height, and write that number in the code as a constant). Its height must be the SAME when 0 apps are selected, when 1 is selected, and when 10 are selected. When 0 are selected, show the text "还没有选中的应用" INSIDE that same fixed-height box. When 1 or 2 are selected, the remaining space inside the box stays blank — the main list below does NOT move up to fill it. When more than 3 are selected, the 已选 box scrolls INTERNALLY (its own `LazyColumn` / scroll inside the box) — the box itself still does not grow.
3. **Inside the 已选 box, items fill top-down.** A newly selected app is appended at the BOTTOM of the 已选 list, inside the box. When an app is removed from 已选, the apps below it inside the box move up to fill its spot — inside the box only. No item, no gap, and no movement ever crosses the boundary of the 已选 box into the main list.
4. **Main list starts at a FIXED Y and never moves.** Its top edge is directly below the search + filter row, at the same Y on every frame. It has its own scroll. Selecting or deselecting an app must not change its scroll position, its first visible item, or its top Y by even 1dp. Do not call `scrollToItem`, `animateScrollToItem`, or any scroll reset on the main list when the selection changes. Use stable keys (`packageName`) for main-list rows so Compose does not re-lay them out on selection changes.
5. **No layout animation on the boundary.** Do NOT add `animateContentSize`, `animateItemPlacement`, or any size animation to the 已选 section, the search row, the filter row, or the main list container. Animating the height is what makes the jump visible even when the final position is right.

## Do NOT do
- Do NOT put 已选 and 全部 back into one shared scroll container, in any form — not a `LazyColumn` with two item types, not a `Column` with `verticalScroll`, not a nested scroll. That is the exact mistake the last change made.
- Do NOT make the 已选 section `wrapContentHeight` / height-by-content. Its height must be a fixed constant.
- Do NOT change the freeze mechanism, the selection persistence rules from v3 (freezing never clears 已选, only an explicit cancel at the top removes an app), the protected list, the confirm dialog, or any other page.
- Do NOT restyle the page, do NOT move the search box, the filter chips, or the bottom bar.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the fix with this exact test, in your head against the layout code (and on the device if you can): note the Y position of the first visible app row in the main list and the Y position of the search box. Tick an app in 全部 -> the 已选 box gains one row INSIDE its fixed height, and the search box Y and the main list's first visible row Y are EXACTLY the same as before. Tick 3 more apps -> same, nothing below moves. Untick one app -> its row disappears from the 已选 box, the rows below it inside the box move up, and the search box Y and the main list's first visible row Y are STILL exactly the same. If any step moves the main list up or down by any amount, the fix is not done — do not report it as fixed.
