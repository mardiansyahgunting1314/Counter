package com.arboy.counter

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.commitNow
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.navigation.NavigationBarView

/** Hosts the four main screens: bottom navigation on phones, a side rail on tablets. */
class MainActivity : AppCompatActivity() {

    private lateinit var toolbar: MaterialToolbar

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        toolbar = findViewById(R.id.toolbar)
        toolbar.setOnMenuItemClickListener {
            startActivity(Intent(this, AboutActivity::class.java))
            true
        }

        val nav = findViewById<NavigationBarView>(R.id.nav)
        nav.setOnItemSelectedListener {
            show(it.itemId)
            true
        }
        if (nav is BottomNavigationView) hideWhileTyping(nav)
        if (savedInstanceState == null) {
            show(R.id.nav_calculator)
            if (!IntroActivity.wasSeen(this)) startActivity(Intent(this, IntroActivity::class.java))
        }
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        show(findViewById<NavigationBarView>(R.id.nav).selectedItemId)
    }

    /** The keyboard would push the bottom navigation up and cover the form. */
    private fun hideWhileTyping(nav: BottomNavigationView) {
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            nav.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())
            ViewCompat.onApplyWindowInsets(view, insets)
        }
    }

    /** Hides instead of replacing, so a half-filled form survives a tab change. */
    private fun show(itemId: Int) {
        toolbar.setTitle(titleOf(itemId))
        val tag = itemTag(itemId)
        supportFragmentManager.commitNow {
            supportFragmentManager.fragments.filter { it.id == R.id.container && it.tag != tag }.forEach { hide(it) }
            val existing = supportFragmentManager.findFragmentByTag(tag)
            if (existing == null) add(R.id.container, create(itemId), tag) else show(existing)
        }
    }

    private fun create(itemId: Int): Fragment = when (itemId) {
        R.id.nav_areas -> AreasFragment()
        R.id.nav_movements -> MovementsFragment()
        R.id.nav_report -> ReportFragment()
        else -> CalculatorFragment()
    }

    private fun itemTag(itemId: Int) = when (itemId) {
        R.id.nav_areas -> "areas"
        R.id.nav_movements -> "movements"
        R.id.nav_report -> "report"
        else -> "calculator"
    }

    private fun titleOf(itemId: Int) = when (itemId) {
        R.id.nav_areas -> R.string.nav_areas
        R.id.nav_movements -> R.string.nav_movements
        R.id.nav_report -> R.string.nav_report
        else -> R.string.app_name
    }
}
