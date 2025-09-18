package com.example.depoairgas.user.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.depoairgas.R
import com.example.depoairgas.databinding.ItemProductBinding
import com.example.depoairgas.user.models.Product

class ProductAdapter(
    private val products: List<Product>,
    private val onProductClick: (Product) -> Unit,
    private val onAddToCart: (Product) -> Unit
) : RecyclerView.Adapter<ProductAdapter.ProductViewHolder>() {

    inner class ProductViewHolder(val binding: ItemProductBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductViewHolder {
        val binding = ItemProductBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ProductViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductViewHolder, position: Int) {
        val product = products[position]
        val binding = holder.binding

        // Load image
        Glide.with(binding.root)
            .load(product.image ?: "")
            .placeholder(R.drawable.default_picture)
            .error(R.drawable.default_picture)
            .into(binding.imageProduct)

        // Product name & price
        binding.textProductName.text = product.name
        binding.textProductPrice.text = "Rp ${product.price}"

        // Stock handling
        if (product.stock ?: 0 > 0) {
            binding.buttonAddToCart.visibility = View.VISIBLE
            binding.textSoldOut.visibility = View.GONE
            binding.buttonAddToCart.isEnabled = true
            binding.buttonAddToCart.setOnClickListener { onAddToCart(product) }
        } else {
            binding.buttonAddToCart.visibility = View.GONE
            binding.textSoldOut.visibility = View.VISIBLE
        }

        // Product click
        binding.root.setOnClickListener { onProductClick(product) }
    }

    override fun getItemCount(): Int = products.size
}
