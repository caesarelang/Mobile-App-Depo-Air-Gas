package com.example.depoairgas.user.models

// RegisterState.kt
sealed class RegisterState {
    object Loading : RegisterState()
    data class Success(val data: RegisterResponse) : RegisterState()
    data class Error(val message: String) : RegisterState()
}
// ApiResponse.kt
data class ApiResponse<T>(
    val success: Boolean,
    val message: String,
    val data: T
)
// Models.kt
data class Product(
    val id: Long,
    val name: String,
    val description: String,
    val price: Double,
    val image: String?,
    val stock: Int
)
data class CartItem(
    val product: Product,
    var quantity: Int = 1
)

data class OrderProduct(
    val product_id: Long,
    val quantity: Int
)
