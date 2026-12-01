package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.os.Bundle
import android.view.View
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class OrdersActivity : BaseActivity() {

    private val adapter = OrderAdapter { order -> onOrderAction(order) }
    private lateinit var recycler: RecyclerView
    private lateinit var emptyView: TextView
    private var showingSold = false
    private var statusFilter: OrderStatus? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_orders)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        recycler = findViewById(R.id.rv_orders)
        emptyView = findViewById(R.id.tv_empty)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        findViewById<MaterialButtonToggleGroup>(R.id.toggle_orders)
            .addOnButtonCheckedListener { _, checkedId, isChecked ->
                if (!isChecked) return@addOnButtonCheckedListener
                showingSold = checkedId == R.id.btn_sold
                loadOrders()
            }

        findViewById<ChipGroup>(R.id.chip_status)
            .setOnCheckedStateChangeListener { group, checkedIds ->
                statusFilter = when {
                    checkedIds.contains(R.id.chip_status_ship) -> OrderStatus.PENDING_SHIP
                    checkedIds.contains(R.id.chip_status_receipt) -> OrderStatus.PENDING_RECEIPT
                    checkedIds.contains(R.id.chip_status_done) -> OrderStatus.COMPLETED
                    checkedIds.contains(R.id.chip_status_cancel) -> OrderStatus.CANCELLED
                    else -> null
                }
                loadOrders()
            }

        loadOrders()
    }

    private fun loadOrders() {
        lifecycleScope.launch {
            val (data, reviewedIds) = withContext(Dispatchers.IO) {
                val all = if (showingSold) {
                    Repository.getOrdersSold(Session.uid)
                } else {
                    Repository.getOrdersBought(Session.uid)
                }
                val filtered = statusFilter?.let { filter ->
                    all.filter { OrderStatus.fromKey(it.status) == filter }
                } ?: all
                val reviewed = if (!showingSold) Repository.getReviewedOrderIds(Session.uid) else emptySet()
                filtered to reviewed
            }
            adapter.submit(data, showingSold, reviewedIds)
            val isEmpty = data.isEmpty()
            emptyView.visibility = if (isEmpty) View.VISIBLE else View.GONE
            recycler.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }
    }

    /** 根据当前视角（买家/卖家）与订单状态分发操作。 */
    private fun onOrderAction(order: Order) {
        val state = OrderStatus.fromKey(order.status)
        when {
            showingSold && state == OrderStatus.PENDING_SHIP -> confirmShip(order)
            !showingSold && state == OrderStatus.PENDING_SHIP -> confirmCancel(order)
            !showingSold && state == OrderStatus.PENDING_RECEIPT -> confirmReceive(order)
            !showingSold && state == OrderStatus.COMPLETED -> showReviewDialog(order)
        }
    }

    private fun confirmShip(order: Order) {
        AlertDialog.Builder(this)
            .setTitle(R.string.ship_confirm_title)
            .setMessage(R.string.ship_confirm_message)
            .setPositiveButton(R.string.action_confirm) { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        Repository.shipOrder(order.id, Session.uid)
                    }
                    toast(if (ok) R.string.ship_success else R.string.order_action_failed)
                    loadOrders()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun confirmReceive(order: Order) {
        AlertDialog.Builder(this)
            .setTitle(R.string.receive_confirm_title)
            .setMessage(R.string.receive_confirm_message)
            .setPositiveButton(R.string.action_confirm) { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        Repository.confirmReceive(order.id, Session.uid)
                    }
                    toast(if (ok) R.string.receive_success else R.string.order_action_failed)
                    loadOrders()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun confirmCancel(order: Order) {
        AlertDialog.Builder(this)
            .setTitle(R.string.cancel_order_title)
            .setMessage(R.string.cancel_order_message)
            .setPositiveButton(R.string.action_confirm) { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        Repository.cancelOrder(order.id, Session.uid)
                    }
                    toast(if (ok) R.string.cancel_order_success else R.string.order_action_failed)
                    loadOrders()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    /** 完成订单后的评价弹窗：星级 + 评语，一单仅可评价一次。 */
    private fun showReviewDialog(order: Order) {
        val container = layoutInflater.inflate(R.layout.dialog_review, null)
        val ratingBar = container.findViewById<RatingBar>(R.id.rb_review)
        val etContent = container.findViewById<TextInputEditText>(R.id.et_review_content)

        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.review_title)
            .setView(container)
            .setPositiveButton(R.string.review_submit, null)
            .setNegativeButton(R.string.action_cancel, null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val rating = ratingBar.rating.toInt()
                val content = etContent.text?.toString()?.trim().orEmpty()
                if (rating <= 0 || content.isEmpty()) {
                    toast(R.string.review_invalid)
                    return@setOnClickListener
                }
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        Repository.addReview(
                            Review(
                                orderId = order.id,
                                goodsId = order.goodsId,
                                goodsName = order.goodsName,
                                buyerId = Session.uid,
                                buyerName = Session.username,
                                sellerId = order.sellerId,
                                sellerName = order.sellerName,
                                rating = rating,
                                content = content
                            )
                        )
                    }
                    if (ok) {
                        toast(R.string.review_success)
                        dialog.dismiss()
                        loadOrders()
                    } else {
                        toast(R.string.review_already)
                    }
                }
            }
        }
        dialog.show()
    }

    private fun toast(resId: Int) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show()
    }
}
