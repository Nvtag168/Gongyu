package com.ren.gongyu.ui

/**
 * 更新日志。发版三处同步：build.gradle.kts 的 versionCode/versionName、
 * 这里的 CURRENT_VERSION、RELEASES 顶部新条目（人话）。
 */
object Changelog {
    const val CURRENT_VERSION = "v2.2.0.0"

    data class Release(val version: String, val date: String, val notes: List<String>)

    val RELEASES: List<Release> = listOf(
        Release(
            version = "v2.2.0.0",
            date = "2026-12-15",
            notes = listOf(
                "导出数据补全：现在带上已完成的时间和经验结算标记、待办计划时段、单次日程、经验流水和全部设置项，还加了格式版本号（现在是 1，旧导出也能读）。",
                "新增「恢复数据」：选备份 JSON 或直接粘贴文本，先看到学期 / 待办 / 计划块 / 单次日程各多少条，确认后才写进去。",
                "写入规则简单说：同一个 id 的记录整条覆盖，备份里没有的留着不动；恢复的学期会变成当前学期。写入失败整批回滚，不会留半份数据。"
            )
        ),
        Release(
            version = "v2.1.0.2",
            date = "2026-12-14",
            notes = listOf(
                "图标换成和白驹同系列的定稿图标。"
            )
        ),
        Release(
            version = "v2.1.0.1",
            date = "2026-12-14",
            notes = listOf(
                "图标换回定稿的外石内玉。"
            )
        ),
        Release(
            version = "v2.1.0.0",
            date = "2026-12-14",
            notes = listOf(
                "界面换成干净浅底：浅蓝灰底、白卡小间隙看着一体，米黄底去掉，主题蓝只点关键处。",
                "改成四页：周视图、待办、读书、我的。今日页砍掉，经验回到我的页，本周完成放在周视图顶部。",
                "新增待办页：今天到期、这周、以后三组一张大卡，勾选完成给经验，也能手动新建待办。",
                "新增读书页：接微信读书看本周读了多久、连续打卡、每日打卡格和正在读的书。Key 在我的页齿轮里填，只存本机。",
                "我的页经验条重做：等级大字加一条细蓝进度条；设置和更新日志收进齿轮。",
                "底部导航改成白底悬浮胶囊，切页轻微放大。"
            )
        ),
        Release(
            version = "v2.0.0.0",
            date = "2026-12-13",
            notes = listOf(
                "攻玉整体切换为计划表「日日新」：周视图单日时间轴、今日、待办叠卡、经验等级，保留 com.ren.gongyu 包名。",
                "待办可从 CSV 导入，计划块按周重复，学期周次自动换算。"
            )
        )
    )
}
