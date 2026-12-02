# Prompt: Add a Recorder page to 应用管家 (App Manager)

> Send this to DeepSeek / DSH Go as-is. Do not add anything else to the message.

---

## GOAL (the only success criterion)

Add ONE new page, "录音" (Recorder), to the existing 应用管家 app (`com.dsh.appmanager`, Kotlin), so the user can record voice memos in high quality, see all recordings saved in the Android system default recorder folder, and play any of them inline in the list. Everything else in the app stays exactly as it is.

## OUTPUT-FIRST RULE

Make your first code Edit within ~15 tool calls. Reading without writing is not progress. Do not do broad file sweeps: read only the pager/main activity, the existing list-row UI, and the file-list code you need to reuse. One feature, one round, verify by building.

## Context (what already exists — reuse it, do not rebuild it)

- The app is a multi-page tool app with a swipeable pager (`SwipePager`): App Manager, File Manager, Cleaner, Shell, Clock. Add "录音" as one more page in the same pager.
- UI is unified across all pages: same layout, same typography and spacing, only the top 1/3 header block changes color per page. Keep that rule: the Recorder page uses the same layout and components, with its own header color (pick a distinct one, e.g. a warm orange/red for recording).
- All UI text is Simplified Chinese, matching the rest of the app.
- A file list with rows, search and sort already exists (`FileManagerView`, `FileAdapter`, `FileCatalog`). Reuse its row style and patterns.
- Do NOT change `versionCode` (1) / `versionName` ("1.0"), the package name, the signing keystore, or any other page. Build and sign exactly the way the previous builds were done so the APK still installs over the existing app without uninstalling.

## Feature spec

### 1. Recording (high quality)
- Use `MediaRecorder` with `AudioSource.MIC`, output format MPEG-4, encoder AAC-LC, 128 kbps bit rate, 44,100 Hz sample rate, stereo. This is the "good quality" requirement — do not use AMR or low-bitrate defaults.
- Record button: one big round button on the page. Tap to start (show live timer `00:00` counting up and a simple level/amplitude indicator), tap again to stop and save. While recording, the page must keep the screen from sleeping.
- Ask for `RECORD_AUDIO` at runtime when the user taps record for the first time. If denied, show a short toast ("需要录音权限才能录音") and do nothing else.
- File name: `录音_yyyyMMdd_HHmmss.m4a` (e.g. `录音_20261126_204500.m4a`).

### 2. Storage location (system default recorder folder)
- Save to the Android system default recorder folder: on Android 10+ insert into `MediaStore.Audio.Media` with `RELATIVE_PATH` = `Recordings`; on older versions (or as fallback) save to the `Recordings` directory under external storage. Do NOT invent a custom app folder.
- The list below must show ALL audio files in that same folder, including ones recorded by the system recorder or other apps — not only files this app recorded.

### 3. Recording list
- Below the record button, list the recordings newest first. Each row shows: file name, duration, file size, and date/time.
- Empty state when the folder has no recordings: show "还没有录音" (and nothing else).
- Long-press or a small delete icon on a row deletes that file after a confirm dialog ("删除后无法恢复"). Deleting removes the file from storage, not just from the list.
- Refresh the list automatically after a recording finishes and after a delete.

### 4. Playback (inline, NO new screen)
- Do NOT open a new Activity or a full player screen. Tapping a row expands a small player directly under that row: play/pause button, a seek bar showing progress, current time / total time. Tapping the row again (or another row) collapses it.
- Dragging the seek bar seeks. Only one recording plays at a time — starting another one stops the current one. When playback finishes, the player collapses back and the play button resets.
- Use `MediaPlayer`, release it when the player collapses, when the page is left, and when the app is paused. Handle errors with a toast ("播放失败") instead of crashing.
- While playing, the row shows a small playing indicator.

## Do NOT do
- No new permissions except `RECORD_AUDIO` (no internet, no location, no contacts).
- No new Activity, no separate player UI, no settings page, no waveform editor, no cloud upload, no format picker.
- Do not change any existing page, string, color, or behavior outside the Recorder page.

## Verify before finishing
- Build the APK and confirm it compiles with no errors. Confirm the APK installs over the existing app (same signature, same package) without requiring uninstall.
- Self-check the flow once in your head against the spec: record 5 seconds -> file appears in the system `Recordings` folder -> list shows it with correct duration -> tap -> inline player appears with working pause and seek -> delete removes the file. If any step cannot work as written, say which one and fix it — do not silently drop a requirement.
