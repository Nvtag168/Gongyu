package com.ren.gongyu

/** 更新日志：每发一版，在最前面加一条。写人话，不写实现。 */

const val CURRENT_VERSION = "v1.0.0.0"

data class Release(
    val version: String,
    val date: String,
    val points: List<String>
)

val RELEASES: List<Release> = listOf(
    Release(
        "v1.0.0.0", "12-11", listOf(
            "正式版：从 v0.99 试用版转正",
            "错玉页的题干原来压在墨卡上看不清，修好了",
            "玉环放进深色卡里也能看清了",
            "纸卡顶部加细亮线、底下加薄影；墨卡左上透一点钢蓝柔光"
        )
    ),
    Release(
        "v0.99.99.99", "12-11", listOf(
            "照器物原型重做界面：玉纸底、钴蓝主色、每页一块玉卡，环形是攻玉的器物",
            "四页并成五页：复习、单词、课表、错玉、我的",
            "错玉是新增的一页：错题当璞玉，磨穿 = 连对两次",
            "复习页的玉环是今日复习进度，做完就满圈",
            "导航换成悬浮图标胶囊，当前页是主色实心的那一枚",
            "设置、导出、更新日志收进「我的」页右上角的齿轮"
        )
    )
)
