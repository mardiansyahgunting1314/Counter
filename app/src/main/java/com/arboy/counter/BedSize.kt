package com.arboy.counter

/** Size of one bed; an empty field counts as 0. */
data class BedSize(val rows: Int, val columns: Int) {
    val total: Long get() = rows.toLong() * columns.toLong()
    val isFilled: Boolean get() = rows > 0 && columns > 0
}
