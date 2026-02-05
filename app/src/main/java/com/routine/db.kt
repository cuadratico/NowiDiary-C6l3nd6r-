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

data class notes (val time: String, var title: String, var note: String)

class db(context: Context, val pref: SharedPreferences): SQLiteOpenHelper(context, "routines.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL("CREATE TABLE routine (time TEXT PRIMARY KEY, note_complete TEXT, iv TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {}



    fun add (time: String, json: String, iv: String) {
        val db = this.writableDatabase

        db.execSQL("INSERT INTO routine (time, note_complete, iv) VALUES (?, ?, ?)", arrayOf(time, json, iv))

    }

    fun edit (time: String, json: String, iv: String) {
        val db = this.writableDatabase

        db.execSQL("UPDATE routine SET note_complete = ?, iv = ? WHERE time = ? ", arrayOf(json, iv, time))

    }

    fun delete (note_data: notes) {
        val db = this.writableDatabase

        db.execSQL("DELETE FROM routine WHERE time = ?", arrayOf(note_data.time))
        notes_list = notes_list.minus(note_data)

    }

    fun select (): Boolean {
        val db = this.readableDatabase
        val query = db.rawQuery("SELECT * FROM routine", null, null)

        fun add () {
            val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

            val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, ks.getKey(pref.getString("key_u", ""), null), GCMParameterSpec(128, Base64.getDecoder().decode(query.getString(2))))
            }

            val json = JSONObject(String(c.doFinal(Base64.getDecoder().decode(query.getString(1)))))

            notes_list = notes_list.plus(notes(query.getString(0), json.getString("title"), json.getString("note")))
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