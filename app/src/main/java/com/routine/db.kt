package com.routine

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.preference.PreferenceManager
import org.json.JSONObject
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

data class notes (val id: Int, val time: String, var title: String, var note: String)

class db(context: Context, val pref: SharedPreferences): SQLiteOpenHelper(context, "routines.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL("CREATE TABLE routine (id INTEGER PRIMARY KEY, time TEXT, note_complete TEXT, iv TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {}



    fun add (id: Int, time: String, json: String, iv: String) {
        val db = this.writableDatabase

        db.execSQL("INSERT INTO routine (id, time, note_complete, iv) VALUES (?, ?, ?, ?)", arrayOf(id, time, json, iv))

    }

    fun edit (id: Int, json: String, iv: String) {
        val db = this.writableDatabase

        db.execSQL("UPDATE routine SET note_complete = ?, iv = ? WHERE id = ? ", arrayOf(json, iv, id))

    }

    fun delete (note_data: notes) {
        val db = this.writableDatabase

        db.execSQL("DELETE FROM routine WHERE id = ?", arrayOf(note_data.id))
        notes_list = notes_list.minus(note_data)

    }

    fun select (): Boolean {
        val db = this.readableDatabase
        val query = db.rawQuery("SELECT * FROM routine", null, null)

        fun add () {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

            val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, ks.getKey(pref.getString("key_u", ""), null), GCMParameterSpec(128, Base64.getDecoder().decode(query.getString(3))))
            }

            val json = JSONObject(String(c.doFinal(Base64.getDecoder().decode(query.getString(2)))))

            notes_list = notes_list.plus(notes(query.getInt(0), query.getString(1), json.getString("title"), json.getString("note")))
        }

        if (query.moveToFirst()) {
            add()
            while (query.moveToNext()) {
                add()
            }
            return  true
        } else {
            return false
        }
    }


    companion object {
        var notes_list = listOf<notes>()
    }

}