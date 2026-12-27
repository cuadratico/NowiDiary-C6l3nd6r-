package com.routine

import android.content.SharedPreferences
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.SearchView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.routine.db_files.db
import com.routine.funs.biometric_global
import com.routine.funs.deri_key
import com.routine.funs.desen_data
import com.routine.funs.dialog_auth
import com.routine.funs.dialog_edit_add
import com.routine.funs.esp_global
import com.routine.funs.hash_very
import com.routine.funs.load_dialog
import com.routine.funs.recalculate_h_s
import com.routine.recy_funs.note_data
import com.routine.recy_funs.recy_adapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64



class MainActivity : AppCompatActivity() {
    private lateinit var adapter: recy_adapter

    private lateinit var global_list: List<note_data>

    private lateinit var pref: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val db = db(this)
        pref = esp_global(this, "ap")


        val main = findViewById<ConstraintLayout>(R.id.main)

        val recy = findViewById<RecyclerView>(R.id.recy)

        val search = findViewById<SearchView>(R.id.search)
        val all_empty = findViewById<ConstraintLayout>(R.id.all_empty)

        val add_diary = findViewById<ConstraintLayout>(R.id.add)
        val complete = findViewById<ShapeableImageView>(R.id.complete)

        main.visibility = View.INVISIBLE

        all_empty.setOnClickListener {
            MaterialAlertDialogBuilder(this).apply {
                setTitle("What does this mean?")
                setMessage("This means you have no information in your database")
                setPositiveButton("Ok") {_, _ ->}
            }.show()
        }
        // revisar el filter para encontrar las notas por los metadatos
        search.setOnQueryTextListener(object: SearchView.OnQueryTextListener {
            override fun onQueryTextChange(newText: String?): Boolean {
                return true
            }
            override fun onQueryTextSubmit(query: String?): Boolean = false

        })

        // recy.adapter = adapter (definir el adapter)
        recy.layoutManager = LinearLayoutManager(this@MainActivity).apply {
            stackFromEnd = true
            reverseLayout = true
        }

        // optimizar la autentificacion y generacion de credenciales
        dialog_auth(this) { dialog, input_data ->

            biometric_global(this, {

                val load_instance = load_dialog()
                val load = load_instance.load(this@MainActivity, "Generating credentials")

                lifecycleScope.launch (Dispatchers.Default){

                    try {

                        pref.edit().putString("auth_k_h", Base64.getEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA256").digest(input_data + Base64.getDecoder().decode(pref.getString("auth_k_s", ""))))).commit()

                        if (pref.getBoolean("start", true)) {

                            pref.edit().putString("k_t_s", Base64.getEncoder().withoutPadding().encodeToString(SecureRandom().generateSeed(16))).commit()

                            pref.edit().putString("k_s", Base64.getEncoder().withoutPadding().encodeToString(SecureRandom().generateSeed(16))).commit()

                            pref.edit().putBoolean("start", false).commit()
                        } else {
                            load_instance.update("Authenticating credentials")
                            if (!hash_very(pref.getString("auth_h", "").toString(), listOf(deri_key(pref.getString("auth_k_h", "").toString(), pref.getString("auth_s", "").toString()), ByteArray(0)))) {

                                if (pref.getInt("opor", 10) == 0) {
                                    pref.edit().putBoolean("opor_block", true).commit()
                                    pref.edit().putInt("opor_multi", pref.getInt("opor_multi", 1) + 1).commit()

                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(this@MainActivity, "No attempts", Toast.LENGTH_SHORT).show()
                                        load.dismiss()
                                        finishAffinity()
                                    }
                                }

                                pref.edit().putInt("opor", pref.getInt("opor", 10) - 1).commit()
                                withContext(Dispatchers.Main) {
                                    load.dismiss()
                                    Toast.makeText(this@MainActivity, "opportunities == ${pref.getInt("opor", 10)}", Toast.LENGTH_SHORT).show()
                                }
                                return@launch
                            }
                        }

                        load_instance.update("Renewing credentials")
                        recalculate_h_s(pref, "auth_k_s", "auth_k_h", String(input_data))
                        recalculate_h_s(pref, "auth_s", "auth_h", pref.getString("auth_k_h", "").toString(), true)


                        pref.edit().putString(
                            "k_t_h", Base64.getEncoder().withoutPadding().encodeToString(
                                MessageDigest.getInstance("SHA256").digest(
                                    input_data + Base64.getDecoder()
                                        .decode(pref.getString("k_t_s", ""))
                                )
                            )
                        ).commit()
                        pref.edit().putString(
                            "k_u",
                            Base64.getEncoder().withoutPadding().encodeToString(
                                deri_key(
                                    pref.getString("k_t_h", "").toString(),
                                    pref.getString("k_s", "").toString()
                                )
                            )
                        ).commit()

                        load_instance.update("verifying the existence of your data")
                        global_list = desen_data(this@MainActivity, pref, db, {
                            all_empty.visibility = View.GONE
                        }, {
                            search.visibility = View.GONE
                        })


                        // cargar el adapter cuando lo haya definido
                        withContext(Dispatchers.Main) {
                            dialog.dismiss()
                            main.visibility = View.VISIBLE
                            // adapter.update(global_list)
                        }

                    } catch (e: GeneralSecurityException) {
                        Log.e("error in the auth", e.toString())

                        // funcion de limpieza
                        withContext(Dispatchers.Main) {
                            Toast.makeText(this@MainActivity, "Error authenticating your credentials", Toast.LENGTH_SHORT).show()
                        }
                    } finally {
                        input_data.fill(0)
                        load.dismiss()
                    }

                }

            }, {
                Toast.makeText(this@MainActivity, "Requires authentication", Toast.LENGTH_SHORT).show()
            })

        }


        // continuar con la adicion de entradas (Tu puedes Tirso)
        add_diary.setOnClickListener {
            dialog_edit_add(this, "add info", { title, note, dialog ->
                val load_instance = load_dialog()
                val load = load_instance.load(this, "Encrypting your input")
            })
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    // revisar el onDestroy e incluir todas la configuracion criptografica
    override fun onDestroy() {
        super.onDestroy()
    }
}