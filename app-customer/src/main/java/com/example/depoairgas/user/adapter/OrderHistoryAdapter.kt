package com.example.depoairgas.user.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.depoairgas.databinding.ItemOrderHistoryBinding
import com.example.depoairgas.user.models.Order

class OrderHistoryAdapter : RecyclerView.Adapter<OrderHistoryAdapter.OrderViewHolder>() {
    private val orders = mutableListOf<Order>()

    inner class OrderViewHolder(val binding: ItemOrderHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val binding = ItemOrderHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return OrderViewHolder(binding)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]
        with(holder.binding) {

            textOrderId.text = "Order ID: ${order.externalId}"
            textOrderStatus.text = "Status: ${order.status}"
            textPaymentStatus.text = "Payment: ${order.paymentStatus}"
            textPaymentMethod.text = "Metode: ${order.paymentMethod}"
            textTotal.text = "Total: Rp ${order.totalAmount}"
            textCreatedAt.text = "Dibuat: ${order.createdAt}"

            // Set status ke tracker
            statusTracker.setStatus(order.status)

            // Set warna sesuai status
            val statusColor = when (order.status.lowercase()) {
                "pending" -> android.graphics.Color.parseColor("#FF9800") // orange
                "processing" -> android.graphics.Color.parseColor("#FFD700") // kuning
                "delivering" -> android.graphics.Color.parseColor("#2196F3") // biru
                "completed" -> android.graphics.Color.parseColor("#4CAF50") // hijau
                "canceled" -> android.graphics.Color.RED
                else -> android.graphics.Color.BLACK
            }
            textOrderStatus.setTextColor(statusColor)

            // Tampilkan order items (nested RecyclerView)
            order.orderItems?.let { items ->
                val itemsAdapter = OrderItemsAdapter()
                recyclerOrderItems.layoutManager = LinearLayoutManager(root.context)
                recyclerOrderItems.adapter = itemsAdapter
                itemsAdapter.submitList(items)
            }
        }
    }

    override fun getItemCount(): Int = orders.size

    fun submitList(newOrders: List<Order>) {
        orders.clear()
        orders.addAll(newOrders)
        notifyDataSetChanged()
    }
}