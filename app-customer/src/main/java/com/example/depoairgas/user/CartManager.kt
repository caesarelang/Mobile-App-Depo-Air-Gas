package com.example.depoairgas.user

import com.example.depoairgas.user.models.CartItem
import com.example.depoairgas.user.models.Product

// CartManager.kt
object CartManager {
    // Ubah kembali menjadi properti publik agar kompatibel dengan kode yang ada
    val cartItems = mutableListOf<CartItem>()

    fun addItem(product: Product) {
        val existingItem = cartItems.find { it.product.id == product.id }
        if (existingItem != null) {
            existingItem.quantity++
        } else {
            // Gunakan konstruktor dengan parameter default untuk quantity
            cartItems.add(CartItem(product))
        }
    }

    fun removeItem(product: Product) {
        // Hapus item berdasarkan ID produk
        cartItems.removeAll { it.product.id == product.id }
    }

    fun updateQuantity(product: Product, quantity: Int) {
        val item = cartItems.find { it.product.id == product.id }
        item?.quantity = quantity
    }

    fun clearCart() {
        cartItems.clear()
    }

    fun getTotal(): Double {
        return cartItems.sumOf { it.product.price * it.quantity }
    }
}