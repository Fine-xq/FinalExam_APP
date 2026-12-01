package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 独立搜索页：顶部返回按钮 + 输入框。
 * 输入框为空时，下方展示当前用户的搜索历史；输入或提交关键字后，
 * 切换为跨分区的商品结果列表，匹配规则与主页一致（中文原文 / 拼音全拼 / 首字母）。
 */
class SearchActivity : BaseActivity() {

    /** 商品列表适配器，复用通用商品卡片；点卡片进详情，点按钮走购买流程。 */
    private val adapter = GoodsAdapter(
        isMine = false,
        onItemClick = { openDetail(it) },
        onActionClick = { buy(it) }
    )

    private lateinit var input: EditText
    private lateinit var recycler: RecyclerView
    private lateinit var emptyView: TextView
    private lateinit var historyPanel: View
    private lateinit var chipGroup: ChipGroup

    /** 当前结果对应的关键字，购买成功后用它刷新结果列表。 */
    private var currentKeyword = ""

    /** 防抖记录历史的协程，输入过程中持续取消，停顿后再写入。 */
    private var historyJob: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_search)

        // 绑定页面控件
        input = findViewById(R.id.et_search)
        recycler = findViewById(R.id.rv_result)
        emptyView = findViewById(R.id.tv_empty)
        historyPanel = findViewById(R.id.history_panel)
        chipGroup = findViewById(R.id.chip_group)

        // 返回按钮：关闭本页回到主页
        findViewById<ImageView>(R.id.iv_back).setOnClickListener { finish() }

        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        // 输入内容变化时实时过滤商品
        input.doAfterTextChanged { text ->
            onKeywordChanged(text?.toString().orEmpty().trim())
        }
        // 点击输入法上的“搜索”键提交：写入历史并刷新结果
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                submitSearch()
                true
            } else {
                false
            }
        }

        // 清空当前用户的搜索历史
        findViewById<TextView>(R.id.btn_clear_history).setOnClickListener { clearHistory() }

        // 进入页面自动聚焦输入框，方便直接输入
        input.requestFocus()
    }

    override fun onResume() {
        super.onResume()
        // 返回本页且输入框为空时，重新展示搜索历史
        if (input.text?.toString().orEmpty().trim().isEmpty()) loadHistory()
    }

    /** 按关键字切换展示：空关键字显示历史，否则显示匹配的商品结果。 */
    private fun onKeywordChanged(keyword: String) {
        currentKeyword = keyword

        if (keyword.isEmpty()) {
            // 清空结果，恢复历史面板；同时取消待执行的历史记录任务
            historyJob?.cancel()
            adapter.submit(emptyList())
            recycler.visibility = View.GONE
            emptyView.visibility = View.GONE
            loadHistory()
            return
        }

        // 有关键字时隐藏历史面板，后台线程做拼音匹配过滤
        historyPanel.visibility = View.GONE
        lifecycleScope.launch {
            val list = withContext(Dispatchers.IO) {
                Repository.getAllGoods().filter {
                    PinyinMatcher.matches(it.name, keyword) ||
                        PinyinMatcher.matches(it.desc, keyword)
                }
            }
            adapter.submit(list)
            val none = list.isEmpty()
            recycler.visibility = if (none) View.GONE else View.VISIBLE
            emptyView.visibility = if (none) View.VISIBLE else View.GONE
        }

        // 防抖：输入停顿 600ms 后自动把关键字写入历史，避免每个字符都落盘
        historyJob?.cancel()
        historyJob = lifecycleScope.launch {
            delay(600)
            withContext(Dispatchers.IO) {
                Repository.addSearchHistory(keyword, Session.uid)
            }
        }
    }

    /** 提交搜索：先把关键字写入历史记录，再刷新结果列表。 */
    private fun submitSearch() {
        val keyword = input.text?.toString().orEmpty().trim()
        if (keyword.isEmpty()) return
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                Repository.addSearchHistory(keyword, Session.uid)
            }
            onKeywordChanged(keyword)
        }
    }

    /** 加载当前用户的搜索历史，渲染为可点击的标签。 */
    private fun loadHistory() {
        lifecycleScope.launch {
            val history = withContext(Dispatchers.IO) {
                Repository.getSearchHistory(Session.uid)
            }
            chipGroup.removeAllViews()
            history.forEach { kw ->
                val chip = Chip(this@SearchActivity)
                chip.text = kw
                chip.isClickable = true
                // 点击历史标签：回填到输入框并按该词搜索
                chip.setOnClickListener {
                    input.setText(kw)
                    submitSearch()
                }
                chipGroup.addView(chip)
            }
            historyPanel.visibility = if (history.isEmpty()) View.GONE else View.VISIBLE
        }
    }

    /** 清空搜索历史后重新渲染标签区。 */
    private fun clearHistory() {
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                Repository.clearSearchHistory(Session.uid)
            }
            loadHistory()
        }
    }

    /** 打开商品详情页。 */
    private fun openDetail(goods: Goods) {
        startActivity(
            Intent(this, DetailActivity::class.java)
                .putExtra(DetailActivity.EXTRA_GOODS_ID, goods.id)
        )
    }

    /** 购买商品：成交后按当前关键字刷新结果列表。 */
    private fun buy(goods: Goods) {
        ShopActions.confirmBuy(this, goods, lifecycleScope) {
            onKeywordChanged(currentKeyword)
        }
    }
}
