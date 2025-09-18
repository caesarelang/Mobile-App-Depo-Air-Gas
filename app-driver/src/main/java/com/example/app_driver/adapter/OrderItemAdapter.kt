package com.example.app_driver.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.app_driver.R
import com.example.app_driver.models.OrderItem
import java.text.DecimalFormat

class OrderItemAdapter(private val items: List<OrderItem>) :
    RecyclerView.Adapter<OrderItemAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvProductName: TextView = view.findViewById(R.id.tvProductName)
        val tvQuantity:    TextView = view.findViewById(R.id.tvQuantity)
        val tvUnitPrice:   TextView = view.findViewById(R.id.tvUnitPrice)
        val tvSubtotal:    TextView = view.findViewById(R.id.tvSubtotal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_order_item, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.tvProductName.text = item.productName
        holder.tvQuantity.text    = "Qty: ${item.quantity}"
        holder.tvUnitPrice.text   = "Harga: Rp%,d".format(item.unitPrice.toLong())
        holder.tvSubtotal.text    = "Subtotal: Rp%,d".format(item.subtotal.toLong())
    }

    override fun getItemCount(): Int = items.size
}

