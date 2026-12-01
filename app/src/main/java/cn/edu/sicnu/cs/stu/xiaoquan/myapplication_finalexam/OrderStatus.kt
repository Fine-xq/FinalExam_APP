package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import androidx.annotation.StringRes
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R

/**
 * 订单状态机：
 * 待发货（买家已下单）→ 待收货（卖家已发货/已交付）→ 已完成（买家确认收货，可评价）；
 * 待发货阶段买家可取消 → 已取消（商品回滚为在售）。
 */
enum class OrderStatus(val key: String, @StringRes val labelRes: Int) {
    PENDING_SHIP("PENDING_SHIP", R.string.order_status_pending_ship),
    PENDING_RECEIPT("PENDING_RECEIPT", R.string.order_status_pending_receipt),
    COMPLETED("COMPLETED", R.string.order_status_completed),
    CANCELLED("CANCELLED", R.string.order_status_cancelled);

    companion object {
        /** 旧版本订单没有 status 字段，反序列化为 null，统一迁移为「已完成」（旧版购买即成交）。 */
        fun fromKey(key: String?): OrderStatus =
            values().firstOrNull { it.key == key } ?: COMPLETED
    }
}
