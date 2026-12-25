package com.arboy.counter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NurseryReportTest {

    private val areas = listOf(
        Area(1, "Blok A", "Sengon", "", listOf(BedGroup(10, 20, 3), BedGroup(5, 8, 1))),
        Area(2, "Blok B", " sengon", "", listOf(BedGroup(10, 10, 1))),
        Area(3, "Blok C", "Mahoni", "", listOf(BedGroup(4, 5, 2)))
    )
    private val movements = listOf(
        movement(1, 1, MovementType.OUT, 200, "2026-12-02"),
        movement(2, 1, MovementType.DEAD, 40, "2026-11-30"),
        movement(3, 2, MovementType.IN, 50, "2026-12-05")
    )
    private val report = NurseryReport(areas, movements)

    @Test
    fun calculatesTheStockOfEachArea() {
        assertEquals(listOf(640L, 100L, 40L), report.perArea.map { it.stock.initial })
        assertEquals(listOf(400L, 150L, 40L), report.perArea.map { it.stock.remaining })
        assertEquals(4L, areas[0].bedCount)
    }

    @Test
    fun totalsAllAreas() {
        assertEquals(Stock(780, 50, 200, 40), report.total)
        assertEquals(590L, report.total.remaining)
    }

    @Test
    fun groupsSpeciesIgnoringCaseAndSpaces() {
        assertEquals(listOf("Sengon" to 550L, "Mahoni" to 40L), report.perSpecies.map { it.species to it.stock.remaining })
    }

    @Test
    fun groupsMovementsByMonthNewestFirst() {
        assertEquals(listOf("2026-12", "2026-11"), report.perMonth.map { it.month })
        assertEquals(200L, report.perMonth[0].stock.outgoing)
    }

    @Test
    fun survivalRateNeedsSeedlings() {
        assertNull(Stock.EMPTY.survivalRate)
        assertEquals(0.9, Stock(100, 0, 50, 10).survivalRate!!, 1e-9)
    }

    private fun movement(id: Long, area: Long, type: MovementType, quantity: Long, date: String) =
        Movement(id, area, type, quantity, date, "", "")
}
