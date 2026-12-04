# 简账 · MinimalLedger

一款**纯本地、零联网、极简克制**的 Android 个人记账与资产管理应用。专注于干净的排版比例、柔和低饱和度配色与顺滑的日常交互体验。

> **关于开发方式**：本项目为**个人定制需求 + AI 辅助开发**的产物，所有数据仅保存在设备本地（未申请 `INTERNET` 权限），代码结构清晰，欢迎下载自用或基于源码二次开发。

---

## 界面预览

| 首页流水与概览看板 | 统计日历与日期角标 | 快捷算式记账弹窗 |
| :---: | :---: | :---: |
| ![首页流水与概览看板](docs/screenshots/1.jpg) | ![统计日历与日期角标](docs/screenshots/2.jpg) | ![快捷算式记账弹窗](docs/screenshots/3.jpg) |

| 资产清单与日均折旧 | 心愿攒钱与水位线 | 外观主题与偏好设置 |
| :---: | :---: | :---: |
| ![资产清单与日均折旧](docs/screenshots/4.jpg) | ![心愿攒钱与水位线](docs/screenshots/5.jpg) | ![外观主题与偏好设置](docs/screenshots/6.jpg) |

---

## 核心功能

- **极简记账与算式键盘**：支持内置 `+` / `-` 四则算式输入、实时求值、独立快捷记账入口（[QuickEntryActivity.kt](app/src/main/java/com/minimalledger/app/ui/quickentry/QuickEntryActivity.kt)）与 `2×2` 桌面小组件（[QuickBookWidgetProvider.kt](app/src/main/java/com/minimalledger/app/widget/QuickBookWidgetProvider.kt)）。
- **统计日历与报表**：
  - 无边框极简日历视图，支持每日净收支与自定义日期角标（如 `今`、发薪日 `薪` 等）；
  - 周报 / 月报 / 年报统计趋势折线与分类占比图，统一使用居中悬浮 5 行滚轮选择器切换周期。
- **固定资产追踪**：记录购入成本、使用天数与日均成本（支持「已退役」冻结折旧天数），支持附属子项目与维保到期提醒。
- **心愿攒钱与水位线联动**：收入账单可关联至心愿目标，并结合全局真实结余计算实际可支配水位线（Real Balance Waterline）。
- **定期账单与本地备份**：WorkManager 定期账单触发提醒，支持完整数据的 JSON 导出、覆盖导入与合并导入。
- **主题与外观定制**：内置 6 套低饱和度极简主题（极简黑 / 鼠尾草 / 晨曦米 / 静谧蓝 / 樱花粉 / 琥珀松），支持浅色、深色与跟随系统。

---

## 技术栈

| 类别 | 选型与版本 |
| :--- | :--- |
| 开发语言 | Kotlin `2.0.21`（JVM Target 17） |
| UI 框架 | Jetpack Compose + Material 3（Compose BOM `2024.11.00`） |
| 图标与图片 | `material-icons-extended`、Coil `2.7.0` |
| 导航与异步 | Navigation Compose `2.8.4`、Kotlin Coroutines / Flow |
| 本地存储 | Room `2.6.1`（SQLite + KSP `2.0.21-1.0.28`）、DataStore Preferences `1.1.1` |
| 序列化与后台 | Kotlinx Serialization JSON `1.7.3`、WorkManager `2.10.0` |
| 构建与测试 | Gradle `8.10.2`、AGP `8.7.3`、JUnit `4.13.2` |

---

## 二开 / 魔改指路

如果你希望直接修改界面样式、分类图标或统计逻辑，可直接定位到以下文件：

### 1. 修改主题配色与字体样式
- **主题色板与排版系统**：[app/src/main/java/com/minimalledger/app/ui/theme/AppThemes.kt](app/src/main/java/com/minimalledger/app/ui/theme/AppThemes.kt)
  - `AppThemePalettes`：修改 6 套内置主题的浅色/深色主色及顶部卡片渐变皮肤 `HeroCardSkin`。
  - `SemanticColors`：修改支出红、收入绿、警示橙及统计图表调色板 `chartPalette`。
  - `MinimalTypography`：调整全站标题与正文字号、字重与字距。
- **主题枚举与持久化键**：[app/src/main/java/com/minimalledger/app/data/prefs/SettingsDataStore.kt](app/src/main/java/com/minimalledger/app/data/prefs/SettingsDataStore.kt)（`ThemeStyle`、`ThemeMode`）。

### 2. 修改默认收支分类与图标库
- **首次安装的默认预设分类**：[app/src/main/java/com/minimalledger/app/data/db/AppDatabase.kt](app/src/main/java/com/minimalledger/app/data/db/AppDatabase.kt)
  - `defaultPresetCategories()` 中定义了初始的 8 个支出预设与 4 个收入预设分类，增删或调整默认排序可在此修改。
- **内置图标库与可选配色盘**：[app/src/main/java/com/minimalledger/app/ui/icons/IconLibrary.kt](app/src/main/java/com/minimalledger/app/ui/icons/IconLibrary.kt)
  - `groups` 与 `allIcons` 控制分类图标分组与 `Icons.Rounded.*` 映射；`presetColors` 控制自定义分类的预设圆点色板。
- **分类管理弹窗与交互**：[app/src/main/java/com/minimalledger/app/ui/screens/CategoryManagerSheet.kt](app/src/main/java/com/minimalledger/app/ui/screens/CategoryManagerSheet.kt)（拖拽排序、左滑编辑/删除卡片、顶部 `⋯` 预设重置菜单）。

### 3. 修改数据库表结构或统计图表逻辑
- **Room 实体与表结构**：[app/src/main/java/com/minimalledger/app/data/db/Entities.kt](app/src/main/java/com/minimalledger/app/data/db/Entities.kt)（含 `categories`、`transactions`、`recurring_bills`、`fixed_assets`、`asset_sub_items`、`savings_goals`）。
- **DAO 查询与数据库迁移**：
  - [app/src/main/java/com/minimalledger/app/data/db/Daos.kt](app/src/main/java/com/minimalledger/app/data/db/Daos.kt)
  - [app/src/main/java/com/minimalledger/app/data/db/AppDatabase.kt](app/src/main/java/com/minimalledger/app/data/db/AppDatabase.kt)（增改字段后请同步递增 `version` 并补充 `Migration`，Schema 文件输出至 `app/schemas/`）。
  - [app/src/main/java/com/minimalledger/app/data/repository/LedgerRepository.kt](app/src/main/java/com/minimalledger/app/data/repository/LedgerRepository.kt)（统一数据读写与本地同步）。
- **核心账务、折旧与统计口径算法**：[app/src/main/java/com/minimalledger/app/domain/FinanceCalculator.kt](app/src/main/java/com/minimalledger/app/domain/FinanceCalculator.kt)
  - `computeReportSummary`（周/月/年趋势与收支结余聚合）、`calculateAssetMetrics`（资产日均折旧）、`allocateGoalsWaterline`（心愿水位线分配）、`evaluateAmountExpression`（记账算式求值）等核心计算逻辑均集中在此，配套单元测试位于 [FinanceCalculatorTest.kt](app/src/test/java/com/minimalledger/app/FinanceCalculatorTest.kt)。
- **统计日历、图表绘制与滚轮选择器**：
  - [app/src/main/java/com/minimalledger/app/ui/screens/StatsScreen.kt](app/src/main/java/com/minimalledger/app/ui/screens/StatsScreen.kt)（日历网格、角标展示、周/月/年趋势图与分类饼图）。
  - [app/src/main/java/com/minimalledger/app/ui/components/CommonUi.kt](app/src/main/java/com/minimalledger/app/ui/components/CommonUi.kt)（共享的居中 5 行滚轮弹窗框架 `CenteredWheelPickerDialog` 与三列日期选择器 `LedgerDatePickerDialog`）。

---

## 编译与运行环境

- **Android Studio**：建议 **Ladybug (2024.2.1)** 及以上版本（对应 AGP `8.7.3` 与 Gradle `8.10.2`）
- **JDK**：**JDK 17**（项目 `sourceCompatibility` / `targetCompatibility` / `jvmTarget` 均为 `17`）
- **Android SDK**：`minSdk = 26`（Android 8.0+）、`compileSdk = 35`、`targetSdk = 35`

克隆仓库后可直接使用 Android Studio 打开并点击 Run（默认 Debug 构建无需额外签名配置），或在终端运行 Gradle Wrapper 构建与测试：

```bash
./gradlew test assembleDebug
```

---

## 安装体验与开源协议

- **直接安装**：不想自行编译的朋友，可以前往本仓库页面右侧的 **Releases** 区域下载最新打包好的 `.apk` 文件安装体验。
- **开源协议**：本项目基于 **MIT License** 开源，详见 [LICENSE](LICENSE)。欢迎在保留版权声明的前提下自由修改、二次开发与分发。
