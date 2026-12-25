package com.arboy.counter

import android.content.Context
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Numbers and dates in the language of the app. */
class Formats(private val locale: Locale) {

    fun number(value: Long): String = NumberFormat.getIntegerInstance(locale).format(value)

    fun percent(value: Double?): String =
        if (value == null) "–"
        else NumberFormat.getPercentInstance(locale).apply { maximumFractionDigits = 1 }.format(value)

    fun date(isoDate: String): String = SimpleDateFormat("d MMM yyyy", locale).format(iso().parse(isoDate)!!)

    companion object {
        /** Reads the language from the resources, so numbers always match the texts around them. */
        fun of(context: Context) = Formats(Locale.forLanguageTag(context.getString(R.string.language_tag)))

        fun today(): String = iso().format(Date())

        fun isoDate(year: Int, month: Int, day: Int): String =
            String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)

        fun calendar(isoDate: String): Calendar = Calendar.getInstance().apply { time = iso().parse(isoDate)!! }

        private fun iso() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
}
