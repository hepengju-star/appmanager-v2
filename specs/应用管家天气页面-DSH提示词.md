# Prompt: Add a Weather page (QWeather / 和风天气) to 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Add ONE new page, "天气" (Weather), to the existing 应用管家 app (`com.dsh.appmanager`, Kotlin), showing detailed weather for the user's current location, using the QWeather (和风天气) API. The user explicitly allows internet for this page and wants auto-location. Everything else in the app stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the pager/main activity, the existing list-row UI, and the networking / permission code if any exists (if none exists, write the smallest networking code needed, in one file). One feature, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The app is a multi-page tool app with a swipeable pager (`SwipePager`): App Manager, File Manager, Cleaner, Shell, Clock, Recorder, Quick Settings, Device Info, Freeze. Add "天气" as one more page in the same pager.
- UI is unified across all pages: same layout, same typography and spacing, only the top 1/3 header block changes color per page. Keep that rule: the Weather page uses the same layout and components, with its own header color (pick a distinct sky blue, not already used by another page).
- **Page-as-a-block rule (user's own rule):** each page is ONE block. The Weather page is a single self-contained block with its own internal scroll. It must NOT share a scroll container with any other page, and nothing on this page may move any other page. Its internal sections scroll inside the Weather page only.
- All UI text is Simplified Chinese, matching the rest of the app.
- This is the FIRST page in the app that needs the internet. All other pages stay offline. Do NOT add internet use to any other page.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## Feature spec

### 1. Permissions (only these two new ones)
- Add `INTERNET` (needed for the weather API — user approved it).
- Add `ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION` (needed for auto-location — user approved it).
- Ask for location at runtime ONLY when the user taps the "定位" button or the first time the Weather page opens with no city saved yet. If denied, do NOT crash and do NOT keep asking: fall back to the saved city, or to the default city 泸州 (see §4), and show a small note "未给定位权限，显示泸州天气，点城市可切换".

### 2. QWeather API — Host + Key come from Settings, NEVER hard-coded
- QWeather no longer supports the old public domains. Do NOT use `devapi.qweather.com`, `api.qweather.com`, or `geoapi.qweather.com` — requests to those will be rejected before the key is even checked.
- The user has a dedicated API Host, shaped like `xxxx.qweatherapi.com`, and an API Key. Both are entered by the user in the Weather page's own settings area (see §5) and stored in `SharedPreferences`. The app builds every request as `https://<HOST>/<path>?location=<location>&key=<KEY>`.
- Endpoints to call, all on that same Host, all with `key` as a query parameter:
  - City lookup (by name): `GET /geo/v2/city/lookup?location=<city name>&key=<KEY>` — returns the LocationID; use the first result whose `adm2` / name matches.
  - City lookup (by coordinates, for auto-location): `GET /geo/v2/city/lookup?location=<longitude>,<latitude>&key=<KEY>`
  - Current: `GET /v7/weather/now?location=<LocationID>&key=<KEY>`
  - Hourly 24h: `GET /v7/weather/24h?location=<LocationID>&key=<KEY>`
  - Daily 7d: `GET /v7/weather/7d?location=<LocationID>&key=<KEY>`
  - Air quality now: `GET /v7/air/now?location=<LocationID>&key=<KEY>`
  - Warnings now: `GET /v7/warning/now?location=<LocationID>&key=<KEY>`
  - Sun today: `GET /v7/astronomy/sun?location=<LocationID>&date=<yyyyMMdd>&key=<KEY>`
  - Life indices (1 day): `GET /v7/indices/1d?type=1,2,3,5,9&location=<LocationID>&key=<KEY>` (1=运动, 2=洗车, 3=穿衣, 5=紫外线, 9=晾晒 — if any type is not available on the free plan, skip that one and show the rest, do not fail the whole page)
- One refresh = one set of calls, in parallel, with a 10-second timeout each. If any single call fails, show the sections that succeeded and "暂无数据" for the failed one — never blank the whole page for one failed call.
- Quota guard (free plan is ~1000 calls/day): cache the last successful full response in `SharedPreferences` / a local JSON file, and do NOT re-fetch if the cache is less than 30 minutes old. A manual refresh (pull or button) always re-fetches. No background polling, no scheduled fetch, no fetch when the Weather page is not open.

### 3. Detailed display (in this exact order, top to bottom, all inside the Weather page's own scroll)
1. **Current (top 1/3 header area):** city name (large), current temperature (very large, e.g. "24°"), weather text + icon, feels-like temperature, today's high / low, wind direction + wind speed, humidity, and "更新于 HH:mm" at the bottom. A "定位" button and a "刷新" button sit in this header.
2. **Warning banner (only if there is a warning):** a red/orange strip directly under the header showing the warning title + level (e.g. "暴雨黄色预警"), tapping it expands the warning text. If there is no warning, this strip does not appear at all — it must not leave an empty gap.
3. **24-hour forecast:** a horizontal scrolling row, one card per hour: time (e.g. "14时"), weather icon, temperature, precipitation probability. Highlight the current hour.
4. **7-day forecast:** one row per day: date + weekday (e.g. "11月28日 周五", today shown as "今天"), day weather icon + text, night text, high / low temperature with a small temperature-range bar, precipitation probability, wind.
5. **Details grid (2 columns):** 湿度, 风速, 风向, 降水量, 气压, 能见度, 紫外线指数, 日出, 日落, 空气质量 AQI + 等级 (e.g. "良"), PM2.5, PM10. Show the real value from the API; if a value is missing, show "—", never invent one.
6. **Life indices:** one row per index that came back: 穿衣, 紫外线, 运动, 洗车, 晾晒 — each with its level + short advice text from the API.

### 4. City + auto-location
- **Auto-location (default):** on first open, if location permission is granted, get the last known location (GPS / network, whichever returns first, timeout 10 seconds), reverse-lookup the city via the Geo API above, and show that city's weather. Show the city name that was actually resolved, so the user can see what the定位 found.
- **Manual city:** a search box at the top of the page (under the header). Typing a city name calls the Geo lookup and shows matching cities; tapping one switches to it and saves it as the current city. The saved city list keeps the last 5 cities used, shown under the search box as tappable chips.
- **Default city:** if there is no location, no permission, and no saved city, default to 泸州. The user's other city, 达州, must be findable by typing it in the search box.
- Switching city re-fetches all sections in §3 for the new city (respecting the 30-minute cache per city).

### 5. Host + Key settings (on the Weather page itself, no separate settings screen)
- At the bottom of the Weather page, a small section titled "和风天气设置": two text fields, "API Host" (placeholder e.g. `xxxx.qweatherapi.com`, no `https://`, no trailing `/`) and "API Key", plus a "保存并测试" button.
- The Key field masks its input (password-style dots). The Host and Key are stored ONLY in `SharedPreferences` — never hard-coded in source, never written to a file the user can see, never logged.
- "保存并测试" saves both, then calls the Current endpoint once for the current city and shows "连接成功" or the exact error from the API (e.g. "Key 无效", "Host 不对", "无网络") in a toast + a small red note under the button.
- If Host or Key is empty / not yet saved, the whole weather area above shows a setup state instead of fake data: "还没填和风天气的 Host 和 Key，填好保存后就能看天气" + a button that scrolls to the settings section. No placeholder temperatures, no sample city data.

### 6. Offline / cache behaviour
- If there is no network, show the cached data (if any) with a clear note at the top: "离线，显示上次更新于 HH:mm 的数据". If there is no cache either, show "无网络，也没有缓存数据，联网后点刷新".
- Every successful fetch updates the cache and the "更新于" time. A failed fetch never overwrites a good cache.

## Do NOT do
- Do NOT hard-code the Host or the Key anywhere in the code, in a string resource, or in a sample / test value. If you need a value to compile, use empty strings.
- Do NOT use the old public domains (`devapi.qweather.com`, `api.qweather.com`, `geoapi.qweather.com`).
- Do NOT add location or internet use to any other page. Do NOT add a widget, a notification, a background service, or a scheduled weather refresh.
- Do NOT show a fake / sample forecast when the API is not configured or has failed.
- Do not change any existing page, string, color, or behavior outside the Weather page.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: Host + Key empty -> setup state, no fake weather; fill Host + Key, 保存并测试 -> "连接成功"; tap 定位 (permission granted) -> city resolves and all sections fill; deny location -> falls back to 泸州 with the note; type 达州 in search -> switches city; turn off network -> cached data shows with the offline note; refresh twice within 30 minutes without changing city -> second refresh uses the cache and does not call the API again. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
