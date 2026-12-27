package com.routine.recy_funs

import android.view.View
import android.widget.TextView
import com.google.android.material.imageview.ShapeableImageView
import com.routine.R

class holder_notes(view: View): global_holder(view) {

    val title = view.findViewById<TextView>(R.id.title)
    val date_info = view.findViewById<TextView>(R.id.date_info)

    val delete_but = view.findViewById<ShapeableImageView>(R.id.delete)
    val edit_but = view.findViewById<ShapeableImageView>(R.id.edit)
    val read_but = view.findViewById<ShapeableImageView>(R.id.read)

    override fun bin(data: note_data, update: (note_data) -> Unit, delete: (note_data) -> Unit, read: (note_data) -> Unit) {

        title.text = data.title
        date_info.text = data.time

        delete_but.setOnClickListener {
            delete(data)
        }

        edit_but.setOnClickListener {
            update(data)
        }

        read_but.setOnClickListener {
            read(data)
        }

    }
}