package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import cn.edu.sicnu.cs.xiaoquan.myapplication_finalexam.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator

/**
 * 主页：分区页签 + 商品列表 + 发布按钮。
 * 顶部搜索入口点击后跳转到独立搜索页（SearchActivity），搜索历史与结果都在该页展示。
 */
class HomeFragment : Fragment(R.layout.fragment_home) {

    /** 分区列表，第一项 null 表示“全部”。 */
    private val categories = ArrayList<Category?>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        categories.clear()
        categories.add(null)
        categories.addAll(Category.values())

        // 分区页签与商品列表 ViewPager 联动
        val pager = view.findViewById<ViewPager2>(R.id.viewpager)
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount(): Int = categories.size
            override fun createFragment(position: Int): Fragment =
                GoodsFragment.newInstance(categories[position])
        }
        TabLayoutMediator(view.findViewById<TabLayout>(R.id.tabs), pager) { tab, position ->
            tab.text = categories[position]?.let { getString(it.labelRes) }
                ?: getString(R.string.tab_all)
        }.attach()

        // 右下角悬浮按钮：打开发布商品页
        view.findViewById<FloatingActionButton>(R.id.fab_publish).setOnClickListener {
            startActivity(Intent(requireContext(), PublishActivity::class.java))
        }

        // 点击搜索入口，跳转到独立搜索页
        view.findViewById<View>(R.id.search_entry).setOnClickListener {
            startActivity(Intent(requireContext(), SearchActivity::class.java))
        }
    }
}
