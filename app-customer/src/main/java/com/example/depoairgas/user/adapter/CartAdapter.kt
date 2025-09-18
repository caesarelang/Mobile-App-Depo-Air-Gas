package com.example.depoairgas.user.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.depoairgas.databinding.ItemCartBinding
import com.example.depoairgas.user.models.CartItem
import com.example.depoairgas.user.models.Product

// CartAdapter.kt
class CartAdapter(
    private val cartItems: List<CartItem>,
    private val onUpdateQuantity: (Product, Int) -> Unit,
    private val onRemoveItem: (Product) -> Unit
) : RecyclerView.Adapter<CartAdapter.CartViewHolder>() {

    class CartViewHolder(val binding: ItemCartBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CartViewHolder {
        val binding = ItemCartBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CartViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CartViewHolder, position: Int) {
        val cartItem = cartItems[position]
        val product = cartItem.product

        holder.binding.apply {
            // Set product details
            textProductName.text = product.name
            textProductPrice.text = "Rp ${product.price}"
            textSubtotal.text = "Subtotal: Rp ${product.price * cartItem.quantity}"

            // Load product image using Glide
            Glide.with(holder.itemView.context)
                .load(product.image)
                .into(imageProduct)

            // Set current quantity
            editTextQuantity.setText(cartItem.quantity.toString())

            // Handle quantity changes
            buttonDecrease.setOnClickListener {
                if (cartItem.quantity > 1) {
                    val newQuantity = cartItem.quantity - 1
                    onUpdateQuantity(product, newQuantity)
                    editTextQuantity.setText(newQuantity.toString())
                    textSubtotal.text = "Subtotal: Rp ${product.price * newQuantity}"
                }
            }

            buttonIncrease.setOnClickListener {
                val newQuantity = cartItem.quantity + 1
                onUpdateQuantity(product, newQuantity)
                editTextQuantity.setText(newQuantity.toString())
                textSubtotal.text = "Subtotal: Rp ${product.price * newQuantity}"
            }

            // Handle manual quantity input
            editTextQuantity.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_DONE) {
                    val newQuantity = editTextQuantity.text.toString().toIntOrNull() ?: 1
                    if (newQuantity > 0) {
                        onUpdateQuantity(product, newQuantity)
                        textSubtotal.text = "Subtotal: Rp ${product.price * newQuantity}"
                    } else {
                        editTextQuantity.setText(cartItem.quantity.toString())
                    }
                    true
                } else {
                    false
                }
            }

            // Handle remove item
            buttonRemove.setOnClickListener {
                onRemoveItem(product)
            }
        }
    }

    override fun getItemCount() = cartItems.size
}