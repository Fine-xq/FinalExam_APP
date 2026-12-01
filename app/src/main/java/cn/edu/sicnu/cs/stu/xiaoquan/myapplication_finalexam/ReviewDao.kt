package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

interface ReviewDao {
    /** 提交评价；订单未完成、重复评价或评分非法时返回 false。 */
    suspend fun addReview(review: Review): Boolean

    suspend fun getReviewForOrder(orderId: Int): Review?

    /** 某卖家收到的全部评价，按时间倒序。 */
    suspend fun getReviewsForSeller(sellerId: Int): List<Review>

    /** 卖家信用分：平均分（0~5）与评价条数；无评价时为 0.0 to 0。 */
    suspend fun getSellerRating(sellerId: Int): Pair<Double, Int>

    /** 某买家已评价过的订单 id 集合，用于订单列表按钮状态。 */
    suspend fun getReviewedOrderIds(buyerId: Int): Set<Int>
}
