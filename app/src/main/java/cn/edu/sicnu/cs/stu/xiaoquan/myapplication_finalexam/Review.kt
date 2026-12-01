package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import java.io.Serializable

/**
 * 成交评价：买家在订单完成后对卖家的一次评分与评语。
 * 一个订单最多对应一条评价（由 Repository 保证）。
 */
data class Review(
    val id: Int = 0,
    val orderId: Int,
    val goodsId: Int,
    val goodsName: String,
    val buyerId: Int,
    val buyerName: String,
    val sellerId: Int,
    val sellerName: String,
    val rating: Int,
    val content: String,
    val time: Long = System.currentTimeMillis()
) : Serializable {
    companion object {
        private const val serialVersionUID = 1L
    }
}
