package com.example.depoairgas.user.models

import com.google.gson.annotations.SerializedName

data class UpdateUserLocationRequest(
    val userId: Long,
    val latitude: Double,
    val longitude: Double
)

data class UpdateUserLocationResponse(
    val success: Boolean,
    val message: String
)

data class CheckoutRequest(
    @SerializedName("external_id")
    val externalId: String,
    @SerializedName("amount")
    val amount: Double,
    @SerializedName("payer_email")
    val payerEmail: String,
    @SerializedName("callback_url")
    val callbackUrl: String,
    @SerializedName("description")
    val description: String,
    @SerializedName("order_items")
    val orderItems: List<OrderProduct>,
    @SerializedName("driver_id")
    val driverId: Long,
    @SerializedName("sesi_baru_id")      // ← pastikan ini
    val sesiBaruId: Long,              // ← dan ini
    @SerializedName("delivery_address")
    val deliveryAddress: String,
    @SerializedName("user_id")
    val userId: Long,
    @SerializedName("payment_method")
    val paymentMethod: String
)


data class Driver(
    val id: Long,
    val name: String,
    val rating: Double,
    val latitude: Double,
    val longitude: Double
)


data class OrderItem(
    @SerializedName("product_id")
    val productId: Long,
    val quantity: Int,
    val price: Double,
    @SerializedName("product")
    val product: Product? // Ini akan terisi jika backend mengembalikan data produk
)

data class PaymentCallback(
    @SerializedName("external_id")
    val external_id: String,
    @SerializedName("status")
    val status: String,           // "PAID" atau "FAILED"
    @SerializedName("amount")
    val amount: Double?,          // Bisa digunakan sebagai paid_amount
    @SerializedName("payment_method")
    val payment_method: String,
    @SerializedName("notes")
    val notes: String,            // Contoh: "Pembayaran Order #orderId"
    @SerializedName("payment_url")
    val payment_url: String?,
    @SerializedName("paid_at")
    val paid_at: String,          // Format "yyyy-MM-dd HH:mm:ss"
    @SerializedName("order_items")
    val order_items: List<OrderItem>? = null,
    @SerializedName("user_id")
    val user_id: Long,
    @SerializedName("driver_id")
    val driver_id: Long,
    @SerializedName("sesi_baru_id")
    val sesi_baru_id: Long,
    @SerializedName("delivery_address")
    val delivery_address: String,
    @SerializedName("total_amount")
    val total_amount: Double
)


data class Order(
    val id: Long,
    @SerializedName("external_id")
    val externalId: String,
    @SerializedName("user_id")
    val userId: Long,
    @SerializedName("driver_id")
    val driverId: Long,
    @SerializedName("delivery_address")
    val deliveryAddress: String,
    @SerializedName("total_amount")
    val totalAmount: Double,
    @SerializedName("paid_amount")
    val paidAmount: Double,
    val status: String,
    @SerializedName("payment_status")
    val paymentStatus: String,
    @SerializedName("payment_method")
    val paymentMethod: String,
    val notes: String,
    @SerializedName("created_at")
    val createdAt: String,
    @SerializedName("updated_at")
    val updatedAt: String,
    @SerializedName("order_items")
    val orderItems: List<OrderItem>?,
    @SerializedName("paid_at")
    val paidAt: String,

    )
data class AddressEntry(
    val name: String,
    val lat: Double,
    val lng: Double
)

data class OrderHistoryResponse(
    val orders: List<Order>
)

data class QRCodeResponse(val payment_url: String, val order_id: String)