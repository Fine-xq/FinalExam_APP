package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

interface SearchHistoryDao {
    /** 记录一次搜索关键词；重复搜索同一词会更新为最近时间。 */
    suspend fun addSearchHistory(keyword: String, userId: Int)

    /** 当前用户的搜索关键词，按最近搜索在前排序。 */
    suspend fun getSearchHistory(userId: Int): List<String>

    /** 清空当前用户的搜索历史。 */
    suspend fun clearSearchHistory(userId: Int)
}
