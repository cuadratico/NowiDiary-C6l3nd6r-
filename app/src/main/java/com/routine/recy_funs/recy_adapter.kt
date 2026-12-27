package com.routine.recy_funs

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.routine.R

data class note_data (val id: Int, val time: String, val title: String, val data: String)
abstract class global_holder(view: View): RecyclerView.ViewHolder(view){
    abstract fun bin (data: note_data, update: (note_data) -> Unit, delete: (note_data) -> Unit, read: (note_data) -> Unit)
}

class recy_adapter(var list: List<note_data>, val update: (note_data) -> Unit, val delete: (note_data) -> Unit, val read: (note_data) -> Unit): RecyclerView.Adapter<holder_notes>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): holder_notes = holder_notes(LayoutInflater.from(parent.context).inflate(R.layout.note, null))

    override fun onBindViewHolder(holder: holder_notes, position: Int) = holder.bin(list[position], update, delete, read)

    override fun getItemCount(): Int = list.size

    fun update (new_list: List<note_data>)  {
        DiffUtil.calculateDiff(recy_diff(list, new_list)).dispatchUpdatesTo(this)
        list = new_list
    }
}

class recy_diff (val old_list: List<note_data>, val new_list: List<note_data>): DiffUtil.Callback() {
    override fun getOldListSize(): Int = old_list.size

    override fun getNewListSize(): Int = new_list.size

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return old_list[oldItemPosition].id == new_list[newItemPosition].id
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        return old_list[oldItemPosition] == new_list[newItemPosition]
    }
}