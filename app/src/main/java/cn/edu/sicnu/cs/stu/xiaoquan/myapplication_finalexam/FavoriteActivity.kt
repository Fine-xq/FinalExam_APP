package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 「我的收藏」页面：展示当前用户收藏的商品，支持单条取消收藏。
 * 结构与 [BrowseActivity] 一致，列表复用通用 [GoodsAdapter]。
 */
class FavoriteActivity : BaseActivity() {

    /** 商品卡片适配器：点击进入详情，右侧按钮走取消收藏流程 */
    private val adapter = GoodsAdapter(
        isMine = false,
        onItemClick = { goods ->
            startActivity(
                Intent(this, DetailActivity::class.java)
                    .putExtra(DetailActivity.EXTRA_GOODS_ID, goods.id)
            )
        },
        onActionClick = { goods -> confirmRemove(goods) },
        deleteAction = true,
        actionLabelRes = R.string.favorite_remove_action
    )
    private lateinit var recycler: RecyclerView
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_favorite)

        // 标题栏返回按钮
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        recycler = findViewById(R.id.rv_favorite)
        emptyView = findViewById(R.id.tv_empty)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter
    }

    /** 每次回到页面都重新拉取，保证取消收藏后列表即时更新 */
    override fun onResume() {
        super.onResume()
        loadFavorites()
    }

    private fun loadFavorites() {
        lifecycleScope.launch {
            val data = withContext(Dispatchers.IO) { Repository.getFavoriteGoods(Session.uid) }
            adapter.submit(data)
            val isEmpty = data.isEmpty()
            emptyView.visibility = if (isEmpty) View.VISIBLE else View.GONE
            recycler.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }
    }

    /** 弹出确认框，确认后取消收藏该商品（不影响商品本身）。 */
    private fun confirmRemove(goods: Goods) {
        AlertDialog.Builder(this)
            .setTitle(R.string.favorite_remove_title)
            .setMessage(getString(R.string.favorite_remove_message, goods.name))
            .setPositiveButton(R.string.favorite_remove_action) { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        Repository.removeFavorite(goods.id, Session.uid)
                    }
                    Toast.makeText(
                        this@FavoriteActivity,
                        if (ok) R.string.favorite_removed else R.string.order_action_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                    loadFavorites()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
