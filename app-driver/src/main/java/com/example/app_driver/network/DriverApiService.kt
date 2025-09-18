package com.example.app_driver.network

import com.example.app_driver.models.Driver
import com.example.app_driver.models.DriverLoginResponse
import com.example.app_driver.models.GenericResponse
import com.example.app_driver.models.Order
import com.example.app_driver.models.OrderDetail
import retrofit2.Call
import retrofit2.http.*

interface DriverApiService {
    @FormUrlEncoded
    @POST("driver/login")
    fun loginDriver(
        @Field("name") name: String,
        @Field("phone") phone: String
    ): Call<DriverLoginResponse>

    @GET("driver/orders")
    fun getDeliveryOrders(
        @Query("driver_id") driverId: Long
    ): Call<List<Order>>

    // Endpoint untuk mendapatkan info driver beserta koordinatnya
    @GET("driver/{driver_id}")
    fun getDriverInfo(
        @Path("driver_id") driverId: Long
    ): Call<Driver>

    @GET("driver/order-detail/{id}")
    fun getOrderDetail(
        @Path("id") orderId: Int
    ): Call<OrderDetail>

    // Endpoint untuk menerima order (set order ke diterima dan driver jadi busy)
    @FormUrlEncoded
    @POST("driver/acceptOrder")
    fun acceptOrder(
        @Field("order_id") orderId: Int,
        @Field("driver_id") driverId: Long
    ): Call<GenericResponse>

    // Endpoint untuk menyelesaikan order
    @FormUrlEncoded
    @POST("driver/completeOrder")
    fun completeOrder(
        @Field("order_id") orderId: Int,
        @Field("driver_id") driverId: Long
    ): Call<GenericResponse>

    // Endpoint untuk update status driver (misalnya: "busy", "available", "offline")
    @FormUrlEncoded
    @POST("driver/updateStatus")
    fun updateDriverStatus(
        @Field("driver_id") driverId: Long,
        @Field("status") status: String
    ): Call<GenericResponse>
}