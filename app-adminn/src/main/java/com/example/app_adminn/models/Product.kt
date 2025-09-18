package com.example.app_adminn.models

import com.google.gson.annotations.SerializedName
import java.io.Serializable

data class Product(
    val id: Long,
    val name: String,
    val description: String,
    val price: Double,
    val image: String,
    val stock: Int
) : Serializable

data class User(
    val id: Long,
    val name: String,
    val email: String
) : Serializable

data class Driver(
    val id: Long?,
    val name: String?,
    val phone: String?,
    val status: String?,
    val rating: Double?,
    val latitude: Double?,
    val longitude: Double?,
    val village: String?
)

data class OrderItem(
    val id: Long,
    val quantity: Int,
    val price: String,  // Sesuaikan tipe data jika perlu, misalnya Double
    val product: Product
) : Serializable

data class Order(
    val id: Long,
    val external_id: String,
    val user: User?,
    var status: String,          // Ubah dari val ke var
    val payment_status: String,
    val paid_at: String,
    var driver_id: Long,
    val total_amount: String,
    val order_items: List<OrderItem>
) : Serializable

    data class Order2(
val id: Long,
val external_id: String,
val user_id: Long?,
val driver_id: Long?,
val delivery_address: String,
val total_amount: String,
val paid_amount: String?,
val status: String,
val payment_status: String,
val payment_method: String?,
val paid_at: String?,
val created_at: String?,
val updated_at: String?,
val user: User?,
val order_items: List<OrderItem> = emptyList(),
)
data class SalesReportItem(
    val productName: String,
    val quantitySold: Int,
    val unitPrice: Double,
    val totalRevenue: Double
) : Serializable

// SesiEntry.kt
data class SesiEntry(val id: Int, val driver_id: Int, val sesi: String, val driver: Driver, val daerah: String?,
)





