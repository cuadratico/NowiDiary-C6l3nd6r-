package com.routine.funs

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.widget.ProgressBar
import android.widget.TextView
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toDrawable
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.FragmentActivity
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.imageview.ShapeableImageView
import com.google.android.material.textfield.TextInputEditText
import com.routine.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.LocalDate

class load_dialog () {
    private lateinit var info: TextView

    fun load (context: Context, info_data: String): Dialog {
        val (dialog, view) = create_dialog(context, R.layout.load)
        dialog.setCancelable(false)

        info = view.findViewById(R.id.info)
        val progress = view.findViewById<ProgressBar>(R.id.indicator_bar)

        info.text = "$info_data..."
        progress.isActivated = true

        return dialog
    }

    suspend fun update (text: String) {
        withContext(Dispatchers.Main) {
            info.text = text
        }
        delay(20)
    }

}



inline fun biometric_global (context: FragmentActivity, noinline auth: () -> Unit, noinline error: () -> Unit) {
    BiometricPrompt(context, ContextCompat.getMainExecutor(context), object : BiometricPrompt.AuthenticationCallback() {

        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            super.onAuthenticationSucceeded(result)
            auth()
        }

        override fun onAuthenticationFailed() {
            super.onAuthenticationFailed()
            error()
        }

    }).authenticate(
        BiometricPrompt.PromptInfo.Builder().apply {
            setTitle("It's you?")
            setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        }.build()
    )
}

fun create_dialog (context: Context, inter: Int, type: Boolean = false): Pair<Dialog, View> {

    val view = LayoutInflater.from(context).inflate(inter, null)
    val dialog =
        if (!type) {
            Dialog(context)
        } else {
            BottomSheetDialog(context)
        }.apply {
            setContentView(view)
            window?.setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
        }

    dialog.show()

    return Pair(dialog, view)
}

// deberia desencriptar la informacion al mostrarla en el dialog (arquitectura de desencriptacion por demanda)
fun read_dialog (context: Context, text: String) {

    val (_, read_view) = create_dialog(context, R.layout.read)

    val note_all = read_view.findViewById<TextView>(R.id.note)

    note_all.text = text

}

// limpiar los EditText
fun dialog_edit_add (context: Context, title_info: String = "", click: (ByteArray, ByteArray, Dialog) -> Unit, note_info: String = "") {

    val (dialog, view) = create_dialog(context, R.layout.add_edit_notes)

    val date = view.findViewById<TextView>(R.id.date)
    val input_title = view.findViewById<TextInputEditText>(R.id.input_title)
    val count = view.findViewById<TextView>(R.id.count)
    val input_note = view.findViewById<TextInputEditText>(R.id.input_note)

    val add_note = view.findViewById<ShapeableImageView>(R.id.multi_bot)
    val read = view.findViewById<ShapeableImageView>(R.id.read)

    date.text = LocalDate.now().toString()
    input_title.setText(title_info)
    input_note.setText(note_info)

    input_title.addTextChangedListener {
        count.text = "${it.toString().length}/20"
    }

    read.setOnClickListener {
        read_dialog(context, input_note.text.toString())
    }

    add_note.setOnClickListener {
        if (input_title.text!!.isEmpty() || input_note.text!!.isEmpty()) {
            return@setOnClickListener
        }
        click(input_title.text.toString().toByteArray(), input_note.text.toString().toByteArray(), dialog)
    }

}

fun dialog_auth (context: Activity, auth: (Dialog, ByteArray) -> Unit) {

    val (dialog, view) = create_dialog(context, R.layout.auth, true)
    dialog.setCancelable(false)

    val input_data = view.findViewById<TextInputEditText>(R.id.input_data)
    val log = view.findViewById<ShapeableImageView>(R.id.login)

    log.setOnClickListener {
        if (input_data.text!!.isEmpty()) {
            return@setOnClickListener
        }
        auth(dialog, input_data.text.toString().toByteArray())
        input_data.text?.clear()
    }
}