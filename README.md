# 攻玉 · 学习

> 把一周摊开，看看时间留给了什么。

把每周固定的课排进时间轴，再填入临时待办。读完一章，回到读书页看进度和读书时长。

Android 界面使用 Compose，数据和业务逻辑位于 Kotlin Multiplatform 的 shared 模块。

v2.3.2.0 · versionCode 233 · `com.ren.gongyu` · Android 8.0 及以上

## 日常使用

- **周视图**按天浏览时间轴，管理重复计划块和单次日程。
- **待办**支持手动编辑、CSV 导入和完成打卡。同一待办的完成经验只结算一次。
- **读书**可选连接微信读书，查看读书时长、打卡和书籍进度。连接信息在本机填写。
- **我的**展示经验等级，设置中可调整学期、休息日、读书目标和操作手感，也可以载入或清除示例。

## 数据与恢复

换签前如需保留记录，在设置里选择「导出数据（复制到剪贴板）」，把 JSON 保存到应用外。卸载后本机数据会清除。新版从「恢复数据」读取文件或粘贴文本。

备份包含当前学期及其计划块和单次日程、全部待办、经验流水及应用设置。微信读书连接信息需重新填写。恢复按编号合并，保留备份后新增的日程和已结算经验。设置在数据库提交后单独恢复，写入失败可仅重试设置。

测试默认可用合成的 117 条 CSV 记录，其中 63 条含计划时段。私人 CSV 不随仓库发布。

## 构建与测试

使用 JDK 17、Android SDK 36 和仓库内的 Gradle Wrapper。配置 ANDROID_HOME 或在本机 local.properties 中指定 SDK 路径。

```sh
./gradlew :composeApp:assembleDebug
./gradlew :shared:jvmTest :shared:testDebugUnitTest :composeApp:lintDebug
./gradlew :composeApp:assembleRelease
```

Windows 可用 `./gradlew.bat`。Debug 使用开发机调试签名。Release 默认生成未签名 APK。Windows 发布脚本 `./build.ps1` 使用 Build Tools 36.0.0，需配置 ANDROID_HOME 和指向仓库外目录的 ANDROID_SIGNING_DIR。脚本读取 `gongyu.p12`（别名 release）和 `gongyu.pass`，签名、验签后将 APK 和 SHA-256 校验值写入 release 目录。

本版起使用独立发布签名，无法直接覆盖旧签名版。卸载会清除本地数据。后续更新请使用同一发布签名。

---

灰风停的 Android 工具箱　[白驹](https://github.com/Nvtag168/Baiju) · [砚台](https://github.com/Nvtag168/Yantai) · **攻玉** · [起居](https://github.com/Nvtag168/Qiju) · [度衡](https://github.com/Nvtag168/Duheng)
