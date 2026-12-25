package com.arboy.counter

/** A number of beds that share the same size. */
data class BedGroup(val rows: Int, val columns: Int, val beds: Int) {
    val total: Long get() = rows.toLong() * columns.toLong() * beds.toLong()
}

/** One nursery area. [id] is 0 until the area is saved. */
data class Area(
    val id: Long,
    val name: String,
    val species: String,
    val note: String,
    val groups: List<BedGroup>
) {
    val bedCount: Long get() = groups.sumOf { it.beds.toLong() }
    val initialStock: Long get() = groups.sumOf { it.total }
}

/** [code] is stored in the database, so it must never change. */
enum class MovementType(val code: String) {
    OUT("OUT"), IN("IN"), DEAD("DEAD");

    companion object {
        fun fromCode(code: String): MovementType = values().first { it.code == code }
    }
}

/** Seedlings that left, entered or died in an area. [date] is `yyyy-MM-dd`. */
data class Movement(
    val id: Long,
    val areaId: Long,
    val type: MovementType,
    val quantity: Long,
    val date: String,
    val party: String,
    val note: String
)
