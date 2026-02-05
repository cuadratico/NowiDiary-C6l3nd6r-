package com.routine

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.imageview.ShapeableImageView

class recy_adapter(var list: List<notes>, val update: (notes) -> Unit, val delete: (notes) -> Unit): RecyclerView.Adapter<recy_holder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): recy_holder = recy_holder(LayoutInflater.from(parent.context).inflate(R.layout.note, null))

    override fun onBindViewHolder(holder: recy_holder, position: Int) = holder.update(list[position], update, delete)

    override fun getItemCount(): Int = list.size

    fun update (new_list: List<notes>)  {
        val diff = DiffUtil.calculateDiff(recy_diff(list, new_list))
        diff.dispatchUpdatesTo(this)
        list = new_list
    }
}

class recy_holder (view: View): RecyclerView.ViewHolder(view) {

    val title = view.findViewById<TextView>(R.id.title)
    val read = view.findViewById<TextView>(R.id.read_b)
    val delete_b = view.findViewById<ShapeableImageView>(R.id.delete)
    val date = view.findViewById<TextView>(R.id.date_info)

    fun update (notes_data: notes, update: (notes) -> Unit, delete: (notes) -> Unit) {
        title.text = notes_data.title
        date.text = notes_data.time

        read.setOnClickListener {
            update(notes_data)
        }

        delete_b.setOnClickListener {
            delete(notes_data)
        }

    }

}

class recy_diff (val old_list: List<notes>, val new_list: List<notes>): DiffUtil.Callback() {
    override fun getOldListSize(): Int = old_list.size

    override fun getNewListSize(): Int = new_list.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return old_list[oldItemPosition].time == new_list[newItemPosition].time
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return old_list[oldItemPosition] == new_list[newItemPosition]
    }
}