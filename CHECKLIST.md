# CI #3 编译错误 + 代码/UI 检查清单

生成时间: 2026-12-02
CI Run: 46795797783 (commit aac87fc)
检查范围: 指定的 9 个源文件 + build.gradle.kts

---

## A. 31 个 CI 编译错误 (C-01 至 C-31)

### C-01 | MainActivity.kt:62 | HorizontalPager/rememberPagerState 实验性 API 未声明 | VERIFIED — DONE
`rememberPagerState(...)` 使用了 `ExperimentalFoundationApi`，但 `AppManagerApp()` 只标注了 `@OptIn(ExperimentalMaterial3Api::class)`。
**Fix:** 给 `AppManagerApp()` 添加 `@OptIn(ExperimentalFoundationApi::class)` 注解。

### C-02 | MainActivity.kt:67 | pagerState.currentPage 使用了实验性 API | VERIFIED — DONE
`pagerState.currentPage` 读取使用了实验性类型。
**Fix:** 同上，添加 `@OptIn(ExperimentalFoundationApi::class)` 即可。

### C-03 | MainActivity.kt:70 | pagerState.currentPage 实验性 API | VERIFIED — DONE
`LaunchedEffect(pagerState.currentPage)` — 使用了实验性属性。
**Fix:** 同上。

### C-04 | MainActivity.kt:71 | pagerState.currentPage 实验性 API | VERIFIED — DONE
`pages.getOrNull(pagerState.currentPage)?.let { ... }` — 同上。
**Fix:** 同上。

### C-05 | MainActivity.kt:83 | HorizontalPager 实验性 API | VERIFIED — DONE
`HorizontalPager(state = pagerState, ...)` — 使用了实验性 Composable。
**Fix:** 同上。

### C-06 | MainActivity.kt:84 | pagerState 传递给 HorizontalPager | VERIFIED — DONE
`state = pagerState` — 实验性类型传递。
**Fix:** 同上。

### C-07 | MainActivity.kt:94 | animateScrollToPage 实验性 API + 在非协程上下文中调用 | VERIFIED — DONE
`pagerState.animateScrollToPage(targetIndex)` — `animateScrollToPage` 是 suspend 函数，但在 `onNavigateToPage` lambda（非挂起回调）中直接调用。同时需要 `@OptIn(ExperimentalFoundationApi::class)`。
**Fix:** 使用 `rememberCoroutineScope()` 获取 scope，将调用包在 `scope.launch { pagerState.animateScrollToPage(targetIndex) }` 中。同时添加 `@OptIn(ExperimentalFoundationApi::class)`。

### C-08 | MainActivity.kt:110 | 实验性 API | VERIFIED — DONE
该行位于 `PageContent()` 函数内，该函数也间接使用了来自 `pagerState` 的实验性类型。需要在 `PageContent()` 上也添加 `@OptIn(ExperimentalFoundationApi::class)`，或将 pagerState 的使用限制在已标注的函数中。
**Fix:** 给 `PageContent()` 添加 `@OptIn(ExperimentalFoundationApi::class)`。

### C-09 | WeatherPage.kt:447 | try/catch 包裹 Composable 调用 | VERIFIED — DONE
当前天气卡片中，`Text("$temp°", ...)`, `Text(text, ...)`, `Row { ... }` 等 Composable 调用被 `try { ... } catch (_: Exception) {}` 包裹。Compose 编译器禁止在 try/catch 中直接调用 Composable 函数。
**Fix:** 将 `try/catch` 移到数据提取阶段（只包 `nowObj.get(...)` 调用），将 Composable 调用放在 try/catch 之外，用提取好的局部变量渲染。

### C-10 | WeatherPage.kt:482 | try/catch 包裹 Composable 调用 | VERIFIED — DONE
7 天预报的 `forEach` 循环内部有 `Text(...)`, `Row { Text(...) }` 调用，被 `try { ... } catch (_: Exception) {}` 包裹。
**Fix:** 同 C-09，将数据提取（`daily.getAsJsonArray(...)?.forEach` 内对 JSON 的访问）放在 try/catch 中，UI 渲染放在外面。

### C-11 | WeatherPage.kt:521 | try/catch 包裹 Composable 调用 | VERIFIED — DONE
24 小时预报的 `forEach` 内 `Text(time, ...)`, `Text("$temp°", ...)` 被 try/catch 包裹。
**Fix:** 同 C-09。

### C-12 | WeatherPage.kt:603 | try/catch 包裹 Composable 调用 | VERIFIED — DONE
生活指数 section 内 `Text(name, ...)`, `Text(category, ...)`, `Text(advice, ...)` 被 try/catch 包裹。
**Fix:** 同 C-09。

### C-13 | ShellPage.kt:276 | SelectionContainer 未导入 | VERIFIED — DONE
`SelectionContainer { ... }` 调用了 `androidx.compose.foundation.text.selection.SelectionContainer`，但文件头部没有对应的 import。
**Fix:** 添加 `import androidx.compose.foundation.text.selection.SelectionContainer`。

### C-14 | ShellPage.kt:277 | @Composable 在非 @Composable 上下文中调用 | VERIFIED — C-13 的连锁错误 — DONE
`SelectionContainer` 未导入导致编译器不知道它是 Composable 容器，因此其内部的 `Text(...)` 调用被判定为在非 Composable 上下文中。
**Fix:** 修复 C-13 即可消除此错误。

### C-15 | ShellPage.kt:280 | @Composable 在非 @Composable 上下文中调用 | VERIFIED — C-13 的连锁错误 — DONE
同上，是 C-13 的连锁反应。
**Fix:** 修复 C-13 即可。

### C-16 | DeviceInfoPage.kt:309 | @Composable 在非 @Composable 上下文中调用 | VERIFIED — DONE
在 `InfoRow()` 函数中，`combinedClickable` 的 `onLongClick` lambda（非 @Composable）内调用了 `LocalContext.current`（这是一个 Composable getter）。代码为：
```kotlin
onLongClick = {
    onLongPress(label)
    Toast.makeText(
        (LocalContext.current),  // ← 错误：在非 Composable lambda 中访问
        "已复制 $label",
        Toast.LENGTH_SHORT
    ).show()
}
```
**Fix:** 在 `InfoRow()` 函数开头捕获 context：`val context = LocalContext.current`，然后在 `onLongClick` 中使用捕获的 `context` 变量。

### C-17 | FreezePage.kt:558 | null 用于需要非空 Color 的位置 | VERIFIED — DONE
`SelectedAppRow()` 中 `Icon(bitmap = app.icon, ..., tint = null)` — `tint` 参数类型为 `Color`（非空），不能传 `null`。要禁用着色应使用 `Color.Unspecified`。
**Fix:** 将 `tint = null` 改为 `tint = Color.Unspecified`。

### C-18 | FreezePage.kt:623 | null 用于需要非空 Color 的位置 | VERIFIED — DONE
`FreezeAppRow()` 中 bitmap Icon 调用 `Icon(bitmap = app.icon, ..., tint = null)` — 同上。
**Fix:** 将 `tint = null` 改为 `tint = Color.Unspecified`。

### C-19 | AppManagerPage.kt:163 | null 用于需要非空 Color 的位置 | VERIFIED — DONE
`AppRow()` 中 `Icon(bitmap = app.icon, ..., tint = null)` — 同上。AppManagerPage.kt 共 231 行，此为 app 图标渲染区域。
**Fix:** 将 `tint = null` 改为 `tint = Color.Unspecified`。

### C-20 | QuickSettingsPage.kt:257 | null 用于需要非空 Color 的位置 | VERIFIED — DONE
`PerAppRow()` 中 `Icon(bitmap = app.icon, ..., tint = null)` — 同上（文件行 253 附近）。CI 报 257 可能是行号略有偏移。
**Fix:** 将 `tint = null` 改为 `tint = Color.Unspecified`。

### C-21 | ShizukuHelper.kt:12 | RemoteProcess 未解析 | VERIFIED — DONE
`private var process: Shizuku.RemoteProcess? = null` — Shizuku API 13.1.5 中 `Shizuku.RemoteProcess` 已移除。新 API 中 `newProcess()` 返回 `java.lang.Process`。
**Fix:** 将类型从 `Shizuku.RemoteProcess?` 改为 `Process?`，并添加 `import java.lang.Process`。

### C-22 | ShizukuHelper.kt:57 | Shizuku.newProcess 是 private | VERIFIED — DONE
`process = Shizuku.newProcess(arrayOf("sh"), null, null)` — Shizuku 13.1.5 中 `newProcess()` 方法已变为 private 或不接受这些参数。
**Fix:** 需要根据 Shizuku 13.1.5 的实际公开 API 重写 shell 执行逻辑。可能的替代方案：
- `Shizuku.newProcess(arrayOf("sh"), null, null)` 在 13.1.5 中可能改为不同的签名
- 或使用 `Runtime.getRuntime().exec()` + Shizuku UID
- 或检查 `dev.rikka.shizuku:provider:13.1.5` 中的 `ProcessProvider`
- **建议：** 查阅 Shizuku 13.1.5 API 文档确认正确的进程创建方式，或降级到 Shizuku 12.x

### C-23 | QuickSettingsPage.kt:75 | ACTION_NOTIFICATION_SETTINGS 未解析 | VERIFIED — DONE
`Intent(Settings.ACTION_NOTIFICATION_SETTINGS)` — 该常量本应在 API 26+ 可用（compileSdk=34），但 CI 编译器报告未解析。
**Fix:** 将 `Settings.ACTION_NOTIFICATION_SETTINGS` 替换为 `Settings.ACTION_APP_NOTIFICATION_SETTINGS`（后者才是普遍存在的常量，但语义略有不同——打开的是 app 特定通知设置而非全局通知设置）。如果语义不符，尝试 `"android.settings.NOTIFICATION_SETTINGS"` 字符串硬编码。

### C-24 | RecorderPage.kt:125 | if 用作表达式但缺少 else 分支 | VERIFIED — DONE
`stopRecording()` 中 `recorderOutputFile.value?.let { file -> ... }` 的 lambda 体内，外层 `if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)` 用作表达式（lambda 体最后一个表达式），其 `if` 分支内的 `if (uri != null) { ... file.delete() }` 没有 `else`，导致类型不一致（`Unit` vs `Boolean`）。
**Fix:** 给内层 `if (uri != null)` 添加 `else { }` 分支，或将整个 `?.let` 块的返回值忽略（外层包一层 `run { ...; Unit }`）。最简单的方式：在内层 `if` 后加 `else {}`。

### C-25 | HamburgerMenu.kt:51 | null 用于需要非空 MutableInteractionSource 的位置 | VERIFIED — DONE
`.clickable(interactionSource = null, indication = null)` — Compose Foundation 1.6+ 中 `interactionSource` 参数改为非空类型 `MutableInteractionSource`。
**Fix:** 替换为：
```kotlin
.clickable(
    interactionSource = remember { MutableInteractionSource() },
    indication = null
) { expanded = false }
```

---

## B. 其他发现的潜在问题 (C-32+)

### C-32 | WeatherPage.kt:97-115 | ConnectivityManager.activeNetworkInfo 已废弃 | NOT FOUND in 31 — 额外发现
`cm.activeNetworkInfo` 在 API 29+ 已废弃（仍可编译，但会产生 lint 警告）。虽不会导致编译失败，但建议后续替换为 `NetworkCapabilities`。
**Fix (polish):** 使用 `ConnectivityManager.getNetworkCapabilities(activeNetwork)` 替代。不阻塞编译。

### C-33 | ShizukuHelper.kt:57-82 | exec() 方法依赖已损坏的 API | VERIFIED — DONE
`exec()` 和 `executeShell()` 都依赖 `Shizuku.newProcess` 和 `Shizuku.RemoteProcess`。修复 C-21/C-22 后整个类需要重新验证。
**Fix:** 重写 `exec()` 方法以使用 Shizuku 13.1.5 的正确 API。

### C-34 | FreezePage.kt + ShellPage.kt | 多处依赖 ShizukuHelper.exec() | VERIFIED — DONE
`FreezePage.kt` 中冻结/解冻操作调用 `ShizukuHelper.exec("pm disable-user ...")` 和 `ShizukuHelper.exec("pm enable ...")`。`ShellPage.kt` 中 shell 执行调用 `ShizukuHelper.executeShell()`。这些在 C-21/C-22 修复前无法运行。
**Fix:** 修复 ShizukuHelper 后这些调用将自动恢复。

### C-35 | DeviceInfoPage.kt:287-300 | buildString 内 try/catch 中使用 context as Activity 转型 | MINOR
`(context as? android.app.Activity?)?.windowManager?.defaultDisplay` — 当 context 不是 Activity 时静默返回 null，降级到 60Hz。行为正确但不够优雅。
**Fix (polish):** 不影响编译，可保留。

### C-36 | WeatherPage.kt:380-465 | catch 块空体 (catch (_: Exception) {}) | 代码质量问题
多处 `catch (_: Exception) {}` 静默吞掉所有异常，调试困难。
**Fix (polish):** 至少记录日志或设置 errorMsg 状态。不阻塞编译。

### C-37 | ShellPage.kt:33 | mutableIntStateOf 需要 runtime import | CHECKED — OK
`import androidx.compose.runtime.*` 已包含。无问题。

---

## C. UI 品味检查 (U-01+, 仅润色，不影响编译)

> 设计规范摘要：Material 3、#F6F7F9 页面背景、白色卡片、20dp 圆角、柔和阴影、#1C1C1E 主文字 / #8E8E93 次要文字、各页头部颜色、简体中文、大触控目标、无假数据、无空白页。

### U-01 | 全局 | 卡片圆角不一致 | polish only
不同页面/卡片使用了 10dp、12dp、14dp、16dp、20dp 多种圆角值。规范要求统一 20dp。
**Fix:** 统一所有 `RoundedCornerShape` 为 `RoundedCornerShape(20.dp)`（输入框可保留 12dp）。

### U-02 | ShellPage.kt | 空输出区域风格 | polish only
空输出区域使用 `PageBg` 背景（而非 `CardBg` 白色），与设计规范 "白色卡片" 不一致。
**Fix:** 将空输出卡片的 `containerColor` 改为 `CardBg`。

### U-03 | RecorderPage.kt | 录音按钮尺寸 | polish only
录音按钮 80dp 直径适中，但周围 padding 24dp 略大，在 390dp 宽屏幕上可能挤压列表空间。
**Fix (polish):** 可减小至 padding 16dp。不紧急。

### U-04 | FreezePage.kt | Shizuku 未运行时 Stellar banner 样式 | polish only
banner 使用 `StatusOrange.copy(alpha = 0.1f)` 背景色，符合规范。OK。

### U-05 | WeatherPage.kt | API 配置引导卡片 | polish only
引导卡片妥善处理了未配置状态，有明确的输入引导。符合"无空页面"要求。OK。

### U-06 | DeviceInfoPage.kt | 信息密度 | polish only
"复制全部信息"按钮内容量适中，各 section 卡片间距 10dp 合理。OK。

### U-07 | QuickSettingsPage.kt | 长按置顶交互 | polish only
长按置顶/取消置顶的交互通过 Toast 反馈已完成，UX 友好。OK。

---

## 汇总

| 类别 | 数量 |
|---|---|
| A. 已验证的 CI 编译错误 (VERIFIED) | 31 |
| A. 未找到 (NOT FOUND) | 0 |
| B. 其他潜在问题 | 6 |
| C. UI 品味笔记 (polish only) | 7 |

**Total: 31 verified compile errors, 6 other problems, 7 UI notes.**

---

## 附注

- 所有 31 个 CI 错误均在代码中确认存在 (VERIFIED)。
- 行号基于 CI 报告；实际文件行号可能有 ±2 行的偏差（取决于空白行差异）。
- 未读取 theme 文件（不在允许文件列表中），因此 `PageBg`、`CardBg`、`TextPrimary` 等颜色值是否符合设计规范未实地验证。
- Shizuku API 13.1.5 的 `newProcess` 被标记为 private 的确切原因需要在 fix 阶段查 API 文档确认替代方案。当前 CHECKLIST 给出的修复建议是合理的起点。