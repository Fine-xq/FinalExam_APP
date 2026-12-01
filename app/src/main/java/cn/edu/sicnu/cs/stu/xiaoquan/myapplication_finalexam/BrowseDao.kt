package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

interface BrowseDao {
    suspend fun addBrowse(goodsId: Int, userId: Int): Boolean
    suspend fun getBrowseGoods(userId: Int): List<Goods>

    /** 删除当前用户对某件商品的浏览记录，返回是否删除成功。 */
    suspend fun deleteBrowse(goodsId: Int, userId: Int): Boolean
}
