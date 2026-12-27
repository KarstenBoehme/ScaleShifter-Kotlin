package com.scaleshifter.kotlin

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase

class Catalog(private val context: Context) {
    private fun open(name: String): SQLiteDatabase {
        val file = context.getDatabasePath(name)
        if (!file.exists()) {
            file.parentFile?.mkdirs()
            context.assets.open(name).use { input -> file.outputStream().use { input.copyTo(it) } }
        }
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE)
    }

    fun scales(): List<Scale> = open("SQScales.db").use { db ->
        db.rawQuery("SELECT `index`, name, steps FROM scales ORDER BY name", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(Scale(cursor.getInt(0), cursor.getString(1), cursor.getString(2))) }
        }
    }

    fun tunings(): List<Tuning> = open("SQTunings.db").use { db ->
        db.rawQuery("SELECT `index`, description, E1, B, G, D, A, E, locked FROM tunings", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(Tuning(cursor.getLong(0), cursor.getString(1) ?: "", (2..7).map { Note.valueOf(cursor.getString(it)) }, cursor.getInt(8) == 1))
                }
            }.sortedBy { it.display() }
        }
    }

    fun addTuning(tuning: Tuning, description: String): Long = open("SQTunings.db").use { db ->
        val values = ContentValues().apply {
            put("description", description)
            put("locked", 0)
            listOf("E1", "B", "G", "D", "A", "E").forEachIndexed { index, column -> put(column, tuning.notes[index].name) }
        }
        db.insertOrThrow("tunings", null, values)
    }

    fun deleteTuning(tuning: Tuning): Boolean {
        if (tuning.locked) return false
        return open("SQTunings.db").use { it.delete("tunings", "`index` = ? AND locked = 0", arrayOf(tuning.id.toString())) > 0 }
    }
}

