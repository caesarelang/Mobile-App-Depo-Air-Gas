package com.example.depoairgas.user.adapter

// OrderSummaryAdapter.kt

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.depoairgas.R
import com.example.depoairgas.databinding.ItemOrderSummaryBinding
import com.example.depoairgas.user.models.CartItem
import com.example.depoairgas.user.models.Driver

class OrderSummaryAdapter(
    private val items: List<CartItem>
) : RecyclerView.Adapter<OrderSummaryAdapter.ViewHolder>() {

    inner class ViewHolder(
        private val binding: ItemOrderSummaryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: CartItem) {
            binding.apply {
                textProductName.text = item.product.name
                textQuantity.text = "Jumlah: ${item.quantity}"
                textPrice.text = "Rp ${item.product.price * item.quantity}"
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemOrderSummaryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size
}

