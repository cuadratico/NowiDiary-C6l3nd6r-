package com.routine

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.os.Bundle
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import android.widget.ProgressBar
import android.widget.SearchView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.addTextChangedListener
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import androidx.transition.Visibility
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.progressindicator.CircularProgressIndicator
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.routine.db.Companion.notes_list
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.KeyPair
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator

fun load (context: Context, info_data: String): Dialog {
    val dialog = Dialog(context)
    val view  = LayoutInflater.from(context).inflate(R.layout.load, null)

    val info = view.findViewById<TextView>(R.id.info)
    val progress = view.findViewById<ProgressBar>(R.id.indicator_bar)

    info.text = info_data
    progress.isActivated = true

    dialog.setContentView(view)
    dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
    dialog.setCancelable(false)
    dialog.show()

    return dialog
}

class MainActivity : AppCompatActivity() {
    private lateinit var adapter: recy_adapter
    private lateinit var load: Dialog

    private lateinit var mk: MasterKey
    private lateinit var pref: SharedPreferences

    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val all_empty = findViewById<ConstraintLayout>(R.id.all_empty)

        val search = findViewById<SearchView>(R.id.search)
        val recy = findViewById<RecyclerView>(R.id.recy)
        val add_routine = findViewById<ShapeableImageView>(R.id.add)

        mk = MasterKey.Builder(this)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        pref = EncryptedSharedPreferences.create(this, "ap", mk, EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV, EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM)

        all_empty.visibility = View.INVISIBLE
        val db = db(this, pref)

        fun relative_see () {
            all_empty.visibility = View.INVISIBLE
            search.visibility = View.VISIBLE
        }
        fun see () {
            all_empty.visibility = View.VISIBLE
            search.visibility = View.VISIBLE
        }

        all_empty.setOnClickListener {
            MaterialAlertDialogBuilder(this).apply {
                setTitle("What does this mean?")
                setMessage("This means you have no information in your database")
                setPositiveButton("Ok") {_, _ ->}
            }.show()
        }

        search.setOnQueryTextListener(object: SearchView.OnQueryTextListener {
            override fun onQueryTextChange(newText: String?): Boolean {
                val filter_list = notes_list.filter { it.title.contains(Regex(".*$newText.*"))}
                adapter.update(if (newText!!.isEmpty()) {notes_list} else {filter_list})
                return true
            }

            override fun onQueryTextSubmit(query: String?): Boolean {
                return false
            }

        })

        fun dialog_edit_add (): Pair<Dialog, View> {
            val dialog = Dialog(this)
            val view = LayoutInflater.from(this).inflate(R.layout.add_edit_notes, null)

            dialog.setContentView(view)
            dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            dialog.show()

            return Pair(dialog, view)
        }


        fun encrypt_info (title: String, note: String): Pair<String?, String?> {

            try {
                val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

                val c = Cipher.getInstance("AES/GCM/NoPadding").apply {
                    init(Cipher.ENCRYPT_MODE, ks.getKey(pref.getString("key_u", ""), null))
                }

                val json_objc = JSONObject().apply {
                    put("title", title)
                    put("note", note)
                }

                return Pair(Base64.getEncoder().withoutPadding().encodeToString(c.doFinal(json_objc.toString().toByteArray())), Base64.getEncoder().withoutPadding().encodeToString(c.iv))

            } catch (e: Exception) {

                Log.e("Encryption error", e.toString())
                return Pair(null, null)

            }
        }

        adapter = recy_adapter(notes_list,
            { note_date ->

                val (dialog, view) = dialog_edit_add()

                val date = view.findViewById<TextView>(R.id.date)
                val input_title = view.findViewById<TextInputEditText>(R.id.input_title)
                val count = view.findViewById<TextView>(R.id.count)
                val input_note  = view.findViewById<TextInputEditText>(R.id.input_note)

                val edit_note = view.findViewById<ShapeableImageView>(R.id.multi_bot)
                val read = view.findViewById<ShapeableImageView>(R.id.read)

                fun leng () {
                    count.text = "${input_title.editableText.toString().trim().length}/20"
                }
                leng()

                date.text = note_date.time
                input_title.setText(note_date.title)
                input_note.setText(note_date.note)

                input_title.addTextChangedListener { it ->
                    leng()
                }

                edit_note.setOnClickListener {
                    if (input_note.text!!.isNotEmpty() && input_title.text!!.isNotEmpty()) {

                        lifecycleScope.launch (Dispatchers.IO){
                            val (json, iv) = encrypt_info(input_title.text.toString(), input_note.text.toString())
                            if (json != null && iv != null) {

                                db.edit(note_date.id, json, iv)

                                notes_list = notes_list.map { if (it.id == note_date.id) { it.copy(title = input_title.text.toString(), note = input_note.text.toString()) } else { it } }

                            }

                            withContext(Dispatchers.Main) {
                                adapter.update(notes_list)
                                dialog.dismiss()
                            }
                            cancel()
                        }

                    } else {
                        Toast.makeText(this@MainActivity, "There are empty fields", Toast.LENGTH_SHORT).show()
                    }
                }

                read.setOnClickListener {
                    val read_dialog = Dialog(this@MainActivity)
                    val read_view = LayoutInflater.from(this).inflate(R.layout.read, null)

                    val note_all = read_view.findViewById<TextView>(R.id.note)

                    note_all.text = note_date.note

                    read_dialog.setContentView(read_view)
                    read_dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                    read_dialog.show()
                }


            }, { note_data ->
                MaterialAlertDialogBuilder(this).apply {
                    setTitle("Are you sure you want to delete the note?")
                    setMessage("If you delete the note, you won't be able to recover it")

                    setPositiveButton("I'm sure") {_, _ ->
                        db.delete(note_data)
                        adapter.update(notes_list)
                        if (notes_list.isEmpty()) {
                            search.visibility = View.INVISIBLE
                            all_empty.visibility = View.VISIBLE
                        }
                    }
                }.show()
            })

        recy.adapter = adapter
        recy.layoutManager = LinearLayoutManager(this@MainActivity)


        val login_dialog = BottomSheetDialog(this)
        val view_login = LayoutInflater.from(this).inflate(R.layout.auth, null)

        val info_login = view_login.findViewById<TextView>(R.id.info_login)
        val input_login = view_login.findViewById<TextInputEditText>(R.id.input_pass)
        val progress_login = view_login.findViewById<LinearProgressIndicator>(R.id.progress)
        val login_b = view_login.findViewById<ShapeableImageView>(R.id.login)

        if (!pref.getBoolean("start", false)) {
            info_login.text = "Create your MasterKey"
        }

        input_login.addTextChangedListener {
            entropy(it.toString(), progress_login)
        }

        fun recalculate () {
            pref.edit().putString("salt_u", Base64.getEncoder().withoutPadding().encodeToString(SecureRandom().generateSeed(16))).commit()
            pref.edit().putString("hash_u", Base64.getEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA256").digest(pref.getString("key_u", "")!!.toByteArray() + Base64.getDecoder().decode(pref.getString("salt_u", ""))))).commit()
        }

        fun init () {
            load = load(this@MainActivity, "Extracting information from the database")

            lifecycleScope.launch(Dispatchers.IO) {

                try {
                    if (db.select()) {
                        withContext(Dispatchers.Main) {
                            adapter.update(notes_list)

                        }
                    } else {
                        withContext(Dispatchers.Main) {
                            search.visibility = View.INVISIBLE
                            all_empty.visibility = View.VISIBLE
                            Toast.makeText(this@MainActivity, "There is no information in the database", Toast.LENGTH_SHORT)

                        }
                    }
                } catch (e: Exception) {
                    Log.e("Encryption error", e.toString())

                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@MainActivity, "Error extracting passwords", Toast.LENGTH_SHORT).show()
                        finishAffinity()
                    }

                } finally {
                    withContext(Dispatchers.Main) {
                        load.dismiss()
                    }
                }

                cancel()
            }

        }
        login_b.setOnClickListener {

            val bio = BiometricPrompt(this, ContextCompat.getMainExecutor(this), object: BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)

                    if (!pref.getBoolean("start", false)) {
                        load = load(this@MainActivity, "Creating your cryptographic key")

                        lifecycleScope.launch(Dispatchers.IO) {

                            fun dismiss(text: String) {
                                load.dismiss()
                                login_dialog.dismiss()
                                Toast.makeText(this@MainActivity, text, Toast.LENGTH_SHORT).show()
                            }

                            try {
                                val kg_parameter = KeyGenParameterSpec.Builder(input_login.text.toString(), KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT).apply {
                                    setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                                    setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                                }.build()
                                KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
                                    init(kg_parameter)
                                }.generateKey()

                                pref.edit().putString("key_u", input_login.text.toString()).apply()
                                pref.edit().putBoolean("start", true).commit()
                                recalculate()

                                withContext(Dispatchers.Main) {
                                    dismiss("Your cryptographic key has been successfully created")
                                    see()
                                }
                            } catch (e: Exception) {
                                Log.e("Key creation error", e.toString())

                                val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                                ks.deleteEntry(input_login.text.toString())

                                withContext(Dispatchers.Main) {
                                    dismiss("The creation of the Master Key resulted in an error")
                                    finishAffinity()
                                }

                            } finally {
                                cancel()
                            }

                        }

                    } else {
                        Log.e("New_h", MessageDigest.getInstance("SHA256").digest(input_login.text.toString().toByteArray() + Base64.getDecoder().decode(pref.getString("salt_u", ""))).toString())
                        Log.e("old_h", Base64.getDecoder().decode(pref.getString("hash_u", "")).toString())
                        if (MessageDigest.isEqual(MessageDigest.getInstance("SHA256").digest(input_login.text.toString().toByteArray() + Base64.getDecoder().decode(pref.getString("salt_u", ""))), Base64.getDecoder().decode(pref.getString("hash_u", "")))) {
                            pref.edit().putString("key_u", input_login.text.toString()).commit()
                            recalculate()
                            login_dialog.dismiss()
                            init()
                        } else {
                            input_login.setText("")
                            Toast.makeText(this@MainActivity, "The password is incorrect", Toast.LENGTH_SHORT).show()
                        }
                    }


                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(this@MainActivity, "Authentication error", Toast.LENGTH_SHORT).show()
                }
            })

            if (input_login.text!!.trim().isNotEmpty()) {

                bio.authenticate(BiometricPrompt.PromptInfo.Builder().apply {
                    setTitle("Authenticate yourself")
                    setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
                }.build())

            } else {

                Toast.makeText(this@MainActivity, "The input is empty", Toast.LENGTH_SHORT).show()
            }

        }



        login_dialog.setContentView(view_login)
        login_dialog.setCancelable(false)
        login_dialog.window?.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
        )
        login_dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        login_dialog.show()




        add_routine.setOnClickListener {
            val (dialog, view) = dialog_edit_add()

            val date = view.findViewById<TextView>(R.id.date)
            val input_title = view.findViewById<TextInputEditText>(R.id.input_title)
            val count = view.findViewById<TextView>(R.id.count)
            val input_note  = view.findViewById<TextInputEditText>(R.id.input_note)

            val add_note = view.findViewById<ShapeableImageView>(R.id.multi_bot)
            val read = view.findViewById<ShapeableImageView>(R.id.read)
            read.visibility = View.INVISIBLE

            date.text = LocalDate.now().toString()

            input_title.addTextChangedListener {
                count.text = "${it.toString().length}/20"
            }

            add_note.setOnClickListener {
                if (input_title.text!!.isNotEmpty() && input_note.text!!.isNotEmpty()) {

                    load = load(this, "Adding the note")

                    lifecycleScope.launch (Dispatchers.IO){
                        val (json, iv) = encrypt_info(input_title.text.toString(), input_note.text.toString())

                        if (json != null && iv != null) {
                            val id = if (notes_list.isEmpty()) { 0 } else { notes_list[notes_list.size - 1].id + 1 }

                            db.add(id, date.text.toString(), json, iv)

                            notes_list = notes_list.plus(notes(id, date.text.toString(), input_title.text.toString(), input_note.text.toString()))
                        }

                        withContext(Dispatchers.Main) {
                            load.dismiss()
                            dialog.dismiss()
                            relative_see()
                            adapter.update(notes_list)
                        }
                        cancel()
                    }

                } else {
                    Toast.makeText(this@MainActivity, "There are empty fields", Toast.LENGTH_SHORT).show()
                }
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        pref.edit().putString("key_u", "").commit()
    }
}