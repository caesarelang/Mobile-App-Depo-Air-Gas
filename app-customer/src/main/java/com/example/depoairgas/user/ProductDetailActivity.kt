package com.example.depoairgas.user

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.example.depoairgas.R
import com.example.depoairgas.databinding.ActivityProductDetailBinding
import com.example.depoairgas.user.models.Product
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProductDetailActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProductDetailBinding
    private var currentProduct: Product? = null
    private var quantity: Int = 1

    companion object {
        private const val EXTRA_PRODUCT_ID = "extra_product_id"
        private const val IMAGE_BASE_URL = "http://192.168.1.103:8000/api" // tanpa path api

        fun newIntent(context: Context, product: Product): Intent {
            return Intent(context, ProductDetailActivity::class.java).apply {
                putExtra(EXTRA_PRODUCT_ID, product.id)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProductDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        loadProductDetail()
        setupQuantityControls()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
    }

    private fun loadProductDetail() {
        val productId = intent.getLongExtra(EXTRA_PRODUCT_ID, -1L)
        if (productId == -1L) {
            Toast.makeText(this, "Invalid product", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.getProduct(productId)
                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        response.body()?.data?.let { product ->
                            currentProduct = product
                            displayProductDetails(product)
                        }
                    } else {
                        Toast.makeText(
                            this@ProductDetailActivity,
                            "Failed to load product details",
                            Toast.LENGTH_SHORT
                        ).show()
                        finish()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@ProductDetailActivity,
                        "Error: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                }
            }
        }
    }

    private fun displayProductDetails(product: Product) {
        binding.apply {
            toolbarLayout.title = product.name

            // Build full image URL
            val imageUrl = product.image?.let {
                if (it.startsWith("http")) it else IMAGE_BASE_URL + it
            } ?: ""

            Glide.with(this@ProductDetailActivity)
                .load(imageUrl)
                .placeholder(R.drawable.default_picture)
                .error(R.drawable.default_picture)
                .into(imageProduct)

            textPrice.text = "Rp ${product.price}"
            textDescription.text = product.description

            // Cek stok
            if (product.stock <= 0) {
                textSoldOutDetail.isVisible = true
                textSoldOutDetail.text = "Stok Habis"
                buttonAddToCart.isEnabled = false
                buttonIncrease.isEnabled = false
                buttonDecrease.isEnabled = false
            } else {
                textSoldOutDetail.isVisible = false
                buttonAddToCart.isEnabled = true
                buttonIncrease.isEnabled = true
                buttonDecrease.isEnabled = true
            }

            quantity = 1
            updateQuantityDisplay()
        }
    }

    private fun setupQuantityControls() {
        binding.apply {
            buttonDecrease.setOnClickListener {
                if (quantity > 1) {
                    quantity--
                    updateQuantityDisplay()
                }
            }

            buttonIncrease.setOnClickListener {
                currentProduct?.let { product ->
                    if (quantity < product.stock) {
                        quantity++
                        updateQuantityDisplay()
                    } else {
                        Toast.makeText(
                            this@ProductDetailActivity,
                            "Maksimal stok ${product.stock}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }

            buttonAddToCart.setOnClickListener {
                currentProduct?.let { product ->
                    if (product.stock > 0) {
                        repeat(quantity) { CartManager.addItem(product) }
                        Toast.makeText(
                            this@ProductDetailActivity,
                            "${product.name} ($quantity) ditambahkan ke keranjang",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    finish()
                }
            }
        }
    }

    private fun updateQuantityDisplay() {
        binding.textQuantity.text = quantity.toString()
        currentProduct?.let { product ->
            val total = product.price * quantity
            binding.textTotalPrice.text = "Total: Rp $total"
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}