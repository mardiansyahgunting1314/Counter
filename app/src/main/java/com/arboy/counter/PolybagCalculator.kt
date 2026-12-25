package com.arboy.counter

/** Parses the form values and calculates the polybag totals. */
class PolybagCalculator {

    fun parseBed(rows: String?, columns: String?): BedSize =
        BedSize(parsePositiveInt(rows), parsePositiveInt(columns))

    /** A blank bed count means one bed. */
    fun parseBedCount(value: String?): Int =
        if (value.isNullOrBlank()) 1 else parsePositiveInt(value, 0).coerceAtLeast(0)

    fun parsePositiveInt(value: String?, defaultValue: Int = 0): Int {
        if (value.isNullOrBlank()) return defaultValue
        val parsed = value.trim().toLongOrNull() ?: return defaultValue
        return when {
            parsed < 0 -> 0
            parsed > Int.MAX_VALUE -> Int.MAX_VALUE
            else -> parsed.toInt()
        }
    }

    fun calculateSameSize(bed: BedSize, bedCount: Int): SameSizeResult =
        SameSizeResult(bed, bedCount, bed.total * bedCount.toLong())

    fun calculateCustom(beds: List<BedSize>): CustomBedsResult {
        val totals = beds.map { it.total }
        return CustomBedsResult(totals, beds.count { it.isFilled }, totals.sum())
    }
}
