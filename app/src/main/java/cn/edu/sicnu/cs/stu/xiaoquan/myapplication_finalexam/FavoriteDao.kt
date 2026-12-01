package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

/**
 * 收藏数据访问接口（DAO），由 Repository 统一实现。
 * 只记录「当前登录用户」与商品之间的收藏关系。
 */
interface FavoriteDao {

    /**
     * 切换收藏状态：已收藏则取消，未收藏则加入。
     * @return 切换后的状态，true 表示当前已收藏，false 表示已取消收藏
     */
    suspend fun toggleFavorite(goodsId: Int, userId: Int): Boolean

    /** 查询某件商品是否已被当前用户收藏。 */
    suspend fun isFavorited(goodsId: Int, userId: Int): Boolean

    /** 当前用户收藏的商品列表，按最近收藏在前排序；商品被删除时自动剔除。 */
    suspend fun getFavoriteGoods(userId: Int): List<Goods>

    /** 移除当前用户对某件商品的收藏，返回是否移除成功。 */
    suspend fun removeFavorite(goodsId: Int, userId: Int): Boolean
}
