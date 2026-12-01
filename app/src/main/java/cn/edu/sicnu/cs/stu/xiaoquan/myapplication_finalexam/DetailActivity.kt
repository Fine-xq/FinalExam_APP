package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailActivity : BaseActivity() {

    private var goods: Goods? = null

    private lateinit var coverEmoji: TextView
    private lateinit var coverImage: ImageView
    private lateinit var tvName: TextView
    private lateinit var tvPrice: TextView
    private lateinit var tvMeta: TextView
    private lateinit var tvStatus: TextView
    private lateinit var tvDesc: TextView
    private lateinit var btnBuy: MaterialButton
    private lateinit var btnCart: MaterialButton
    private lateinit var btnChat: MaterialButton
    private lateinit var btnFavorite: MaterialButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        coverEmoji = findViewById(R.id.tv_cover)
        coverImage = findViewById(R.id.iv_cover)
        tvName = findViewById(R.id.tv_name)
        tvPrice = findViewById(R.id.tv_price)
        tvMeta = findViewById(R.id.tv_meta)
        tvStatus = findViewById(R.id.tv_status)
        tvDesc = findViewById(R.id.tv_desc)
        btnBuy = findViewById(R.id.btn_buy)
        btnCart = findViewById(R.id.btn_cart)
        btnChat = findViewById(R.id.btn_chat)
        btnFavorite = findViewById(R.id.btn_favorite)

        val goodsId = intent.getIntExtra(EXTRA_GOODS_ID, 0)
        lifecycleScope.launch {
            val data = withContext(Dispatchers.IO) { Repository.getGoodsById(goodsId) }
            if (data == null) {
                finish()
                return@launch
            }
            goods = data
            withContext(Dispatchers.IO) { Repository.addBrowse(data.id, Session.uid) }
            bind(data)
        }
    }

    private fun bind(data: Goods) {
        coverEmoji.text = data.category.emoji
        coverEmoji.visibility = View.VISIBLE
        coverImage.setImageDrawable(null)
        coverImage.visibility = View.GONE
        ImageLoader.loadCover(data, filesDir, coverImage) {
            coverEmoji.visibility = View.GONE
        }

        tvName.text = data.name
        tvPrice.text = getString(R.string.price_format, formatPrice(data.price))
        tvMeta.text = getString(
            R.string.detail_meta,
            getString(R.string.category_label, getString(data.category.labelRes)),
            getString(R.string.seller_label, data.sellerName)
        )
        tvStatus.text = getString(if (data.isSold) R.string.status_sold else R.string.status_on_sale)
        tvDesc.text = data.desc

        val own = data.sellerId == Session.uid
        val editable = own && !data.isSold
        btnBuy.isEnabled = editable || (!data.isSold && !own)
        btnBuy.text = when {
            editable -> getString(R.string.action_edit)
            data.isSold -> getString(R.string.status_sold)
            own -> getString(R.string.own_goods_hint)
            else -> getString(R.string.action_buy)
        }
        btnBuy.setOnClickListener {
            val current = goods ?: return@setOnClickListener
            if (editable) {
                startActivity(
                    Intent(this, PublishActivity::class.java)
                        .putExtra(PublishActivity.EXTRA_GOODS_ID, current.id)
                )
            } else {
                ShopActions.confirmBuy(this, current, lifecycleScope) { reload(current.id) }
            }
        }

        // 自己的商品不显示「联系卖家 / 加入购物车」
        btnChat.visibility = if (own) View.GONE else View.VISIBLE
        btnCart.visibility = if (own) View.GONE else View.VISIBLE
        btnCart.isEnabled = !data.isSold
        btnChat.setOnClickListener {
            startActivity(
                Intent(this, ChatActivity::class.java)
                    .putExtra(ChatActivity.EXTRA_PEER_ID, data.sellerId)
                    .putExtra(ChatActivity.EXTRA_PEER_NAME, data.sellerName)
                    .putExtra(ChatActivity.EXTRA_GOODS_ID, data.id)
                    .putExtra(ChatActivity.EXTRA_GOODS_NAME, data.name)
            )
        }
        btnCart.setOnClickListener { addToCart(data) }

        // 收藏按钮：先回查当前收藏状态，点击时在收藏 / 取消收藏之间切换
        lifecycleScope.launch {
            val favorited = withContext(Dispatchers.IO) {
                Repository.isFavorited(data.id, Session.uid)
            }
            bindFavoriteState(favorited)
        }
        btnFavorite.setOnClickListener { toggleFavorite(data) }

        loadSellerReviews(data.sellerId)
    }

    private fun addToCart(data: Goods) {
        lifecycleScope.launch {
            val result = withContext(Dispatchers.IO) {
                when {
                    Repository.getCartItems(Session.uid).any { it.goodsId == data.id } ->
                        R.string.add_cart_exists
                    Repository.addToCart(data.id, Session.uid) -> R.string.add_cart_success
                    else -> R.string.add_cart_failed
                }
            }
            Toast.makeText(this@DetailActivity, result, Toast.LENGTH_SHORT).show()
        }
    }

    /** 切换收藏状态，并按最新状态刷新按钮文案与提示。 */
    private fun toggleFavorite(data: Goods) {
        lifecycleScope.launch {
            val favorited = withContext(Dispatchers.IO) {
                Repository.toggleFavorite(data.id, Session.uid)
            }
            bindFavoriteState(favorited)
            Toast.makeText(
                this@DetailActivity,
                if (favorited) R.string.favorite_added else R.string.favorite_removed,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /** 根据收藏状态刷新收藏按钮的文案（未收藏 / 已收藏）。 */
    private fun bindFavoriteState(favorited: Boolean) {
        btnFavorite.text = getString(
            if (favorited) R.string.action_favorited else R.string.action_favorite
        )
    }

    /** 加载卖家信用分与全部成交评价。 */
    private fun loadSellerReviews(sellerId: Int) {
        lifecycleScope.launch {
            val (avg, count, reviews) = withContext(Dispatchers.IO) {
                val (rating, n) = Repository.getSellerRating(sellerId)
                Triple(rating, n, Repository.getReviewsForSeller(sellerId))
            }
            bindReviews(avg, count, reviews)
        }
    }

    private fun bindReviews(avg: Double, count: Int, reviews: List<Review>) {
        val ratingBar = findViewById<RatingBar>(R.id.rb_seller_rating)
        val summary = findViewById<TextView>(R.id.tv_seller_rating_summary)
        val empty = findViewById<TextView>(R.id.tv_review_empty)
        val container = findViewById<LinearLayout>(R.id.layout_reviews)
        container.removeAllViews()

        if (reviews.isEmpty()) {
            ratingBar.rating = 0f
            summary.text = ""
            empty.visibility = View.VISIBLE
            return
        }

        ratingBar.rating = avg.toFloat()
        summary.text = getString(
            R.string.seller_rating_summary,
            String.format(Locale.US, "%.1f", avg),
            count
        )
        empty.visibility = View.GONE
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        reviews.forEach { review ->
            val item = layoutInflater.inflate(R.layout.item_review, container, false)
            item.findViewById<TextView>(R.id.tv_review_buyer).text = review.buyerName
            item.findViewById<RatingBar>(R.id.rb_review_small).rating = review.rating.toFloat()
            item.findViewById<TextView>(R.id.tv_review_content).text = review.content
            item.findViewById<TextView>(R.id.tv_review_time).text = dateFormat.format(Date(review.time))
            container.addView(item)
        }
    }

    /** 从编辑页返回时刷新详情。 */
    override fun onResume() {
        super.onResume()
        goods?.let { reload(it.id) }
    }

    private fun reload(goodsId: Int) {
        lifecycleScope.launch {
            val updated = withContext(Dispatchers.IO) { Repository.getGoodsById(goodsId) }
            if (updated != null) {
                goods = updated
                bind(updated)
            }
        }
    }

    companion object {
        const val EXTRA_GOODS_ID = "goodsId"
    }
}
