# 应用管家 v2 — 从零重做任务书（Box 上 Qwen Code + DeepSeek Pro）

> 用户原话：旧的那个 APP 不行，从零再做一个。Box 上的 Qwen Code，选择 Deepseek Pro。让他用上那些工具、我们给他接的那些 Skill，做一个这样的 APP，一定要现代化、优美。
> 本旁聊就是 2026-11-28「让 Deepseek 复刻工具集合 App」的延续，那次改包名 / 去岛的活用户已叫停，这次是全新从零做，不改旧源码（旧源码 2026-11-28 已删，Box 上没有）。

## GOAL（唯一成功标准）

在 Box 上从零写一个全新的原生 Android 应用管家 APP，Kotlin + Jetpack Compose + Material 3，左右滑动切换工具页，包含下面 §2 的全部 10 个工具页，界面现代化、优美，构建出可安装的签名 APK（与旧版共存，不覆盖旧版）。

## OUTPUT-FIRST 规则

先写代码再完善：Qwen 的前 15 个工具调用内必须有第一次代码写入。不要 broad sweep：只读本任务书 + 下面列出的 7 份旧提示词文件（精确规格在里面），不要全仓 grep。一次一页、每页能编过再做下一页。

## 怎么做（Box 路线，用户定的）

- 只在 Box（Simular Box，main）上跑，模型必须是 **DeepSeek Pro = deepseek-v4-pro**（Token Plan）。
  - Box 上 `~/.qwen/settings.json` 里已有 deepseek-v4-pro provider（与 qwen4-max 同一个 Token Plan baseUrl），2026-11-30 已实测调通。开工前先核对 `model.name == deepseek-v4-pro`，不要切回 qwen 模型。
  - Qwen Code 二进制在 Box 上是 `/home/user/.npm-global/bin/qwen`（不在 PATH），启动必须用全路径 + `-y`（否则 approval-gated 工具会卡住看起来像停了）+ `-p` 非交互模式。
  - Box MCP shell 单次调用上限约 45 秒：不要在 Box 命令里 sleep 长时间；在 VM 侧 sleep 再 poll，或 detached 启动后读日志。
  - 进度信号不是 stdout，是 transcript：`~/.qwen/projects/-workspace-appmanager-v2/chats/<id>-*.jsonl`（tool call / result 对，每 1–2 分钟一条）。
  - Poll node 子进程 PID，不是 bash 父 PID（bash 父进程可能先死，node 子进程还在跑）。**没确认第一个 Qwen 的 node 进程已死，绝不启动第二个 Qwen**——两个一起跑会超 Box 3.9GB 内存，第二个被 OOM 杀掉。
  - Box 接入方式：VM 上 `export PATH="$HOME/.npm-global/bin:$PATH"` 后 `cs mcp call 'org__simular-box__shell' '{"command":"...","timeout_s":60}'`，以及 `list_dir / write_file / read_file`。旧的 `boxcall.py` 已删，不要用。
- 先用 Box 上的 Skill：第一步跑 `find-skills` 找相关 Skill，再用 `design-taste-frontend` 审 UI（现代化、优美就靠它把关）。
  - Box 上 `~/.qwen/skills/` 现有：anidoodle、design-taste-frontend、find-skills、last30days、quarkclouddrive。用得上的就用，不要编造不存在的 Skill。
- 工程目录（Box 上）：`/workspace/appmanager-v2/`。先检查 Android SDK / Gradle 在不在 Box 上；不在就先装好、实测 `gradlew` 能跑再写业务代码，不要写完才发现编不了。

## 1. 基本设定（按以前的来，但全新包名）

- 包名：**`com.dsh.appmanager.v2`**（新包名，和旧版共存，方便用户对比；不要用旧包名 `com.dsh.appmanager`，因为签名证书在用户手机 DSH Go 那边，Box 上的新签名装不上旧包名，会报签名冲突）。
- 版本：versionName `2.0`，versionCode `2`。**签名走 GitHub Actions 临时 keystore（见 §0.5），不要在 Box 上生成 keystore、不要把 keystore 或密码提交进仓库。**
- 语言：全部简体中文。手机：荣耀 X80 Pro Max，Android 15 / MagicOS，未 root，提权走 Stellar（Shizuku 的 fork，见 §2.4）。
- 导航：`HorizontalPager` 左右滑动切换工具页，顶部页名 + 底部小圆点指示器，滑动流畅。**页面即一个块**：每页自己内部滚动，互不干扰，别页不动。
- **汉堡菜单（用户 2026-12-02 补充要求，硬要求）：每个工具页右上角都有一个汉堡菜单按钮（三条横线 ☰），位置、大小、样式全 App 统一。点一下弹出菜单，列出全部 10 个工具页（按 §2.0 使用频率排序后的顺序，当前页高亮并标出“当前”）。点菜单里某一项就直接跳转到那个页面，菜单随即关闭；点菜单外面或按返回也能关闭菜单，不要卡住。这个菜单和左右滑动切换不冲突，滑动后菜单里的当前页高亮要跟着变。**
- 不要做的：**不要加灵动岛 / 实况通知 / Live Notification**（2026-11-28 用户已决定整个不要，不修了）。倒计时只在 App 内显示。

## 0. 节奏：让 DeepSeek 好好写、好好思考（用户 2026-12-02 特别交代，不要赶工求快）

- deepseek-v4-pro 是推理模型，本来就慢（之前一句 OK 也要 70 多秒），给它充足的思考和构建时间，**不要因为慢就中途打断、换模型或改成简版**。等 transcript 每 1–2 分钟的进展，不要以没有 stdout 就判断它停了。
- 写代码前先想清楚再动手：先定整体架构（Compose + Material 3、分页、状态、权限、Stellar 调用、天气缓存），再一页一页写；**每页写完自查一遍再做下一页**。
- 质量优先于速度：界面要现代化优美、逻辑要对（尤其冻结、Stellar 检测、天气 Host/Key 不 hard-code 这几处），宁可多花时间改两轮，也不要交一个能编过但不好用的半成品。
- 如果中途遇到卡住的地方，先在 transcript / 日志里把原因写清楚，再想办法，**不要悄悄删需求**。

## 0.5 构建路线：Box 只写代码，GitHub Actions 编译（用户 2026-12-02 改定，取代 Box 上编译）

- **Box 上只写代码，不在 Box 上编译。**Box 只有 3.9GB 内存（可用约 800MB）、JDK 17 刚装好但没有 Android SDK，要下 SDK + Gradle 编 Compose 应用内存/磁盘都吃紧，不要在 Box 上硬编，直接走 GitHub。
- GitHub 新账号 **hepengju-star** 下新建仓库一个（建议名 **appmanager-v2**），把 Box 上 `/workspace/appmanager-v2/` 的完整源码推上去。**不要推 keystore 密码、不要推任何 API Key / 和风 Host/Key，keystore 文件本身也不要推公开仓。**签名先用 GitHub Actions 的 debug 签名或 Actions 里生成的临时 release keystore，安装测试够用即可（注意：每次构建临时 keystore 都不同，装新版前要先卸载旧版）。
- 仓库里加 GitHub Actions 工作流（`.github/workflows/android.yml`）：Ubuntu 最新版，JDK 17，Gradle 构建 assembleRelease，上传 APK 为 Artifact。推代码触发一次构建，拿到构建结果。
- APK 从 Artifact 下载回 VM 的 `~/workspace/appmanager-rebuild-v2/`，记录大小 + SHA256。
- 路线写进仓库 README：**源码在 Box 写、GitHub Actions 编译、APK 从 Actions Artifact 下载**，并写清仓库地址、工作流地址。
- 如果建仓库需要用户在 GitHub 上授权/确认，不要猜账号密码，先停下来汇报缺什么。

## 2. 工具页（10 页，全部要做，按以前的规格）

### 2.0 页顺序：按使用频率排（用户 2026-12-02 补充要求，硬要求）

- 首页（第一页）放最常用的，其余按使用频率从高到低排。**显示顺序如下（用户已确认，如他改口以他为准）：**
  1. 清理 → 2. 应用管理 → 3. 快捷设置 → 4. 天气 → 5. 文件管理 → 6. 时钟 → 7. 冻结 → 8. 设备信息 → 9. 录音 → 10. Shell
- 下面 §2.1–§2.10 的编号只是规格引用编号，**不是显示顺序**，写代码时按上面这个顺序排 pager。
- **再加“按使用频率自动排序”能力（必做）：**记录每页的打开次数（进页即计一次，存 SharedPreferences），常用页自动往前排；同时允许用户长按页名/指示器拖动调顺序，**手动顺序优先于自动排序**（用户一旦手动排过，该页就按手动位置，不再被自动排序移动；提供一个“恢复自动排序”入口可清除手动顺序）。自动排序只在 App 启动 / 回到首页时生效，**绝不在用户正在滑动浏览时突然变序**（滑动过程中顺序冻结）。
- 最终顺序和自动排序逻辑写进 README（每页默认顺序、计数规则、手动优先规则、防滑动中变序规则）。

精确规格在 VM 的 `~/workspace/your_files/` 下这 7 份文件，写代码前逐份读过（不要只看本任务书的摘要）：
- `应用管家天气页面-DSH提示词.md`（天气页完整规格）
- `应用管家快捷设置-DSH提示词.md`（快捷页完整规格）
- `应用管家设备信息-DSH提示词.md`（设备页完整规格）
- `应用管家冻结功能-DSH提示词.md`（冻结页完整规格）
- `应用管家录音功能-DSH提示词.md`（录音页完整规格）
- `应用管家Shizuku一键启动-DSH提示词.md`（提权状态，放 Shell 页顶部）
- `应用管家冻结功能优化-DSH提示词.md`、`应用管家冻结功能已选逻辑修正-DSH提示词.md`、`应用管家冻结已选布局不跳动-DSH提示词.md`（冻结页已踩过的坑，别重犯）

各页摘要（细节以那 7 份文件为准）：

### 2.1 应用管理
已装应用列表（图标+名+搜索，用户应用在前），点开应用信息 / 打开 / 卸载。

### 2.2 文件管理
浏览手机文件，搜索、排序，复用列表行样式。

### 2.3 清理
垃圾清理、存储用量（已用/共多少 GB，一位小数）、一键清理后台（经 Stellar/Shizuku force-stop，白名单思路保留）。

### 2.4 Shell + 提权状态（Shell 页顶部）
- Shizuku shell 命令执行，复用同一套 Stellar/Shizuku 客户端。
- 提权状态卡：服务运行中/未运行（只用 `Shizuku.pingBinder()` 判断，不要用官方包名 `moe.shizuku.privileged.api` 判断装没装）、授权已授权/未授权/等待授权（`checkPermission()`）、运行身份 shell(2000)/root(0)、Stellar App 已安装/未安装。按钮：请求授权、打开 Stellar、打开无线调试（开发者选项）、打开电池优化。**界面文字一律写 Stellar，不写 Shizuku**（用户装的是 Stellar）。
- 诚实原则：不要声称 App 能自己启动 Shizuku 服务，那一步必须在 Stellar App / 开发者选项里做。

### 2.5 时钟
倒计时：设时间、开始/暂停/重置、到时提醒。只在 App 内，不上岛、不发实况通知。

### 2.6 录音
MediaRecorder：MIC、MPEG-4、AAC-LC、128kbps、44.1kHz、立体声；文件名 `录音_yyyyMMdd_HHmmss.m4a`；存系统默认 Recordings 文件夹（MediaStore `RELATIVE_PATH=Recordings`）；列表显示系统录音机录的全部音频（不只本 App 录的），最新在前，含时长/大小/日期；点行内嵌播放器（播放/暂停、进度条、可拖动），一次只播一个；长按/删除图标删文件要确认。

### 2.7 快捷设置
一键直达系统设置页（每行 try/catch，打不开就 toast，不崩溃）：电池优化、自启动管理（荣耀应用启动管理，按提示词里 5 个 ComponentName 顺序 try，找不到就诚实 fallback 到应用信息页）、无障碍、省电模式、通知、应用管理、默认应用、悬浮窗、开发者选项、存储。另有按应用快捷区：搜应用→展开该应用的 应用信息 / 通知 / 电池优化状态（`PowerManager.isIgnoringBatteryOptimizations` 显示已忽略/正在优化）/ 自启动 / 悬浮窗。长按系统行可置顶，存 SharedPreferences。

### 2.8 设备信息
品牌型号 HONOR X80 Pro Max、设备代号、系统 Android 15/API、补丁、运行时长；屏幕分辨率/密度/刷新率；芯片（`Build.HARDWARE` 原样显示，别翻译成营销名）、核数、架构；存储、内存（`ActivityManager.MemoryInfo`）；电池电量/状态/充电方式/健康/温度/电压/技术（`ACTION_BATTERY_CHANGED` 粘性广播，页面开时注册、关时注销）。**不要显示 IMEI、序列号、MAC、手机号，不要显示电池 mAh（没有可靠 API）。**底部大按钮「复制全部信息」，按提示词里的固定格式复制，长按单行只复制该行。

### 2.9 冻结（像 Hail）
仅用户应用（`FLAG_SYSTEM == 0`），查询要含已禁用组件（`MATCH_DISABLED_COMPONENTS`），否则已冻结的会从自己列表消失。冻结 = `am force-stop` + `pm disable-user --user 0`（经 Stellar/Shizuku shell）；解冻 = `pm enable`。不要 Suspend、不要 Hide、不要 Device Owner。单选+批量（底部冻结选中/解冻选中+已选计数），冻结前必须确认对话框（说明图标会从桌面消失、数据保留、随时解冻）。绝不冻结：本 App、Stellar（运行时按 label “Stellar” 扫描找包名，不要 hard-code 猜包名，找不到也排除 `moe.shizuku.privileged.api`）、当前桌面 Launcher。Stellar 没运行/未授权时顶部横幅提示 + 冻结按钮置灰。

### 2.10 天气（和风天气，唯一联网页）
- Host + Key 由用户在天气页底部「和风天气设置」里自己填，存 SharedPreferences，**绝不 hard-code 在代码/字符串资源/示例值里**。不要用旧公共域名 `devapi.qweather.com / api.qweather.com / geoapi.qweather.com`。
- 接口（都在用户专属 Host 上，`key` 作 query 参数）：城市查找（按名/按经纬度）、实时、24 小时、7 天、空气质量、预警、日出日落、生活指数（1,2,3,5,9，缺的跳过别让整页失败）。
- 显示顺序：当前天气（大字温度、体感、今日高低、风、湿度、更新于 HH:mm，定位+刷新按钮）→ 预警条（有才显示，无则不留空）→ 24 小时横滑 → 7 天预报（高低温条）→ 详情网格 2 列（湿度/风速/风向/降水/气压/能见度/紫外线/日出/日落/AQI/PM2.5/PM10，缺值显示 —，不编造）→ 生活指数（穿衣/紫外线/运动/洗车/晾晒）。
- 定位：首次打开有权限就取 last known location 反查城市；拒绝就回退已存城市、再无则默认泸州并提示；手动搜城市（达州必须能搜到），最近 5 个城市 chip。缓存 30 分钟内不重复请求，手动刷新才重拉；离线显示缓存 + 「离线，显示上次更新于 HH:mm」；无缓存无网络就明说。Host/Key 为空时只显示设置引导，不给假天气。

## 3. 设计：一定要现代化、优美（用户原话，硬要求）

- Jetpack Compose + Material 3，浅色现代风：页面背景 `#F6F7F9`，白色卡片，圆角 20dp，柔和阴影（不要生硬 1px 描边老式列表），正文 `#1C1C1E`、次要文字 `#8E8E93`，大字温度/数字用大字重，按钮大、好点，留白大方，手机优先。
- 统一布局：各页同一套排版/间距，**只有顶部 1/3 头部块按页换颜色**（沿用以前的规则，但颜色换成下面这套现代色，不用旧的灰蓝）：
  - 应用管理 `#2563EB` 蓝 · 文件管理 `#D97706` 琥珀 · 清理 `#16A34A` 绿 · Shell/提权 `#7C3AED` 紫 · 时钟 `#DB2777` 粉 · 录音 `#EA580C` 暖橙红 · 快捷 `#0891B2` 青蓝 · 设备 `#334155` 深蓝灰 · 冻结 `#7DD3FC` 冰蓝 · 天气 `#0284C7` 天蓝
  - 头部可用同色系浅→深渐变，不要纯色大色块死板；图标用 Material Symbols 风格线条图标，不要 emoji 做图标。
- 做完先用 Box 上的 `design-taste-frontend` Skill 审一遍 UI，按它的意见改一轮再交 APK；不要只凭感觉说好看。
- 每页都要有空状态、加载状态、失败提示（toast + 行内小字），不要空白页、不要假数据。

## 4. 验收（交之前自查，缺一项就说哪项、修好再交）

- `./gradlew assembleRelease` 在 **GitHub Actions** 上编过（见 §0.5），APK 从 Actions Artifact 下载回 VM 的 `~/workspace/appmanager-rebuild-v2/`，记录大小 + SHA256。Box 上不编译。
- 装到荣耀 X80 Pro Max（Android 15）上能装、能打开（先在 Box 上能编过是底线；真机安装由用户在手机上装 APK 验证，构建方要写清安装步骤：与旧版共存，不用先卸旧版；Stellar 要先运行，否则冻结/清理提权功能置灰是正常的）。
- 自查流程：左右滑 10 页都进得去，**顺序必须是 清理、应用管理、快捷设置、天气、文件管理、时钟、冻结、设备信息、录音、Shell**；**每页右上角汉堡菜单都能打开，列出 10 页、当前页高亮，点一项跳转并关闭，点外面/按返回关闭，滑动后高亮跟着变**；打开计数能累计、重启后常用页自动前移、手动拖动后位置固定、滑动中不突然变序；应用/文件/清理/录音/设备各页有真实数据不空白；快捷点电池优化/无障碍能跳系统页；冻结页 Stellar 未运行时横幅+置灰、运行时能列用户应用；天气页 Host/Key 为空时只显示设置引导（不要向我要真实 Key，我不会给，Host/Key 由用户自己在 App 里填）。
- 产出：Box 工程完整源码 + release APK + 构建日志（最后 30 行）+ 一页 README（装法、包名、版本、每页功能、已知限制、Stellar 与天气设置说明）。APK 尽量取回 VM 的 `~/workspace/appmanager-rebuild-v2/`（经 Tailscale / CoreSpeed 可行的方式取回；取不回就先报 APK 在 Box 上的绝对路径 + 大小 + SHA256，不要谎称已取回）。

## 5. 不要做的

- 不要改旧版应用管家、不要动用户手机上的旧 App、不要动 2026-11-28 已叫停的去岛/改包名旧活。
- 不要把和风天气的 Host/Key、任何 API Key、密码写进代码、任务文件或聊天记录。
- 不要编造「已装好」「已验证」：没编过就说没编过，没真机测过就说没真机测过。
