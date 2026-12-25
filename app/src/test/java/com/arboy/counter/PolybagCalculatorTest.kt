package com.arboy.counter

import org.junit.Assert.assertEquals
import org.junit.Test

class PolybagCalculatorTest {

    private val calculator = PolybagCalculator()

    @Test
    fun parsesValuesAndClampsThem() {
        assertEquals(0, calculator.parsePositiveInt(null))
        assertEquals(0, calculator.parsePositiveInt("abc"))
        assertEquals(0, calculator.parsePositiveInt("-3"))
        assertEquals(12, calculator.parsePositiveInt(" 12 "))
        assertEquals(Int.MAX_VALUE, calculator.parsePositiveInt("99999999999"))
    }

    @Test
    fun blankBedCountMeansOneBed() {
        assertEquals(1, calculator.parseBedCount(""))
        assertEquals(0, calculator.parseBedCount("x"))
        assertEquals(4, calculator.parseBedCount("4"))
    }

    @Test
    fun calculatesBedsOfTheSameSize() {
        val result = calculator.calculateSameSize(calculator.parseBed("10", "5"), 3)
        assertEquals(50L, result.bed.total)
        assertEquals(150L, result.grandTotal)
    }

    @Test
    fun doesNotOverflowAnInt() {
        val result = calculator.calculateSameSize(BedSize(100_000, 100_000), 2)
        assertEquals(20_000_000_000L, result.grandTotal)
    }

    @Test
    fun sumsCustomBedsAndCountsTheFilledOnes() {
        val result = calculator.calculateCustom(listOf(BedSize(2, 3), BedSize(4, 0), BedSize(5, 5)))
        assertEquals(listOf(6L, 0L, 25L), result.bedTotals)
        assertEquals(2, result.filledBeds)
        assertEquals(31L, result.grandTotal)
    }
}
