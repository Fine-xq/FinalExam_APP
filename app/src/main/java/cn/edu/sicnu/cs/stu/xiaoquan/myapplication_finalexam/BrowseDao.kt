package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

interface BrowseDao {
    suspend fun addBrowse(goodsId: Int, userId: Int): Boolean
    suspend fun getBrowseGoods(userId: Int): List<Goods>
}
