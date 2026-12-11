package com.ren.gongyu

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 一张错题卡。复习带路靠它排队。
 * round：0 = 新加的还没复过；1/2/3 = 已经过了第 3/7/15 天那一轮
 */
data class Card(
    val id: String,
    val course: String,
    val point: String,
    val wrongAt: Long,
    val round: Int = 0,
    val nextAt: Long = 0L,
    val mastered: Boolean = false,
    val misses: Int = 0
)

/** 一个要背的词 */
data class Word(
    val id: String,
    val text: String,
    val meaning: String,
    val addedAt: Long,
    val known: Boolean = false,
    val seen: Int = 0
)

data class Course(
    val id: String,
    val name: String,
    val weeksLeft: Int
)

class StudyStore(ctx: Context) {
    private val cardFile = File(ctx.filesDir, "cards.json")
    private val wordFile = File(ctx.filesDir, "words.json")
    private val courseFile = File(ctx.filesDir, "courses.json")

    private var cardCache: MutableList<Card>? = null
    private var wordCache: MutableList<Word>? = null
    private var courseCache: MutableList<Course>? = null

    init {
        // 只在文件真不存在时灌一次。删光了重启不会再回来。
        val now = System.currentTimeMillis()
        if (!cardFile.exists()) {
            val list = mutableListOf(
                Card("seed-c1", "统计学", "标准误和标准差的区别", now - 2 * 86400_000L, 0, now - 2 * 86400_000L + 3 * 86400_000L),
                Card("seed-c2", "社会学", "韦伯的理想类型不是分类", now - 8 * 86400_000L, 1, now - 8 * 86400_000L + 7 * 86400_000L, misses = 1),
                Card("seed-c3", "统计学", "p 值不等于原假设为真的概率", now - 1 * 86400_000L, 0, now - 86400_000L + 3 * 86400_000L)
            )
            cardCache = list
            saveCards(list)
        }
        if (!wordFile.exists()) {
            val list = mutableListOf(
                Word("seed-w1", "ubiquitous", "adj. 无处不在的", now - 3 * 86400_000L),
                Word("seed-w2", "mitigate", "v. 减轻，缓和", now - 2 * 86400_000L),
                Word("seed-w3", "candid", "adj. 坦率的", now - 86400_000L),
                Word("seed-w4", "deteriorate", "v. 恶化", now)
            )
            wordCache = list
            saveWords(list)
        }
        if (!courseFile.exists()) {
            val list = mutableListOf(
                Course("seed-k1", "统计学", 3),
                Course("seed-k2", "社会学", 5),
                Course("seed-k3", "英语", 3)
            )
            courseCache = list
            saveCourses(list)
        }
    }

    // ---------- 错题卡 ----------
    private fun loadCards(): MutableList<Card> {
        cardCache?.let { return it }
        val list = mutableListOf<Card>()
        if (cardFile.exists()) runCatching {
            val arr = JSONArray(cardFile.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Card(
                        id = o.optString("id"), course = o.optString("course"),
                        point = o.optString("point"), wrongAt = o.optLong("wrongAt"),
                        round = o.optInt("round"), nextAt = o.optLong("nextAt"),
                        mastered = o.optBoolean("mastered"), misses = o.optInt("misses")
                    )
                )
            }
        }
        cardCache = list
        return list
    }

    private fun saveCards(list: List<Card>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("course", it.course)
                    .put("point", it.point).put("wrongAt", it.wrongAt)
                    .put("round", it.round).put("nextAt", it.nextAt)
                    .put("mastered", it.mastered).put("misses", it.misses)
            )
        }
        runCatching { cardFile.writeText(arr.toString()) }
    }

    fun cards(): List<Card> = loadCards().filter { !it.mastered }.sortedBy { it.nextAt }

    /** 今天该复习的：到期了或者已经过期的 */
    fun dueToday(now: Long = System.currentTimeMillis()): List<Card> =
        cards().filter { it.nextAt <= now }

    fun allCount(): Int = loadCards().size
    fun masteredCount(): Int = loadCards().count { it.mastered }
    fun dueCount(): Int = dueToday().size

    fun addCard(course: String, point: String) {
        val list = loadCards()
        val now = System.currentTimeMillis()
        list.add(
            Card(
                id = "c-" + now.toString(36), course = course, point = point.trim(),
                wrongAt = now, round = 0, nextAt = now + 3 * 86400_000L
            )
        )
        saveCards(list)
    }

    /** 会了：进下一轮 3→7→15 天；第三轮过了就算掌握 */
    fun master(id: String) {
        val list = loadCards()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        val c = list[i]
        val now = System.currentTimeMillis()
        val nextRound = c.round + 1
        val next = when (nextRound) {
            1 -> now + 7 * 86400_000L
            2 -> now + 15 * 86400_000L
            else -> now
        }
        list[i] = c.copy(
            round = nextRound, nextAt = next,
            mastered = nextRound >= 3
        )
        saveCards(list)
    }

    /** 再练：退回这一轮，明天再来 */
    fun again(id: String) {
        val list = loadCards()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        val c = list[i]
        list[i] = c.copy(nextAt = System.currentTimeMillis() + 86400_000L, misses = c.misses + 1)
        saveCards(list)
    }

    fun removeCard(id: String) {
        val list = loadCards()
        list.removeAll { it.id == id }
        saveCards(list)
    }

    // ---------- 单词 ----------
    private fun loadWords(): MutableList<Word> {
        wordCache?.let { return it }
        val list = mutableListOf<Word>()
        if (wordFile.exists()) runCatching {
            val arr = JSONArray(wordFile.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Word(
                        o.optString("id"), o.optString("text"), o.optString("meaning"),
                        o.optLong("addedAt"), o.optBoolean("known"), o.optInt("seen")
                    )
                )
            }
        }
        wordCache = list
        return list
    }

    private fun saveWords(list: List<Word>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject().put("id", it.id).put("text", it.text).put("meaning", it.meaning)
                    .put("addedAt", it.addedAt).put("known", it.known).put("seen", it.seen)
            )
        }
        runCatching { wordFile.writeText(arr.toString()) }
    }

    fun words(): List<Word> = loadWords().filter { !it.known }.sortedBy { it.addedAt }
    fun wordTotal(): Int = loadWords().size
    fun wordKnown(): Int = loadWords().count { it.known }

    fun addWord(text: String, meaning: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        val list = loadWords()
        list.add(
            Word("w-" + System.currentTimeMillis().toString(36), t, meaning.trim(), System.currentTimeMillis())
        )
        saveWords(list)
    }

    fun markWord(id: String, known: Boolean) {
        val list = loadWords()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        val w = list[i]
        list[i] = w.copy(known = known, seen = w.seen + 1)
        saveWords(list)
    }

    /** 再想想：见过的次数加一，不标记认识 */
    fun grindAgainWord(id: String) {
        val list = loadWords()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        list[i] = list[i].copy(seen = list[i].seen + 1)
        saveWords(list)
    }

    fun removeWord(id: String) {
        val list = loadWords()
        list.removeAll { it.id == id }
        saveWords(list)
    }

    // ---------- 课程 ----------
    private fun loadCourses(): MutableList<Course> {
        courseCache?.let { return it }
        val list = mutableListOf<Course>()
        if (courseFile.exists()) runCatching {
            val arr = JSONArray(courseFile.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(Course(o.optString("id"), o.optString("name"), o.optInt("weeksLeft")))
            }
        }
        courseCache = list
        return list
    }

    private fun saveCourses(list: List<Course>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("id", it.id).put("name", it.name).put("weeksLeft", it.weeksLeft))
        }
        runCatching { courseFile.writeText(arr.toString()) }
    }

    fun courses(): List<Course> = loadCourses().sortedBy { it.weeksLeft }

    fun addCourse(name: String, weeks: Int) {
        val n = name.trim()
        if (n.isEmpty()) return
        val list = loadCourses()
        list.add(Course("k-" + System.currentTimeMillis().toString(36), n, weeks))
        saveCourses(list)
    }

    fun removeCourse(id: String) {
        val list = loadCourses()
        list.removeAll { it.id == id }
        saveCourses(list)
    }

    // ---------- 错玉（错题当璞玉，磨穿 = 不再错） ----------
    /** 待磨：没磨穿的，错得最多的排前面 */
    fun mistakeList(): List<Card> = loadCards().filter { !it.mastered }.sortedByDescending { it.misses }
    /** 已磨穿 */
    fun passedList(): List<Card> = loadCards().filter { it.mastered }
    fun mistakeCount(): Int = mistakeList().size
    fun passedCount(): Int = passedList().size
    fun subjectList(): List<String> = loadCards().map { it.course }.distinct()

    /** 磨穿一道：直接标 mastered，列表里立刻消失、进「已磨穿」 */
    fun grind(id: String) {
        val list = loadCards()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        list[i] = list[i].copy(mastered = true)
        saveCards(list)
    }

    /** 再磨一次：错的次数加一，时间刷新 */
    fun grindAgain(id: String) {
        val list = loadCards()
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return
        list[i] = list[i].copy(misses = list[i].misses + 1, wrongAt = System.currentTimeMillis())
        saveCards(list)
    }

    // ---------- 示例数据管理 ----------
    fun demoCount(): Int =
        loadCards().count { Demo.isSeed(it.id) } +
            loadWords().count { Demo.isSeed(it.id) } +
            loadCourses().count { Demo.isSeed(it.id) }

    fun clearDemo() {
        cardCache = loadCards().filterNot { Demo.isSeed(it.id) }.toMutableList(); saveCards(cardCache!!)
        wordCache = loadWords().filterNot { Demo.isSeed(it.id) }.toMutableList(); saveWords(wordCache!!)
        courseCache = loadCourses().filterNot { Demo.isSeed(it.id) }.toMutableList(); saveCourses(courseCache!!)
    }

    /** 重新载入示例：缺哪条补哪条，自己写的一条不动 */
    fun reseedDemo() {
        val now = System.currentTimeMillis()
        val cards = loadCards()
        if (cards.none { it.id == "seed-c1" }) cards.add(Card("seed-c1", "统计学", "标准误和标准差的区别", now - 2 * 86400_000L, 0, now - 2 * 86400_000L + 3 * 86400_000L))
        if (cards.none { it.id == "seed-c2" }) cards.add(Card("seed-c2", "社会学", "韦伯的理想类型不是分类", now - 8 * 86400_000L, 1, now - 8 * 86400_000L + 7 * 86400_000L, misses = 1))
        if (cards.none { it.id == "seed-c3" }) cards.add(Card("seed-c3", "统计学", "p 值不等于原假设为真的概率", now - 86400_000L, 0, now - 86400_000L + 3 * 86400_000L))
        saveCards(cards)

        val words = loadWords()
        if (words.none { it.id == "seed-w1" }) words.add(Word("seed-w1", "ubiquitous", "adj. 无处不在的", now - 3 * 86400_000L))
        if (words.none { it.id == "seed-w2" }) words.add(Word("seed-w2", "mitigate", "v. 减轻，缓和", now - 2 * 86400_000L))
        if (words.none { it.id == "seed-w3" }) words.add(Word("seed-w3", "candid", "adj. 坦率的", now - 86400_000L))
        if (words.none { it.id == "seed-w4" }) words.add(Word("seed-w4", "deteriorate", "v. 恶化", now))
        saveWords(words)

        val courses = loadCourses()
        if (courses.none { it.id == "seed-k1" }) courses.add(Course("seed-k1", "统计学", 3))
        if (courses.none { it.id == "seed-k2" }) courses.add(Course("seed-k2", "社会学", 5))
        if (courses.none { it.id == "seed-k3" }) courses.add(Course("seed-k3", "英语", 3))
        saveCourses(courses)
    }
}
