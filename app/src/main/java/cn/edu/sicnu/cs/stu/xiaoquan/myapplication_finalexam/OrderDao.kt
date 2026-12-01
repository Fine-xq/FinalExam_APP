package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

interface OrderDao {
    suspend fun getOrdersBought(userId: Int): List<Order>
    suspend fun getOrdersSold(userId: Int): List<Order>

    /** 卖家标记发货 / 交付：待发货 → 待收货。 */
    suspend fun shipOrder(orderId: Int, sellerId: Int): Boolean

    /** 买家确认收货：待收货 → 已完成。 */
    suspend fun confirmReceive(orderId: Int, buyerId: Int): Boolean

    /** 买家在待发货阶段取消订单：→ 已取消，并把商品回滚为在售。 */
    suspend fun cancelOrder(orderId: Int, buyerId: Int): Boolean
}
