# 攻玉（Android debug 2.0.0.0）

包名 `com.ren.gongyu`。2.0.0.0 在 2.0.1 的阴影加深基础上，只解决「待办叠在一起全是白色、看不出有几张」；功能、文字、数据结构不变。

## 一、安装

1. USB 连接手机，通知栏选「传输文件 / MTP」；把 `攻玉-2.0.0.0-debug.apk` 复制到手机「Download / 下载」。
2. 打开「文件管理 → 下载」点 APK；提示未知来源时按引导允许后返回。
3. Play 保护提示选「仍要安装 / 继续安装」。
4. 首次建学期默认 `2026-09-07` / 20 周；可导入 `阿仁的待办清单.csv`。

> 包名与调试签名不变，可直接覆盖安装。数据库仍为 v2，无需迁移。

## 二、待办计数与阶梯堆叠（2.0.0.0）

- 「今日待办」标题行右侧新增浅灰计数「共 N 项」（13sp `#6B7280`），随今日待办条数变化；没有待办时显示「共 0 项」并保留空态提示。
- 每层水平右移 6dp：第 1 张 0、第 2 张 6dp、第 3 张 12dp；纵向露边从 8dp 提到 **10dp**，累计 20dp，形成阶梯边。
- 层间仍靠 2.0.1 的阴影递进（12 / 9 / 6dp）分隔，无描边、无图标、无颜色点。
- 露出的 10dp 落在卡片顶部 14dp 留白内，标题、时间、勾选框都不被遮挡。
- 第 4 张起不再参与绘制（最多 3 层）；总量由「共 N 项」告知。
- 文件：composeApp/src/commonMain/kotlin/com/ren/gongyu/ui/screens/TodayScreen.kt、shared/src/commonMain/kotlin/com/ren/gongyu/domain/VisualSpec.kt。

## 三、阴影取值（2.0.1 起生效，均保留）

| 位置 | elevation | 颜色（ambient/spotColor） |
| --- | --- | --- |
| 页面白卡（今日计划等） | 10dp | 黑 12% |
| 概览卡 | 12dp | 黑 12% |
| 待办第 1 / 2 / 3 层 | 12 / 9 / 6dp | 黑 11% / 9% / 7% |
| 周视图事件卡 | 8dp | 黑 10% |
| 选中日期白块 | 4dp | 黑 8% |
| 底部导航上投影 | 2dp | 黑 6% |

说明：Compose `Modifier.shadow` 不支持自定义模糊半径与 y 偏移，这里用 elevation 控制模糊范围，并用 `ambientColor` / `spotColor` 指定黑色与 alpha；没有使用描边或双层硬阴影伪造阴影。

## 四、构建与测试结果

```bash
./gradlew :shared:testDebugUnitTest :shared:jvmTest :composeApp:assembleDebug
```

- `:shared:testDebugUnitTest`：63 个测试通过，0 失败。
- `:shared:jvmTest`：68 个测试通过，0 失败。
- 覆盖：露边 10dp 与累计 20dp、水平错位 0/6/12dp、最多 3 层、不足按实际、zIndex、阴影 12/9/6dp 与 11%/9%/7% 递减、全局阴影取值、无边框。
- `:composeApp:assembleDebug`：BUILD SUCCESSFUL。
- APK 约 18 MB，包名 `com.ren.gongyu`，versionCode 20002，versionName 2.0.0.0，未声明 INTERNET。

**未真机验证**：沙箱无设备与 emulator。真机上 10dp 露边 + 6dp 横移是否能一眼数出张数、第 3 张右侧仅剩约 4dp 边距是否合适、12dp 阴影是否过重、深色模式下阴影是否发黑，仍需安装确认。

## 五、仍有限制

- 待办最多绘制 3 层，第 4 张起只在「共 N 项」中体现。
- 周视图重叠超过 2 块只显示前 2 块，溢出数在标题右侧提示。
- 计划块只能新建「每周重复」；单次日程仅建表与展示；计划块详情只读。
- 没有独立待办列表与新建待办表单，只能导入 CSV。
- 时间范围仅识别「HH:mm-HH:mm」形式，不识别自然语言或跨午夜时段。
- 未做提醒/闹钟、系统日历、JSON 备份、平板双栏。
