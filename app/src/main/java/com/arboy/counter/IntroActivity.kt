package com.arboy.counter

import android.content.Context
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.viewpager2.widget.ViewPager2
import com.arboy.counter.databinding.ActivityIntroBinding
import com.arboy.counter.databinding.ItemIntroBinding

/** Short introduction, shown once and again from the About screen. */
class IntroActivity : AppCompatActivity() {

    companion object {
        private const val KEY_SEEN = "intro_seen"

        private fun preferences(context: Context) = context.getSharedPreferences("app", Context.MODE_PRIVATE)

        fun wasSeen(context: Context) = preferences(context).getBoolean(KEY_SEEN, false)
    }

    private data class Page(val icon: String, val title: Int, val body: Int)

    private val pages = listOf(
        Page("🌱", R.string.intro_1_title, R.string.intro_1_body),
        Page("🧮", R.string.intro_2_title, R.string.intro_2_body),
        Page("🚚", R.string.intro_3_title, R.string.intro_3_body),
        Page("📊", R.string.intro_4_title, R.string.intro_4_body)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityIntroBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.languageSwitch.setUp()

        binding.pager.adapter = ListAdapter<Page, ItemIntroBinding>(ItemIntroBinding::inflate) { page ->
            tvIcon.text = page.icon
            tvTitle.setText(page.title)
            tvBody.setText(page.body)
        }.apply { submit(pages) }
        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                val last = position == pages.lastIndex
                binding.tvPosition.text = getString(R.string.intro_position, position + 1, pages.size)
                binding.btnNext.setText(if (last) R.string.start else R.string.next)
                binding.btnSkip.visibility = if (last) View.INVISIBLE else View.VISIBLE
            }
        })
        binding.btnSkip.setOnClickListener { finish() }
        binding.btnNext.setOnClickListener {
            if (binding.pager.currentItem == pages.lastIndex) finish() else binding.pager.currentItem++
        }
    }

    override fun finish() {
        preferences(this).edit().putBoolean(KEY_SEEN, true).apply()
        super.finish()
    }
}
