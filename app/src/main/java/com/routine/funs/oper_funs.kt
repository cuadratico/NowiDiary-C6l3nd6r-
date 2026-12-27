package com.routine.funs

import android.content.SharedPreferences
import androidx.fragment.app.FragmentActivity
import com.routine.db_files.db
import com.routine.recy_funs.note_data
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

suspend fun desen_data (context: FragmentActivity, pref: SharedPreferences, db: db,  complet: () -> Unit, no_complet: () -> Unit): List<note_data> =
    if (pref.getBoolean("empty_storage", false)) {
        withContext(Dispatchers.Main) {
            complet()
        }

        var list_test = listOf<note_data>()
        for ((id, metadata, data) in db.select()) {
            val json_metadata = JSONObject(metadata)

            if ( !resi_graph(context, {
                val c = cip_no_cip(pref.getString("k_u", "").toString(), json_metadata.getString("iv"))
                val data_decr = JSONObject(String(c.doFinal(json_metadata.getString("data").toByteArray())))

                list_test = list_test.plus(note_data(id, data_decr.getString("time"), data_decr.getString("title"), data))
            }) ) {
                list_test = emptyList()
               break
            }
        }
        list_test
    } else {
        withContext(Dispatchers.Main) {
            no_complet()
        }
        emptyList()
    }