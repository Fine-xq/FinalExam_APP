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
 * 浏览记录页：展示当前用户最近浏览过的商品，支持单条删除。
 */
class BrowseActivity : BaseActivity() {

    // 右侧按钮按「删除」模式展示，点击弹出确认框后移除对应浏览记录
    private val adapter = GoodsAdapter(
        isMine = false,
        onItemClick = { goods ->
            startActivity(
                Intent(this, DetailActivity::class.java)
                    .putExtra(DetailActivity.EXTRA_GOODS_ID, goods.id)
            )
        },
        onActionClick = { goods -> confirmDelete(goods) },
        deleteAction = true
    )
    private lateinit var recycler: RecyclerView
    private lateinit var emptyView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_browse)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        recycler = findViewById(R.id.rv_browse)
        emptyView = findViewById(R.id.tv_empty)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter
    }

    override fun onResume() {
        super.onResume()
        loadBrowse()
    }

    private fun loadBrowse() {
        lifecycleScope.launch {
            val data = withContext(Dispatchers.IO) { Repository.getBrowseGoods(Session.uid) }
            adapter.submit(data)
            val isEmpty = data.isEmpty()
            emptyView.visibility = if (isEmpty) View.VISIBLE else View.GONE
            recycler.visibility = if (isEmpty) View.GONE else View.VISIBLE
        }
    }

    /** 弹出确认框，确认后删除该条浏览记录（不影响商品本身）。 */
    private fun confirmDelete(goods: Goods) {
        AlertDialog.Builder(this)
            .setTitle(R.string.browse_delete_title)
            .setMessage(getString(R.string.browse_delete_message, goods.name))
            .setPositiveButton(R.string.action_delete) { _, _ ->
                lifecycleScope.launch {
                    val ok = withContext(Dispatchers.IO) {
                        Repository.deleteBrowse(goods.id, Session.uid)
                    }
                    Toast.makeText(
                        this@BrowseActivity,
                        if (ok) R.string.browse_deleted else R.string.order_action_failed,
                        Toast.LENGTH_SHORT
                    ).show()
                    loadBrowse()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }
}
