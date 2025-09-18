package com.example.app_adminn

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.models.Order

class OrderAdapter(
    private var orders: List<Order>,
    private val itemClick: (Order) -> Unit
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    // Daftar warna untuk driver yang berbeda
    private val driverColors = listOf(
        "#E3F2FD", // Light Blue
        "#E8F5E8", // Light Green
        "#FFF3E0", // Light Orange
        "#F3E5F5", // Light Purple
        "#E0F2F1", // Light Teal
        "#FFF8E1", // Light Amber
        "#FCE4EC", // Light Pink
        "#E8EAF6", // Light Indigo
        "#F1F8E9", // Light Light Green
        "#FFF3E0"  // Light Deep Orange
    )

    fun setOrders(newOrders: List<Order>) {
        orders = newOrders
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun getItemCount(): Int = orders.size

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        holder.bind(orders[position])
    }

    private fun getColorForDriver(driverId: Long?): String {
        return if (driverId != null) {
            // Gunakan modulo untuk mendapatkan warna berdasarkan driver ID
            val colorIndex = ((driverId - 1) % driverColors.size).toInt()
            driverColors[colorIndex]
        } else {
            "#F5F5F5" // Abu-abu untuk order tanpa driver
        }
    }

    inner class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvExternalId: TextView = itemView.findViewById(R.id.tvExternalId)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvPaymentStatus: TextView = itemView.findViewById(R.id.tvPaymentStatus)
        private val tvTotalAmount: TextView = itemView.findViewById(R.id.tvTotalAmount)
        private val tvOrderItems: TextView = itemView.findViewById(R.id.tvOrderItems)
        private val tvUserName: TextView = itemView.findViewById(R.id.tvUserName)

        fun bind(order: Order) {
            tvExternalId.text = "Order: ${order.external_id}"
            tvStatus.text = "Status: ${order.status}"
            tvPaymentStatus.text = "Payment: ${order.payment_status}"
            tvTotalAmount.text = "Total: ${order.total_amount}"
            tvUserName.text = "User: ${order.user?.name ?: "Unknown"}"

            val itemsText = order.order_items.joinToString(separator = "\n") { item ->
                "${item.product.name} (Qty: ${item.quantity})"
            }
            tvOrderItems.text = itemsText

            // Set warna background berdasarkan driver
            val backgroundColor = getColorForDriver(order.driver_id)
            itemView.setBackgroundColor(Color.parseColor(backgroundColor))

            itemView.setOnClickListener { itemClick(order) }
        }
    }
}