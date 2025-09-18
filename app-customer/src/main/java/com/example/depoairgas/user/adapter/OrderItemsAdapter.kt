package com.example.depoairgas.user.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.depoairgas.databinding.ItemOrderItemBinding
import com.example.depoairgas.user.models.OrderItem

class OrderItemsAdapter : RecyclerView.Adapter<OrderItemsAdapter.OrderItemViewHolder>() {
    private val items = mutableListOf<OrderItem>()

    inner class OrderItemViewHolder(val binding: ItemOrderItemBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderItemViewHolder {
        val binding = ItemOrderItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderItemViewHolder, position: Int) {
        val item = items[position]
        with(holder.binding) {
            // Jika product tidak null, tampilkan nama produk, jika tidak fallback ke "Produk <productId>"
            textProductName.text = item.product?.name ?: "Produk ${item.productId}"
            textQuantity.text = "Qty: ${item.quantity}"
            textPrice.text = "Rp ${item.price}"
        }
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<OrderItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }
}
