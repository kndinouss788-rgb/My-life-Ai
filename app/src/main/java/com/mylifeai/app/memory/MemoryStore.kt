package com.mylifeai.app.memory

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class MemoryNote(val id: Long, val text: String, val createdAt: Long)

class MemoryStore(context: Context) : SQLiteOpenHelper(context, "mylife_memory.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE memories (id INTEGER PRIMARY KEY AUTOINCREMENT, note TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun add(note: String) {
        val clean = note.trim()
        if (clean.isEmpty()) return
        val values = ContentValues().apply {
            put("note", clean)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("memories", null, values)
    }

    fun all(): List<MemoryNote> {
        val result = mutableListOf<MemoryNote>()
        readableDatabase.query("memories", arrayOf("id", "note", "created_at"), null, null, null, null, "created_at DESC").use { cursor ->
            while (cursor.moveToNext()) result += MemoryNote(cursor.getLong(0), cursor.getString(1), cursor.getLong(2))
        }
        return result
    }

    fun delete(id: Long) {
        writableDatabase.delete("memories", "id = ?", arrayOf(id.toString()))
    }
}
