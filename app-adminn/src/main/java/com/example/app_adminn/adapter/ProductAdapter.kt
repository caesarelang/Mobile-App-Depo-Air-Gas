package com.example.app_adminn.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.app_adminn.R
import com.example.app_adminn.models.Product
import java.text.NumberFormat
import java.util.*

class ProductAdapter(
    private val products: ArrayList<Product>,
    private val listener: OnItemClickListener
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    interface OnItemClickListener {
        fun onItemClick(product: Product)
        fun onDeleteClick(product: Product)
        fun onAddStockClick(product: Product)
    }

    fun setProducts(newProducts: List<Product>) {
        products.clear()
        products.addAll(newProducts)
        notifyDataSetChanged()
    }

    fun getProducts(): ArrayList<Product> = products

    fun updateProductStock(productId: Long, newStock: Int) {
        val index = products.indexOfFirst { it.id == productId }
        if (index != -1) {
            val oldProduct = products[index]
            val updatedProduct = oldProduct.copy(stock = newStock)
            products[index] = updatedProduct
            notifyItemChanged(index)
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_product, parent, false)
        return ProductViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        holder.bind(products[position], listener)
    }

    override fun getItemCount(): Int = products.size

    class ProductViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvName: TextView = itemView.findViewById(R.id.tvProductName)
        private val tvPrice: TextView = itemView.findViewById(R.id.tvProductPrice)
        private val tvStock: TextView = itemView.findViewById(R.id.tvProductStock)
        private val imgProduct: ImageView = itemView.findViewById(R.id.imgProduct)
        private val btnDelete: Button = itemView.findViewById(R.id.btnDelete)
        private val btnAddStock: Button = itemView.findViewById(R.id.btnAddStock)

        fun bind(product: Product, listener: OnItemClickListener) {
            tvName.text = product.name
            val format = NumberFormat.getCurrencyInstance(Locale("in", "ID"))
            tvPrice.text = format.format(product.price ?: 0.0)

            val stock = product.stock ?: 0
            tvStock.text = "Stock: $stock"
            if (stock <= 5) {
                tvStock.setTextColor(itemView.context.getColor(android.R.color.holo_red_dark))
                tvStock.append(" - Segera update stok!")
            } else if (stock < 10) {
                tvStock.setTextColor(itemView.context.getColor(android.R.color.holo_red_dark))
            } else {
                tvStock.setTextColor(itemView.context.getColor(android.R.color.darker_gray))
            }

            Glide.with(itemView.context)
                .load(product.image)
                .placeholder(R.drawable.placeholder_image)
                .error(R.drawable.placeholder_image)
                .into(imgProduct)

            itemView.setOnClickListener { listener.onItemClick(product) }
            btnDelete.setOnClickListener { listener.onDeleteClick(product) }
            btnAddStock.setOnClickListener { listener.onAddStockClick(product) }
        }
    }
}