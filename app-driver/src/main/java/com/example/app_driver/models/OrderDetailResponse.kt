package com.example.app_driver.models

import java.io.Serializable


import com.google.gson.annotations.SerializedName

data class OrderDetail(
    @SerializedName("external_id")
    val externalId: String,

    @SerializedName("delivery_address")
    val deliveryAddress: String,

    @SerializedName("total_items")
    val totalItems: Int,

    @SerializedName("total_price")
    val totalPrice: Double,

    @SerializedName("order_items")
    val orderItems: List<OrderItem>
) : Serializable

data class OrderItem(
    @SerializedName("id")
    val id: Int,

    @SerializedName("product_name")
    val productName: String,

    @SerializedName("quantity")
    val quantity: Int,

    @SerializedName("unit_price")
    val unitPrice: Double,

    @SerializedName("subtotal")
    val subtotal: Double
) : Serializable



data class GenericResponse(
    val success: Boolean,
    val message: String?
)

data class Product(
    val id: Long,
    val name: String,
    val description: String,
    val price: Double,
    val image: String,
    val stock: Int
) : Serializable

data class DriverLoginResponse(
    val success: Boolean,
    val data: Driver
)

data class Driver(
    val id: Long,
    val name: String,
    val status: String
)

data class Order(
    @SerializedName("id")
    val id: Int,

    @SerializedName("delivery_address")   // mapping JSON "delivery_address" ke properti
    val deliveryAddress: String,

    @SerializedName("status")
    val status: String,

    val distance: Double? = null
) : Serializable {
    companion object {
        const val STATUS_PENDING    = "pending"
        const val STATUS_PROCESSING = "processing"
        const val STATUS_DELIVERING = "delivering"
        const val STATUS_COMPLETED  = "completed"
        const val STATUS_CANCELLED  = "cancelled"
    }
}

