package com.example.depoairgas.user

import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.depoairgas.R
import com.example.depoairgas.databinding.ActivityMainUserBinding
import com.example.depoairgas.user.adapter.ProductAdapter
import com.example.depoairgas.user.models.Product
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

class MainActivityUser : AppCompatActivity() {
    private lateinit var binding: ActivityMainUserBinding
    private lateinit var productAdapter: ProductAdapter
    private val products = mutableListOf<Product>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check user authentication
        if (!checkUserAuth()) {
            startActivity(Intent(this, LoginActivityUser::class.java))
            finish()
            return
        }

        binding = ActivityMainUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupUserInfo() // Tambahkan baris ini
        setupRecyclerView()
        setupCartButton()
        loadProducts()
    }
    private fun setupUserInfo() {
        val sharedPref = getSharedPreferences("MyApp", MODE_PRIVATE)
        val userEmail = sharedPref.getString("user_email", null)

        if (!userEmail.isNullOrEmpty()) {
            // Menampilkan email user yang login
            binding.textUserInfo.text = userEmail
            binding.textUserInfo.isVisible = true
        } else {
            // Jika tidak ada data user, sembunyikan
            binding.textUserInfo.isVisible = false
        }
    }
    private fun checkUserAuth(): Boolean {
        val sharedPref = getSharedPreferences("MyApp", MODE_PRIVATE)
        val token = sharedPref.getString("user_token", null)
        return if (token != null) {
            RetrofitClient.setToken(token)
            true
        } else {
            false
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.title = "Sumber Water"
    }

    private fun setupRecyclerView() {
        productAdapter = ProductAdapter(
            products,
            onProductClick = { product ->
                startActivity(ProductDetailActivity.newIntent(this, product))
            },
            onAddToCart = { product ->
                CartManager.addItem(product)
                Toast.makeText(this, "${product.name} ditambahkan ke keranjang", Toast.LENGTH_SHORT).show()
                updateCartBadge()
            }
        )

        binding.recyclerProducts.apply {
            layoutManager = GridLayoutManager(this@MainActivityUser, 2)
            adapter = productAdapter
            addItemDecoration(GridSpacingItemDecoration(2, 16, true))
        }
    }

    private fun setupCartButton() {
        binding.buttonCart.setOnClickListener {
            startActivity(Intent(this, CartActivity::class.java))
        }
        updateCartBadge()
    }

    private fun loadProducts() {
        binding.progressBar.isVisible = true

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.getProducts()

                withContext(Dispatchers.Main) {
                    binding.progressBar.isVisible = false

                    if (response.isSuccessful) {
                        response.body()?.data?.let { productList ->
                            products.clear()
                            products.addAll(productList)
                            productAdapter.notifyDataSetChanged()

                            // Show/hide empty state
                            binding.layoutEmpty.isVisible = products.isEmpty()
                            binding.recyclerProducts.isVisible = products.isNotEmpty()
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        val errorMessage = try {
                            JSONObject(errorBody ?: "").optString("message", "Unknown error")
                        } catch (e: Exception) {
                            "Gagal memuat produk: ${response.code()}"
                        }

                        if (response.code() == 401) {
                            // Unauthorized - token expired or invalid
                            logout()
                        } else {
                            Toast.makeText(this@MainActivityUser, errorMessage, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.progressBar.isVisible = false
                    Toast.makeText(this@MainActivityUser, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun updateCartBadge() {
        val itemCount = CartManager.cartItems.sumOf { it.quantity }
        binding.textCartCount.text = itemCount.toString()
        binding.textCartCount.isVisible = itemCount > 0
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logout -> {
                logout()
                true
            }
            R.id.action_orders -> {
                startActivity(Intent(this, OrderHistoryActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun logout() {
        // Clear SharedPreferences
        val sharedPref = getSharedPreferences("MyApp", MODE_PRIVATE)
        with(sharedPref.edit()) {
            clear()
            apply()
        }

        // Clear RetrofitClient token
        RetrofitClient.setToken("")

        // Clear cart
        CartManager.clearCart()

        // Navigate to login
        startActivity(Intent(this, LoginActivityUser::class.java))
        finish()
    }

    // Optional: Refresh products when returning to screen
    override fun onResume() {
        super.onResume()
        updateCartBadge()
    }

    // Grid spacing decoration for RecyclerView
    private class GridSpacingItemDecoration(
        private val spanCount: Int,
        private val spacing: Int,
        private val includeEdge: Boolean
    ) : RecyclerView.ItemDecoration() {
        override fun getItemOffsets(
            outRect: Rect,
            view: View,
            parent: RecyclerView,
            state: RecyclerView.State
        ) {
            val position = parent.getChildAdapterPosition(view)
            val column = position % spanCount

            if (includeEdge) {
                outRect.left = spacing - column * spacing / spanCount
                outRect.right = (column + 1) * spacing / spanCount

                if (position < spanCount) {
                    outRect.top = spacing
                }
                outRect.bottom = spacing
            } else {
                outRect.left = column * spacing / spanCount
                outRect.right = spacing - (column + 1) * spacing / spanCount
                if (position >= spanCount) {
                    outRect.top = spacing
                }
            }
        }
    }
}