package com.arboy.counter

import java.util.Locale

/** Seedling counts for an area, a species or the whole nursery. */
data class Stock(val initial: Long, val incoming: Long, val outgoing: Long, val dead: Long) {
    val remaining: Long get() = initial + incoming - outgoing - dead

    /** Share of all seedlings that did not die, or null when there are none. */
    val survivalRate: Double?
        get() = (initial + incoming).takeIf { it > 0 }?.let { 1.0 - dead.toDouble() / it }

    operator fun plus(other: Stock) = Stock(
        initial + other.initial, incoming + other.incoming,
        outgoing + other.outgoing, dead + other.dead
    )

    companion object {
        val EMPTY = Stock(0, 0, 0, 0)

        fun of(initial: Long, movements: List<Movement>): Stock {
            fun sum(type: MovementType) = movements.filter { it.type == type }.sumOf { it.quantity }
            return Stock(initial, sum(MovementType.IN), sum(MovementType.OUT), sum(MovementType.DEAD))
        }
    }
}

data class AreaStock(val area: Area, val stock: Stock)
data class SpeciesStock(val species: String, val areaCount: Int, val stock: Stock)

/** [month] is `yyyy-MM`; the initial stock is not part of a month. */
data class MonthStock(val month: String, val stock: Stock)

/** Everything the report screen and the Excel file show. */
class NurseryReport(areas: List<Area>, val movements: List<Movement>) {

    private val byArea = movements.groupBy { it.areaId }

    val perArea: List<AreaStock> =
        areas.map { AreaStock(it, Stock.of(it.initialStock, byArea[it.id].orEmpty())) }

    val total: Stock = perArea.sumStock()

    val perSpecies: List<SpeciesStock> = perArea
        .groupBy { it.area.species.trim().lowercase(Locale.ROOT) }
        .map { (_, items) -> SpeciesStock(items.first().area.species.trim(), items.size, items.sumStock()) }
        .sortedByDescending { it.stock.remaining }

    val perMonth: List<MonthStock> = movements
        .groupBy { it.date.take(7) }
        .map { (month, items) -> MonthStock(month, Stock.of(0, items)) }
        .sortedByDescending { it.month }

    fun stockOf(areaId: Long): Stock = perArea.firstOrNull { it.area.id == areaId }?.stock ?: Stock.EMPTY

    private fun List<AreaStock>.sumStock() = fold(Stock.EMPTY) { sum, item -> sum + item.stock }
}
