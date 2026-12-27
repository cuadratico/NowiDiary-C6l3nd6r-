package com.routine

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.drawable.shapes.Shape
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.CalendarView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.security.crypto.MasterKey
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.imageview.ShapeableImageView
import com.routine.funs.biometric_global
import com.routine.funs.create_dialog
import com.routine.funs.esp_global
import com.routine.funs.hash_very
import com.routine.funs.recalculate_h_s
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.security.MessageDigest
import java.util.Base64
import kotlin.time.Duration.Companion.milliseconds


class HoneyPotActivity : AppCompatActivity() {

    private lateinit var pref: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_honey_pot)

        pref = esp_global(this, "pre_auth")
        val pref_session = esp_global(this, "ap")

        val calendar = findViewById<CalendarView>(R.id.calendar_honey)
        val expre = findViewById<TextView>(R.id.expre_honey)

        val auth = findViewById<ShapeableImageView>(R.id.auth)

        val remain = listOf(
            "Quarterly budget review with Finance",
            "Dentist appointment - Annual cleaning",
            "Renew SSL certificates and digital signatures",
            "Call hosting provider regarding server latency",
            "Q3 project status sync",
            "Buy birthday gift for Sarah",
            "Audit database access permissions",
            "Submit tax documents to accountant",
            "Weekly dev team standup",
            "Pay electricity and fiber internet bills",
            "Rotate corporate account passwords",
            "Car inspection - North Station",
            "Prepare slide deck for executive board",
            "Pick up package at local locker",
            "Verify cloud backup integrity",
            "Lunch with prospective clients - Downtown Bistro",
            "Sign Non-Disclosure Agreement (NDA)",
            "Booster shot at clinic",
            "Cancel trial subscription before renewal",
            "Monthly local server backup"
        )

        if (pref_session.getBoolean("opor_block", false)) {
            val (dialog_block, view_block) = create_dialog(this, R.layout.block)
            val opor_expre = view_block.findViewById<TextView>(R.id.opor_expre)

            lifecycleScope.launch (Dispatchers.IO){
                for (seconds in (pref.getInt("opor_multi", 1) * 60).downTo(0)) {
                    withContext(Dispatchers.Main) {
                        opor_expre.text = seconds.toString()
                    }
                    delay(1000.milliseconds)
                }

                pref.edit().putBoolean("opor_block", false).commit()
                pref.edit().putInt("opor", 10).commit()
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@HoneyPotActivity, "Time-out ended", Toast.LENGTH_SHORT).show()
                    dialog_block.dismiss()
                    finishAffinity()
                }
            }
        } else {
            expre.text = remain.random()
        }

        if (pref_session.getBoolean("start", true)) {
            MaterialAlertDialogBuilder(this).apply {
                setTitle("Where is NowiDiary?")
                setMessage("This section serves as a deterrent interface for NowiDiary. To proceed, you must create a numeric password where the sum of its digits is greater than 31 (you can reset your password by tapping a number twice).")
                setPositiveButton("Ok") {_, _ ->}
            }.show()
        } else {
            auth.visibility = View.GONE
        }

        var count_touch = 0
        calendar.setOnDateChangeListener(object: CalendarView.OnDateChangeListener {
            override fun onSelectedDayChange(p0: CalendarView, year: Int, month: Int, day: Int) {
                count_touch ++

                pref.edit().putInt("count_cal", pref.getInt("count_cal", 0) + day).commit()
                if (pref.getInt("count_cal", 0) != 0 && !pref_session.getBoolean("start", true) && hash_very(pref.getString("mk_hp_h", "").toString(), listOf(pref.getInt("count_cal", 0).toString().toByteArray(), pref.getString("mk_hp_s", "")!!.toByteArray()))) {

                    biometric_global(this@HoneyPotActivity, {
                        recalculate_h_s(pref, "mk_hp_s", "mk_hp_h", pref.getInt("count_cal", 0).toString())

                        startActivity(Intent(this@HoneyPotActivity, MainActivity::class.java))
                        finish()

                    }, {
                        pref.edit().clear().commit()
                    })

                }

                lifecycleScope.launch(Dispatchers.IO) {
                    delay(200)

                    if (count_touch == 2) {
                        pref.edit().remove("count_cal").commit()
                    }
                    count_touch = 0

                    withContext(Dispatchers.Main) {
                        expre.text = remain.random() + " / ${pref.getInt("count_cal", 0)}"
                    }
                }

                expre.text = remain.random() + " / ${pref.getInt("count_cal", 0)}"
            }

        })


        auth.setOnClickListener {
            if (pref_session.getBoolean("start", true)) {

                MaterialAlertDialogBuilder(this@HoneyPotActivity).apply {
                    setTitle("Do you want to set this value as the HoneyPot password?")
                    setPositiveButton("Create Honeypot") {_, _ ->
                        biometric_global(this@HoneyPotActivity, {
                            recalculate_h_s(pref, "mk_hp_s", "mk_hp_h", pref.getInt("count_cal", 0).toString())

                            startActivity(Intent(this@HoneyPotActivity, MainActivity::class.java))
                            finish()

                        }, {})

                    }
                    setNegativeButton("Not yet") {_, _ ->}
                }.show()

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
        pref.edit().remove("count_cal").commit()
    }
}