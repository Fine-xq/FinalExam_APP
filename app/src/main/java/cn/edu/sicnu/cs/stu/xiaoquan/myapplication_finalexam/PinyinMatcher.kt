package cn.edu.sicnu.cs.stu.xiaoquan.myapplication_finalexam

import com.github.promeg.pinyinhelper.Pinyin

/**
 * 商品检索匹配：支持中文原文、拼音全拼与拼音首字母。
 * 例如「红米」可被 hongmi、HM 命中。
 */
object PinyinMatcher {

    fun matches(text: String?, keyword: String): Boolean {
        if (text.isNullOrEmpty()) return false
        val kw = keyword.trim().lowercase()
        if (kw.isEmpty()) return true
        if (text.contains(kw, ignoreCase = true)) return true

        val fullPinyin = StringBuilder()
        val initials = StringBuilder()
        for (ch in text) {
            if (Pinyin.isChinese(ch)) {
                val py = Pinyin.toPinyin(ch).lowercase()
                fullPinyin.append(py)
                if (py.isNotEmpty()) initials.append(py[0])
            } else {
                val raw = ch.lowercase()
                fullPinyin.append(raw)
                initials.append(raw)
            }
        }
        return fullPinyin.contains(kw) || initials.contains(kw)
    }
}
