package com.example.app_adminn.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.RadioButton
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.models.Driver
import com.example.app_adminn.R

class DriverAdapter(
    private val onSelect: (Driver) -> Unit
) : ListAdapter<Driver, DriverAdapter.ViewHolder>(DIFF_CALLBACK) {

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<Driver>() {
            override fun areItemsTheSame(old: Driver, new: Driver) = old.id == new.id
            override fun areContentsTheSame(old: Driver, new: Driver) = old == new
        }
    }

    private var selectedPosition = RecyclerView.NO_POSITION

    inner class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.tvDriverName)
        private val tvPhone: TextView = itemView.findViewById(R.id.tvDriverPhone)
        private val rbSelect: RadioButton = itemView.findViewById(R.id.rbSelect)

        init {
            itemView.setOnClickListener {
                val pos = adapterPosition
                if (pos == RecyclerView.NO_POSITION) return@setOnClickListener
                val previous = selectedPosition
                selectedPosition = pos
                notifyItemChanged(previous)
                notifyItemChanged(selectedPosition)
                val driver = getItem(pos)
                onSelect(driver)
            }
        }

        fun bind(driver: Driver, isSelected: Boolean) {
            tvName.text = driver.name
            tvPhone.text = driver.phone
            rbSelect.isChecked = isSelected
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_driver, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), position == selectedPosition)
    }
}
