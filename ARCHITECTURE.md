# 应用管家 v2 — Architecture

## Overview
- **Language:** Kotlin, **UI:** Jetpack Compose + Material 3
- **Navigation:** `HorizontalPager` (10 pages, frequency-ordered), bottom dot indicator
- **Build:** Gradle 8.x, AGP 8.x, compileSdk 34, minSdk 26, targetSdk 34
- **Package:** `com.dsh.appmanager.v2`, versionName `2.0`, versionCode `2`

## Key Libraries (all via version catalogs or direct declaration)
- **Compose BOM:** `androidx.compose:compose-bom:2024.02.00`
- **Material 3:** `androidx.compose.material3:material3`
- **Lifecycle:** `androidx.lifecycle:lifecycle-viewmodel-compose`
- **Shizuku API:** `dev.rikka.shizuku:api:13.1.5` (Stellar compatibility layer — same API)
- **OkHttp:** `com.squareup.okhttp3:okhttp:4.12.0` (weather page only)
- **Gson:** `com.google.code.gson:gson:2.10.1` (weather JSON parsing)

## Architecture Pattern
- **No DI framework** (keep it simple). ViewModels are plain classes instantiated in composables via `viewModel()` or manual factory.
- **State:** Compose state (`mutableStateOf`, `mutableStateListOf`) + `SharedPreferences` for persistence (page order, usage counts, weather cache, freeze selection, pinned quick settings).
- **Shizuku/Stellar:** Single `ShizukuHelper` object wrapping `IShizukuBinder`, `newProcess`, `pingBinder`, `checkPermission`, `requestPermission`. Used by Cleaner, Freeze, and Shell pages. Detect running state only with `pingBinder()`, never by checking package name `moe.shizuku.privileged.api`.
- **Weather:** `WeatherCache` in-memory + SharedPreferences cache with 30-min TTL. OkHttp for API calls. Host + Key from SharedPreferences, never hard-coded.

## Page Order & Navigation
### Default order (by usage frequency):
1. **Cleaner** — Green `#16A34A`
2. **App Manager** — Blue `#2563EB`
3. **Quick Settings** — Cyan `#0891B2`
4. **Weather** — Sky Blue `#0284C7`
5. **File Manager** — Amber `#D97706`
6. **Clock** — Pink `#DB2777`
7. **Freeze** — Ice Blue `#7DD3FC`
8. **Device Info** — Slate `#334155`
9. **Recorder** — Orange `#EA580C`
10. **Shell** — Purple `#7C3AED`

### Auto-sort
- Each page open increments a counter in SharedPreferences.
- On app start, pages are sorted by open count (descending).
- Sort is applied at startup only — never while the user is swiping.
- Manual long-press drag reorder overrides auto-sort for affected pages.
- "Reset to auto-sort" action clears manual order and re-applies count order.

### Hamburger Menu
- ☰ button at top right of every page, identical position/size.
- Dropdown lists all 10 pages in current order, highlights current page and marks "当前".
- Tap item → jump to that page, close menu.
- Tap outside / Back → close menu.
- Swiping pages updates the highlight.

## Page Layout Convention
Each page uses the same structure:
```
┌──────────────────────┐
│ Header (1/3 height,  │
│ page color gradient, │
│ icon + page title,   │
│ stats if applicable) │
├──────────────────────┤
│ Content area         │
│ (self-contained      │
│  scroll)             │
└──────────────────────┘
```
- **Page background:** `#F6F7F9`
- **Cards:** white, 20dp radius, soft shadow
- **Text:** primary `#1C1C1E`, secondary `#8E8E93`
- **Icons:** Material Symbols line style

## Permissions
Declared in manifest, requested at runtime:
- `INTERNET` — weather page
- `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION` — weather auto-location
- `RECORD_AUDIO` — recorder page
- `FOREGROUND_SERVICE` — (if needed for media playback)

## Freeze Page Layout (v4 fix)
```
┌──────────────────────────┐
│ Blue header (fixed)      │
├──────────────────────────┤
│ 已选 section (FIXED h)   │ ← internal scroll
├──────────────────────────┤
│ Search + filter chips    │ ← fixed
├──────────────────────────┤
│ Main app list (weight 1) │ ← own scroll
├──────────────────────────┤
│ Bottom bar (fixed)       │
└──────────────────────────┘
```
- No shared scroll. Fixed heights, weight-based layout.
- Selection persists freeze/unfreeze; only explicit cancel removes.

## GitHub Actions Build
- Ubuntu latest, JDK 17
- `gradle/actions/setup-gradle`
- `keytool` generates ephemeral keystore in workflow
- `assembleRelease` with keystore signing config
- Upload APK as artifact