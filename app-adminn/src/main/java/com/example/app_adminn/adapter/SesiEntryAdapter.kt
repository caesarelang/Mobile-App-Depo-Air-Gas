package com.example.app_adminn.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.R
import com.example.app_adminn.models.SesiEntry

class SesiEntryAdapter(
    private val onDelete: (Long) -> Unit
) : ListAdapter<SesiEntry, SesiEntryAdapter.VH>(object : DiffUtil.ItemCallback<SesiEntry>() {
    override fun areItemsTheSame(old: SesiEntry, new: SesiEntry) = old.id == new.id
    override fun areContentsTheSame(old: SesiEntry, new: SesiEntry) = old == new
}) {
    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        private val tvName: TextView = view.findViewById(R.id.tvDriverName)
        private val tvDaerah: TextView = view.findViewById(R.id.tvDaerah)
        private val btnDelete: Button = view.findViewById(R.id.btnDelete)
        fun bind(item: SesiEntry) {
            tvName.text = item.driver.name
            tvDaerah.text = item.daerah ?: "-"
            btnDelete.setOnClickListener { onDelete(item.id.toLong()) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = VH(
        LayoutInflater.from(parent.context).inflate(R.layout.item_sesi_entry, parent, false)
    )

    override fun onBindViewHolder(holder: VH, position: Int) = holder.bind(getItem(position))

}