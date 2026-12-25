package com.arboy.counter

/** Result when all beds have the same size. */
data class SameSizeResult(
    val bed: BedSize,
    val bedCount: Int,
    val grandTotal: Long
)

/** Result when every bed has its own size. */
data class CustomBedsResult(
    val bedTotals: List<Long>,
    val filledBeds: Int,
    val grandTotal: Long
)
