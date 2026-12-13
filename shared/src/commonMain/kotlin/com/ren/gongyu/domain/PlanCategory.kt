package com.ren.gongyu.domain

/** 计划块类别。存英文 key，展示中文。 */
enum class PlanCategory(val key: String, val label: String) {
    STUDY("STUDY", "学习"),
    TUTOR("TUTOR", "家教"),
    OCCUPY("OCCUPY", "占用"),
    REST("REST", "休息"),
    OTHER("OTHER", "其他");

    companion object {
        fun fromKey(key: String?): PlanCategory? = entries.firstOrNull { it.key == key }
        fun labelOf(key: String?): String? = fromKey(key)?.label
    }
}
