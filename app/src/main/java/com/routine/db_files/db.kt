package com.routine.db_files

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class extrac_db (val id: Int, val meta_data: String, val data: String)

class db(context: Context): SQLiteOpenHelper(context, "diary_total.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL("CREATE TABLE dairy_tab (time TEXT PRIMARY KEY AUTOINCREMENT, note_meta TEXT, note TEXT)")
    }
    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {}


    fun insert (values: ContentValues) {
        this.writableDatabase.insert("dairy_tab", null, values)
    }

    fun update (id: Int, values: ContentValues) {
        this.writableDatabase.update("dairy_tab", values, "id = ?", arrayOf(id.toString()))
    }

    fun delete (id: Int) {
        this.writableDatabase.delete("dairy_tab", "id = ?", arrayOf(id.toString()))
    }

    fun select (): List<extrac_db> {

        val query = this.readableDatabase.rawQuery("SELECT * FROM routine", null, null)

        var list = listOf<extrac_db>()
        fun add () {
            list = list.plus(extrac_db(query.getInt(0), query.getString(1), query.getString(2)))
        }

        if (query.moveToFirst()) {
            add()
            while (query.moveToNext()) {
                add()
            }
        }

        return list
    }

}