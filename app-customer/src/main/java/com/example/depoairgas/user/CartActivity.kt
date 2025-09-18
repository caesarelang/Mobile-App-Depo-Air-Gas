package com.example.depoairgas.user

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.depoairgas.R
import com.example.depoairgas.databinding.ActivityCartUserBinding
import com.example.depoairgas.user.adapter.CartAdapter
import com.example.depoairgas.user.models.OrderProduct
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// CartActivity.kt
class CartActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCartUserBinding
    private lateinit var cartAdapter: CartAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCartUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupCheckoutButton()
        updateTotal()
    }

    private fun setupRecyclerView() {
        cartAdapter = CartAdapter(
            CartManager.cartItems,
            onUpdateQuantity = { product, quantity ->
                CartManager.updateQuantity(product, quantity)
                updateTotal()
            },
            onRemoveItem = { product ->
                // Temukan indeks item yang akan dihapus
                val indexToRemove = CartManager.cartItems.indexOfFirst { it.product.id == product.id }

                // Hapus item dari CartManager
                CartManager.removeItem(product)

                // Hapus item dari adapter dan beri tahu perubahan
                if (indexToRemove != -1) {
                    cartAdapter.notifyItemRemoved(indexToRemove)
                }

                // Perbarui total
                updateTotal()

                // Jika keranjang kosong, beri tahu seluruh adapter
                if (CartManager.cartItems.isEmpty()) {
                    cartAdapter.notifyDataSetChanged()
                }
            }
        )

        binding.recyclerCart.apply {
            layoutManager = LinearLayoutManager(this@CartActivity)
            adapter = cartAdapter
        }
    }
    private fun setupCheckoutButton() {
        binding.buttonCheckout.setOnClickListener {
            if (CartManager.cartItems.isEmpty()) {
                Toast.makeText(this, "Keranjang kosong", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Navigasi ke CheckoutActivity
            val intent = Intent(this, CheckoutActivity::class.java)
            startActivity(intent)
        }
    }


    private fun updateTotal() {
        val total = CartManager.getTotal()
        binding.textTotal.text = "Total: Rp $total"
    }
}