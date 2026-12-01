package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 「我的收藏」页面：展示当前用户收藏的商品。
 * 结构与 [BrowseActivity] 一致，列表复用通用 [GoodsAdapter]。
 */
class FavoriteActivity : BaseActivity() {

    /** 商品卡片适配器：点击进入详情，右侧按钮走通用购买流程 */
    private val adapter = GoodsAdapter(
        isMine = false,
        onItemClick = { goods ->
            startActivity(
                Intent(this, DetailActivity::class.java)
                    .putExtra(DetailActivity.EXTRA_GOODS_ID, goods.id)
            )
        },
        onActionClick = { goods ->
            ShopActions.confirmBuy(this, goods, lifecycleScope) { loadFavorites() }
        }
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
}
