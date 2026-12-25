package com.arboy.counter

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.arboy.counter.databinding.ActivityAboutBinding
import com.google.android.material.snackbar.Snackbar

class AboutActivity : AppCompatActivity() {

    private companion object {
        const val SOURCE_URL = "https://github.com/mardiansyahgunting1314/Counter"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityAboutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.languageSwitch.setUp()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.tvVersion.text = getString(R.string.version, BuildConfig.VERSION_NAME)
        binding.btnIntro.setOnClickListener { startActivity(Intent(this, IntroActivity::class.java)) }
        binding.btnSource.setOnClickListener {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SOURCE_URL)))
            } catch (e: ActivityNotFoundException) {
                Snackbar.make(binding.root, R.string.no_browser, Snackbar.LENGTH_LONG).show()
            }
        }
    }
}
