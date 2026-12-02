# 应用管家 v2 — App Manager v2

多功能 Android 工具箱，10 个工具页，Kotlin + Jetpack Compose + Material 3。

## 构建路线

- **源码编写：** 在 Simular Box 上由 Qwen Code (deepseek-v4-pro) 编写
- **编译：** GitHub Actions 自动编译
- **APK 获取：** 从 Actions Artifact 下载 `app-release.apk`

## 仓库地址

- **GitHub：** <https://github.com/hepengju-star/appmanager-v2>
- **工作流：** <https://github.com/hepengju-star/appmanager-v2/actions>

## 安装步骤

> ⚠️ 每次 GitHub Actions 构建使用临时生成的 keystore 签名，签名证书每次不同。安装新版本前**必须先卸载旧版 v2 测试版**，否则会报签名冲突。

1. 到 [Actions](https://github.com/hepengju-star/appmanager-v2/actions) 页面找到最新成功构建
2. 下载 Artifact `app-release`
3. 解压得到 `app-release.apk`
4. 如果手机上已有旧版 v2 测试版，先卸载
5. 安装 APK（允许安装未知来源）
6. 打开「应用管家 v2」

## 包名与版本

- 包名：`com.dsh.appmanager.v2`
- versionName：`2.0`
- versionCode：`2`
- 与旧版 `com.dsh.appmanager` 共存，互不影响

## 工具页列表（默认按使用频率排序）

| 序号 | 页面 | 功能 |
|------|------|------|
| 1 | 清理 | 存储空间、内存查看、后台清理（需 Stellar） |
| 2 | 应用管理 | 已装应用列表、搜索、打开/卸载/应用信息 |
| 3 | 快捷设置 | 一键跳转系统设置、按应用快捷操作、自启动管理 |
| 4 | 天气 | 和风天气（需用户填写 Host 和 Key）、定位、缓存 |
| 5 | 文件管理 | 浏览手机文件目录 |
| 6 | 时钟 | 倒计时，开始/暂停/重置 |
| 7 | 冻结 | 冻结/解冻用户应用（需 Stellar），选择持久化 |
| 8 | 设备信息 | 手机/屏幕/芯片/存储/内存/电池信息，一键复制 |
| 9 | 录音 | 高质量录音，内嵌播放器，删除 |
| 10 | Shell | Stellar 提权状态 + Shell 命令执行 |

### 自动排序

- 每次打开页面，该页的打开次数加 1，存入 SharedPreferences
- App 启动时按打开次数降序排列（常用页在前）
- **仅启动时排序，滑动过程中顺序不变**
- 手动拖动排序会覆盖自动排序（手动顺序优先）
- 提供「恢复自动排序」入口，清除手动顺序

### 汉堡菜单

- 每页右上角 ☰ 按钮，位置/大小/样式统一
- 列出全部 10 个页面（按当前频率顺序），当前页高亮并标注「当前」
- 点击跳转、点外面/按返回关闭、滑动后高亮跟随

## Stellar 设置

- 冻结、清理、Shell 等提权功能需 **Stellar** 运行并授权
- Stellar 是 Shizuku 的 fork，兼容 Shizuku API
- 所有界面文字显示「Stellar」，不显示「Shizuku」
- 检测 Stellar 运行仅使用 `Shizuku.pingBinder()`，不检查包名
- 在 Shell 页顶部可查看 Stellar 状态并打开 Stellar / 无线调试

## 天气设置

- 使用和风天气 API，需用户在天气页底部填写 **API Host** 和 **API Key**
- Host 和 Key 从未硬编码，全部由用户自行填入
- 30 分钟缓存，离线显示上次数据，手动刷新可重新拉取
- 默认城市泸州，支持定位和手动搜索（含达州）

## 已知限制

- 每次 GitHub Actions 构建使用新临时 keystore，装新版前需卸载旧版
- 不支持灵动岛 / 实况通知（按用户决定移除）
- 冻结功能仅支持用户应用，不冻结系统应用和受保护应用
- 天气需要用户自行获取和风天气 Host 和 Key
- Box 上不编译，无 Android SDK，纯代码工程
- 未在真机验证（荣耀 X80 Pro Max, Android 15）