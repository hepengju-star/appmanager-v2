# 应用管家 v2 构建进度日志

## 2026-12-02

### 架构 ✅
- 已写入 ARCHITECTURE.md — Compose + Material 3, HorizontalPager, 页面排序, 频率自动排序, 汉堡菜单
- 项目结构已建立

### 构建文件 ✅
- settings.gradle.kts, app/build.gradle.kts, gradle.properties
- gradle/wrapper/gradle-wrapper.properties
- .gitignore
- .github/workflows/android.yml
- proguard-rules.pro

### 数据层 ✅
- ShizukuHelper.kt — Stellar/Shizuku 状态检测、命令执行、包查找
- WeatherCache.kt — 天气 30 分钟缓存、OkHttp 请求
- PageOrderManager.kt — 页面频率自动排序、手动顺序、计数
- FormatUtils.kt — 存储/大小/时长/日期格式化

### 主题 ✅
- Color.kt — 页面 header 颜色、UI 颜色常量
- Theme.kt — Material 3 主题、排版

### UI 组件 ✅
- HamburgerMenu.kt — 汉堡菜单（Popup + 页面列表 + 当前高亮）
- MainActivity.kt — HorizontalPager 导航、底部点指示器、页面分发

### 页面（按频率顺序，10/10 完成）

| # | 页面 | 文件 | 状态 |
|---|------|------|------|
| 1 | 清理 | CleanerPage.kt | ✅ |
| 2 | 应用管理 | AppManagerPage.kt | ✅ |
| 3 | 快捷设置 | QuickSettingsPage.kt | ✅ |
| 4 | 天气 | WeatherPage.kt | ✅ |
| 5 | 文件管理 | FileManagerPage.kt | ✅ |
| 6 | 时钟 | ClockPage.kt | ✅ |
| 7 | 冻结 | FreezePage.kt | ✅ (v3 + v4 规格) |
| 8 | 设备信息 | DeviceInfoPage.kt | ✅ |
| 9 | 录音 | RecorderPage.kt | ✅ |
| 10 | Shell | ShellPage.kt | ✅ (含 Stellar 状态) |

### 冻结页规格检查 ✅
- v3: 已选持久化，冻结/解冻不清除选择，仅显式取消移除
- v4: FIXED 高度已选区 + 独立滚动主列表，无共享滚动，无布局跳动
- 3 个 filter chip（全部/已冻结/未冻结），已选区不是 filter
- 受保护应用：自身、Stellar、Shizuku、当前 Launcher
- 冻结 = am force-stop + pm disable-user，解冻 = pm enable
- 确认对话框（冻结前），不解冻确认
- Stellar 未运行横幅 + 按钮置灰

### 天气页规格检查 ✅
- Host/Key 无 hard-code，由用户在页面底部设置
- 所有接口在同一 Host 上，key 为 query 参数
- 30 分钟缓存、离线兜底、搜索城市（达州）、最近 5 城市 chip
- 显示顺序：当前→预警（有则显示）→24h→7d→详情网格→生活指数
- Host/Key 为空时显示设置引导

### 待完成
- [ ] README.md 已写入 ✅
- [ ] 检查 .gitignore 排除 keystore/jks/passwords ✅
- [ ] 检查 .github/workflows/android.yml ✅
- [ ] Git 初始化、提交、推送