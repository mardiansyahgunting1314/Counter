package com.arboy.counter

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.arboy.counter.databinding.LanguageSwitchBinding

/** Lets the user choose the language of the app. Until then it follows the language of the device. */
fun LanguageSwitchBinding.setUp() {
    val current = root.context.getString(R.string.language_tag)
    languageGroup.check(if (current == "id") R.id.btnIndonesian else R.id.btnEnglish)
    // Click listeners, because a checked listener would also fire when the screen restores its state.
    btnIndonesian.setOnClickListener { choose("id") }
    btnEnglish.setOnClickListener { choose("en") }
}

/** Recreates the open screens in the new language. */
private fun choose(tag: String) = AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
