package com.example.app_driver.adapter

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.app_driver.OrderDetailActivity
import com.example.app_driver.R
import com.example.app_driver.models.Order
import java.text.DecimalFormat

class OrderAdapter(
    private val orders: List<Order>,
    private val listener: OrderItemListener
) : RecyclerView.Adapter<OrderAdapter.OrderViewHolder>() {

    interface OrderItemListener {
        fun onAcceptOrder(order: Order)
    }

    inner class OrderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvOrderInfo: TextView = itemView.findViewById(R.id.tvOrderInfo)
        val tvDistance: TextView = itemView.findViewById(R.id.tvDistance)
        val btnAccept: Button = itemView.findViewById(R.id.btnAccept)
        val btnDetail: Button = itemView.findViewById(R.id.btnDetail)
        val tvStatusBadge: TextView  = itemView.findViewById(R.id.tvStatusBadge)

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): OrderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order, parent, false)
        return OrderViewHolder(view)
    }

    override fun onBindViewHolder(holder: OrderViewHolder, position: Int) {
        val order = orders[position]

        // Format jarak
        val distanceText = if (order.distance != null && order.distance != Double.MAX_VALUE) {
            val df = DecimalFormat("#.##")
            "${df.format(order.distance)} km"
        } else {
            "Jarak tidak tersedia"
        }

        holder.tvStatusBadge.text = order.status.uppercase()
        val badgeRes = when (order.status) {
            Order.STATUS_PENDING    -> R.drawable.orders_button_background
            Order.STATUS_PROCESSING -> R.drawable.orders_button_background
            Order.STATUS_DELIVERING -> R.drawable.orders_button_background
            Order.STATUS_COMPLETED  -> R.drawable.orders_button_background
            Order.STATUS_CANCELLED  -> R.drawable.orders_button_background
            else                    -> R.drawable.orders_button_background
        }
        holder.tvStatusBadge.setBackgroundResource(badgeRes)

        // Tombol "Terima" hanya untuk order dengan status PROCESSING
        holder.btnAccept.visibility =
            if (order.status == Order.STATUS_PROCESSING) View.VISIBLE else View.GONE

        holder.tvOrderInfo.text = "Order: ${order.id}\nLokasi: ${order.deliveryAddress}"
        holder.tvDistance.text = "Jarak: $distanceText"

        holder.btnAccept.setOnClickListener {
            listener.onAcceptOrder(order)
        }

        holder.btnDetail.setOnClickListener {
            val intent = Intent(holder.itemView.context, OrderDetailActivity::class.java)
            intent.putExtra("order_id", order.id)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = orders.size
}