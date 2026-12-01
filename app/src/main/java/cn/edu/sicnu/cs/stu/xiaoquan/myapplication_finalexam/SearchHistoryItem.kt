package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import java.io.Serializable

/**
 * 搜索历史条目：记录某用户搜索过的关键词与时间。
 */
data class SearchHistoryItem(
    val keyword: String,
    val userId: Int,
    val time: Long = System.currentTimeMillis()
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}
