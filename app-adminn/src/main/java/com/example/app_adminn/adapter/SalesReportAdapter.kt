package com.example.app_adminn.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.R
import com.example.app_adminn.models.SalesReportItem
import java.text.NumberFormat
import java.util.*

class SalesReportAdapter : RecyclerView.Adapter<SalesReportAdapter.SalesReportViewHolder>() {

    private var salesList = listOf<SalesReportItem>()
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

    fun updateData(newSalesList: List<SalesReportItem>) {
        salesList = newSalesList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SalesReportViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_sales_report, parent, false)
        return SalesReportViewHolder(view)
    }

    override fun onBindViewHolder(holder: SalesReportViewHolder, position: Int) {
        holder.bind(salesList[position])
    }

    override fun getItemCount(): Int = salesList.size

    inner class SalesReportViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvProductName: TextView = itemView.findViewById(R.id.tvProductName)
        private val tvQuantitySold: TextView = itemView.findViewById(R.id.tvQuantitySold)
        private val tvUnitPrice: TextView = itemView.findViewById(R.id.tvUnitPrice)
        private val tvTotalRevenue: TextView = itemView.findViewById(R.id.tvTotalRevenue)

        fun bind(item: SalesReportItem) {
            tvProductName.text = item.productName
            tvQuantitySold.text = "Terjual: ${item.quantitySold} unit"
            tvUnitPrice.text = "Harga: ${currencyFormat.format(item.unitPrice)}"
            tvTotalRevenue.text = "Total: ${currencyFormat.format(item.totalRevenue)}"
        }
    }
}