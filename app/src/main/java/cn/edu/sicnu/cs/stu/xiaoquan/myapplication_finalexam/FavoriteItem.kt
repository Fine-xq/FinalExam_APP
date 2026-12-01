package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import java.io.Serializable

/**
 * 收藏条目：记录某个用户收藏了哪件商品，以及收藏时间。
 * 与 [BrowseItem] 结构保持一致，通过对象序列化写入本地文件持久化。
 */
data class FavoriteItem(
    /** 被收藏商品的 id */
    val goodsId: Int,
    /** 收藏者的用户 id */
    val userId: Int,
    /** 收藏时间戳，用于按最近收藏在前排序 */
    val favoritedAt: Long = System.currentTimeMillis()
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}
