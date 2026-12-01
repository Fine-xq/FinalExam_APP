package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.button.MaterialButton
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OrderAdapter(
    private val onAction: (Order) -> Unit
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    private val items = ArrayList<Order>()
    private var soldView = false
    private val reviewedIds = HashSet<Int>()
    private val dateFormat = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())

    fun submit(list: List<Order>, sold: Boolean, reviewed: Set<Int> = emptySet()) {
        items.clear()
        items.addAll(list)
        soldView = sold
        reviewedIds.clear()
        reviewedIds.addAll(reviewed)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val name: TextView = itemView.findViewById(R.id.tv_goods_name)
        private val role: TextView = itemView.findViewById(R.id.tv_role)
        private val info: TextView = itemView.findViewById(R.id.tv_info)
        private val price: TextView = itemView.findViewById(R.id.tv_price)
        private val time: TextView = itemView.findViewById(R.id.tv_time)
        private val status: TextView = itemView.findViewById(R.id.tv_order_status)
        private val action: MaterialButton = itemView.findViewById(R.id.btn_order_action)

        fun bind(order: Order) {
            val ctx = itemView.context
            name.text = order.goodsName
            role.text = ctx.getString(if (soldView) R.string.order_sold else R.string.order_bought)
            info.text = ctx.getString(R.string.order_info, order.buyerName, order.sellerName)
            price.text = ctx.getString(R.string.price_format, formatPrice(order.price))
            time.text = dateFormat.format(Date(order.time))

            val state = OrderStatus.fromKey(order.status)
            status.text = ctx.getString(state.labelRes)
            status.backgroundTintList = ColorStateList.valueOf(statusColor(state))
            status.setTextColor(ctx.getColor(R.color.white))

            action.visibility = View.GONE
            action.setOnClickListener(null)

            when {
                // 卖家：待发货 → 标记发货
                soldView && state == OrderStatus.PENDING_SHIP ->
                    showAction(R.string.action_ship, primary = true, order)

                // 买家：待发货 → 取消订单
                !soldView && state == OrderStatus.PENDING_SHIP ->
                    showAction(R.string.action_cancel_order, primary = false, order)

                // 买家：待收货 → 确认收货
                !soldView && state == OrderStatus.PENDING_RECEIPT ->
                    showAction(R.string.action_confirm_receive, primary = true, order)

                // 买家：已完成 → 去评价 / 已评价
                !soldView && state == OrderStatus.COMPLETED -> {
                    if (order.id in reviewedIds) {
                        showAction(R.string.action_reviewed, primary = false, order, enabled = false)
                    } else {
                        showAction(R.string.action_review, primary = true, order)
                    }
                }
            }
        }

        private fun showAction(
            textRes: Int,
            primary: Boolean,
            order: Order,
            enabled: Boolean = true
        ) {
            val ctx = itemView.context
            action.visibility = View.VISIBLE
            action.isEnabled = enabled
            action.text = ctx.getString(textRes)
            if (primary && enabled) {
                action.backgroundTintList = ColorStateList.valueOf(ctx.getColor(R.color.brand_orange))
                action.setTextColor(ctx.getColor(R.color.white))
                action.strokeColor = ColorStateList.valueOf(ctx.getColor(R.color.brand_orange))
            } else {
                action.backgroundTintList = ColorStateList.valueOf(0x00000000)
                action.setTextColor(ctx.getColor(R.color.brand_orange_dark))
                action.strokeColor = ColorStateList.valueOf(ctx.getColor(R.color.brand_orange))
            }
            action.setOnClickListener { if (enabled) onAction(order) }
        }

        private fun statusColor(state: OrderStatus): Int = when (state) {
            OrderStatus.PENDING_SHIP -> 0xFFFF7043.toInt()
            OrderStatus.PENDING_RECEIPT -> 0xFF26A69A.toInt()
            OrderStatus.COMPLETED -> 0xFF66BB6A.toInt()
            OrderStatus.CANCELLED -> 0xFF9E9E9E.toInt()
        }
    }
}
