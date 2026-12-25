package com.arboy.counter

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Keeps areas and movements in a database on the device. */
class NurseryStore internal constructor(context: Context, name: String?) : SQLiteOpenHelper(context, name, null, 1) {

    enum class SaveResult { SAVED, NAME_TAKEN, NOT_ENOUGH_STOCK }

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE areas (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "species TEXT NOT NULL, note TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE bed_groups (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "area_id INTEGER NOT NULL REFERENCES areas(id) ON DELETE CASCADE, " +
                "bed_rows INTEGER NOT NULL, bed_columns INTEGER NOT NULL, beds INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE movements (id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "area_id INTEGER NOT NULL REFERENCES areas(id) ON DELETE CASCADE, " +
                "type TEXT NOT NULL, quantity INTEGER NOT NULL, date TEXT NOT NULL, " +
                "party TEXT NOT NULL, note TEXT NOT NULL)"
        )
        db.execSQL("CREATE INDEX bed_groups_area ON bed_groups(area_id)")
        db.execSQL("CREATE INDEX movements_area ON movements(area_id)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun report() = NurseryReport(areas(), movements())

    fun areas(): List<Area> {
        val groups = readableDatabase
            .rawQuery("SELECT area_id, bed_rows, bed_columns, beds FROM bed_groups ORDER BY id", null)
            .map { it.getLong(0) to BedGroup(it.getInt(1), it.getInt(2), it.getInt(3)) }
            .groupBy({ it.first }, { it.second })
        return readableDatabase
            .rawQuery("SELECT id, name, species, note FROM areas ORDER BY name COLLATE NOCASE", null)
            .map { Area(it.getLong(0), it.getString(1), it.getString(2), it.getString(3), groups[it.getLong(0)].orEmpty()) }
    }

    /** Newest first. */
    fun movements(): List<Movement> = readableDatabase
        .rawQuery("SELECT id, area_id, type, quantity, date, party, note FROM movements ORDER BY date DESC, id DESC", null)
        .map {
            Movement(
                it.getLong(0), it.getLong(1), MovementType.fromCode(it.getString(2)),
                it.getLong(3), it.getString(4), it.getString(5), it.getString(6)
            )
        }

    /** Adds the area, or replaces it when its id is not 0. */
    fun save(area: Area): SaveResult = inTransaction { db ->
        if (areas().any { it.id != area.id && it.name.equals(area.name, ignoreCase = true) }) {
            return@inTransaction SaveResult.NAME_TAKEN
        }
        if (area.id != 0L && !isValid(area.initialStock, movements().filter { it.areaId == area.id })) {
            return@inTransaction SaveResult.NOT_ENOUGH_STOCK
        }
        val values = ContentValues().apply {
            put("name", area.name)
            put("species", area.species)
            put("note", area.note)
        }
        val id = if (area.id == 0L) {
            db.insertOrThrow("areas", null, values)
        } else {
            db.update("areas", values, "id = ?", arrayOf(area.id.toString()))
            db.delete("bed_groups", "area_id = ?", arrayOf(area.id.toString()))
            area.id
        }
        area.groups.forEach { group ->
            db.insertOrThrow("bed_groups", null, ContentValues().apply {
                put("area_id", id)
                put("bed_rows", group.rows)
                put("bed_columns", group.columns)
                put("beds", group.beds)
            })
        }
        SaveResult.SAVED
    }

    /** Also deletes the movements of the area. */
    fun deleteArea(id: Long) {
        writableDatabase.delete("areas", "id = ?", arrayOf(id.toString()))
    }

    /** Adds the movement, or replaces it when its id is not 0. */
    fun save(movement: Movement): SaveResult = inTransaction { db ->
        val others = movements().filter { it.id != movement.id }
        if (!hasStock(others + movement)) return@inTransaction SaveResult.NOT_ENOUGH_STOCK
        val values = ContentValues().apply {
            put("area_id", movement.areaId)
            put("type", movement.type.code)
            put("quantity", movement.quantity)
            put("date", movement.date)
            put("party", movement.party)
            put("note", movement.note)
        }
        if (movement.id == 0L) {
            db.insertOrThrow("movements", null, values)
        } else {
            db.update("movements", values, "id = ?", arrayOf(movement.id.toString()))
        }
        SaveResult.SAVED
    }

    /** Refuses to delete incoming seedlings that have already left again. */
    fun deleteMovement(id: Long): SaveResult = inTransaction { db ->
        if (!hasStock(movements().filter { it.id != id })) return@inTransaction SaveResult.NOT_ENOUGH_STOCK
        db.delete("movements", "id = ?", arrayOf(id.toString()))
        SaveResult.SAVED
    }

    private fun hasStock(movements: List<Movement>) =
        NurseryReport(areas(), movements).perArea.all { it.stock.remaining >= 0 }

    private fun isValid(initial: Long, movements: List<Movement>) = Stock.of(initial, movements).remaining >= 0

    private fun <T> inTransaction(block: (SQLiteDatabase) -> T): T {
        val db = writableDatabase
        db.beginTransaction()
        try {
            return block(db).also { db.setTransactionSuccessful() }
        } finally {
            db.endTransaction()
        }
    }

    private fun <T> Cursor.map(read: (Cursor) -> T): List<T> = use { cursor ->
        val items = ArrayList<T>(cursor.count)
        while (cursor.moveToNext()) items.add(read(cursor))
        items
    }

    companion object {
        @Volatile
        private var instance: NurseryStore? = null

        fun get(context: Context): NurseryStore = instance ?: synchronized(this) {
            instance ?: NurseryStore(context.applicationContext, "nursery.db").also { instance = it }
        }
    }
}
