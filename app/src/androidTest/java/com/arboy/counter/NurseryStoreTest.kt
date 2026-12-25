package com.arboy.counter

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.arboy.counter.NurseryStore.SaveResult
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NurseryStoreTest {

    /** In memory, so the data of the installed app is not touched. */
    private val store = NurseryStore(InstrumentationRegistry.getInstrumentation().targetContext, null)

    @After
    fun close() = store.close()

    @Test
    fun savesAndUpdatesAnArea() {
        val area = addArea("Blok A", BedGroup(10, 20, 3), BedGroup(5, 8, 1))
        assertEquals(640L, area.initialStock)
        assertEquals(SaveResult.SAVED, store.save(area.copy(name = "Blok B", groups = listOf(BedGroup(1, 2, 3)))))
        assertEquals(listOf("Blok B" to 6L), store.areas().map { it.name to it.initialStock })
    }

    @Test
    fun refusesANameThatIsTaken() {
        addArea("Blok A", BedGroup(1, 1, 1))
        assertEquals(SaveResult.NAME_TAKEN, store.save(Area(0, "blok a", "", "", listOf(BedGroup(1, 1, 1)))))
        assertEquals(1, store.areas().size)
    }

    @Test
    fun neverLetsStockGoBelowZero() {
        val area = addArea("Blok A", BedGroup(10, 10, 1))
        assertEquals(SaveResult.SAVED, store.save(movement(area, MovementType.IN, 50)))
        assertEquals(SaveResult.NOT_ENOUGH_STOCK, store.save(movement(area, MovementType.OUT, 151)))
        assertEquals(SaveResult.SAVED, store.save(movement(area, MovementType.OUT, 150)))
        assertEquals(0L, store.report().total.remaining)

        val incoming = store.movements().first { it.type == MovementType.IN }
        assertEquals(SaveResult.NOT_ENOUGH_STOCK, store.deleteMovement(incoming.id))
        assertEquals(SaveResult.NOT_ENOUGH_STOCK, store.save(incoming.copy(quantity = 49)))
        assertEquals(SaveResult.NOT_ENOUGH_STOCK, store.save(area.copy(groups = listOf(BedGroup(9, 10, 1)))))
        assertEquals(2, store.movements().size)
    }

    @Test
    fun deletingAnAreaDeletesItsMovements() {
        val area = addArea("Blok A", BedGroup(10, 10, 1))
        store.save(movement(area, MovementType.DEAD, 5))
        store.deleteArea(area.id)
        assertTrue(store.areas().isEmpty())
        assertTrue(store.movements().isEmpty())
    }

    private fun addArea(name: String, vararg groups: BedGroup): Area {
        assertEquals(SaveResult.SAVED, store.save(Area(0, name, "Sengon", "", groups.toList())))
        return store.areas().first { it.name == name }
    }

    private fun movement(area: Area, type: MovementType, quantity: Long) =
        Movement(0, area.id, type, quantity, "2026-12-25", "", "")
}
