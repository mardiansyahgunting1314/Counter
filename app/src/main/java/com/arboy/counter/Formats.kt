package com.arboy.counter

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Numbers and dates the way they are shown in Indonesia. */
object Formats {
    private val indonesian = Locale("id", "ID")

    fun number(value: Long): String = NumberFormat.getIntegerInstance(indonesian).format(value)

    fun percent(value: Double?): String =
        if (value == null) "–"
        else NumberFormat.getPercentInstance(indonesian).apply { maximumFractionDigits = 1 }.format(value)

    fun today(): String = iso().format(Date())

    fun isoDate(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)

    fun calendar(isoDate: String): Calendar = Calendar.getInstance().apply { time = iso().parse(isoDate)!! }

    fun displayDate(isoDate: String): String =
        SimpleDateFormat("d MMM yyyy", indonesian).format(iso().parse(isoDate)!!)

    private fun iso() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
}
