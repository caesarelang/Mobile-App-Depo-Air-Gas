package com.example.app_adminn.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.R
import com.example.app_adminn.models.Order2
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class TransactionAdapter(
    private val orders: List<Order2>,
    private val onItemClick: (Order2) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    inner class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvOrderId: TextView = itemView.findViewById(R.id.tvOrderId)
        val tvExternalId: TextView = itemView.findViewById(R.id.tvExternalId)
        val tvCustomerName: TextView = itemView.findViewById(R.id.tvCustomerName)
        val tvOrderStatus: TextView = itemView.findViewById(R.id.tvOrderStatus)
        val tvPaymentStatus: TextView = itemView.findViewById(R.id.tvPaymentStatus)
        val tvPaymentMethod: TextView = itemView.findViewById(R.id.tvPaymentMethod)
        val tvTotalAmount: TextView = itemView.findViewById(R.id.tvTotalAmount)
        val tvOrderDate: TextView = itemView.findViewById(R.id.tvOrderDate)
        val tvItemCount: TextView = itemView.findViewById(R.id.tvItemCount)

        init {
            itemView.setOnClickListener {
                onItemClick(orders[adapterPosition])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val order = orders[position]

        with(holder) {
            tvOrderId.text = "ID: ${order.id}"
            tvExternalId.text = order.external_id
            tvCustomerName.text = order.user?.name ?: "Guest"

            // Order Status - updated with correct statuses from backend
            tvOrderStatus.text = order.status.uppercase()
            tvOrderStatus.setBackgroundResource(getStatusBackground(order.status))

            // Payment Status - updated with correct statuses from backend
            tvPaymentStatus.text = order.payment_status.uppercase()
            tvPaymentStatus.setBackgroundResource(getPaymentStatusBackground(order.payment_status))

            // Payment Method - use the actual payment_method field from database
            val paymentMethod = order.payment_method ?: "UNKNOWN"
            tvPaymentMethod.text = paymentMethod
            tvPaymentMethod.setBackgroundResource(getPaymentMethodBackground(paymentMethod))

            // Total Amount
            tvTotalAmount.text = try {
                currencyFormat.format(order.total_amount.toDouble())
            } catch (e: NumberFormatException) {
                order.total_amount
            }

            // Order Date - prioritize paid_at, fallback to created_at
            tvOrderDate.text = when {
                !order.paid_at.isNullOrEmpty() -> {
                    runCatching {
                        val date = dateFormat.parse(order.paid_at)
                        displayDateFormat.format(date ?: Date())
                    }.getOrElse {
                        // Try parsing just the date part if full datetime parsing fails
                        try {
                            val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            val date = simpleDateFormat.parse(order.paid_at.substring(0, 10))
                            displayDateFormat.format(date ?: Date())
                        } catch (e: Exception) {
                            order.paid_at
                        }
                    }
                }
                !order.created_at.isNullOrEmpty() -> {
                    runCatching {
                        val date = dateFormat.parse(order.created_at)
                        displayDateFormat.format(date ?: Date())
                    }.getOrElse {
                        try {
                            val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                            val date = simpleDateFormat.parse(order.created_at.substring(0, 10))
                            displayDateFormat.format(date ?: Date())
                        } catch (e: Exception) {
                            order.created_at
                        }
                    }
                }
                else -> "N/A"
            }

            // Item Count
            val count = order.order_items?.size ?: 0
            tvItemCount.text = "$count item"
        }
    }

    override fun getItemCount(): Int = orders.size

    private fun getStatusBackground(status: String): Int = when (status.lowercase()) {
        "pending"     -> R.drawable.bg_status_pending
        "processing"  -> R.drawable.bg_status_processing
        "delivering"  -> R.drawable.bg_status_delivered
        "completed"   -> R.drawable.bg_status_confirmed
        "cancelled"   -> R.drawable.bg_status_cancelled
        else          -> R.drawable.bg_status_default
    }

    private fun getPaymentStatusBackground(status: String): Int = when (status.lowercase()) {
        "paid"     -> R.drawable.bg_payment_paid
        "pending"  -> R.drawable.bg_payment_pending
        "expired"  -> R.drawable.bg_payment_unpaid
        "failed"   -> R.drawable.bg_payment_failed
        "refunded" -> R.drawable.bg_payment_failed
        else       -> R.drawable.bg_payment_default
    }

    private fun getPaymentMethodBackground(method: String): Int = when (method.uppercase()) {
        "XENDIT" -> R.drawable.bg_method_xendit
        "COD"    -> R.drawable.bg_method_cod
        else     -> R.drawable.bg_method_default
    }
}