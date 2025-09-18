package com.example.depoairgas.user.network

import com.example.depoairgas.user.models.ApiResponse
import com.example.depoairgas.user.models.CheckoutRequest
import com.example.depoairgas.user.models.Driver
import com.example.depoairgas.user.models.LoginRequest
import com.example.depoairgas.user.models.LoginResponse
import com.example.depoairgas.user.models.OrderHistoryResponse
import com.example.depoairgas.user.models.PaymentCallback
import com.example.depoairgas.user.models.Product
import com.example.depoairgas.user.models.QRCodeResponse
import com.example.depoairgas.user.models.RegisterRequest
import com.example.depoairgas.user.models.RegisterResponse
import com.example.depoairgas.user.models.UpdateUserLocationRequest
import com.example.depoairgas.user.models.UpdateUserLocationResponse
import com.google.gson.annotations.SerializedName
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface ApiService {
    @POST("login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): Response<RegisterResponse>

    @GET("products")
    suspend fun getProducts(): Response<ApiResponse<List<Product>>>

    @GET("products/{id}")
    suspend fun getProduct(@Path("id") id: Long): Response<ApiResponse<Product>>

        @GET("delivery-sessions")
        suspend fun getDeliverySessions(): Response<List<SesiBaru>>

        @GET("drivers/available")
        suspend fun getAvailableDrivers(): Response<List<Driver>>

    @POST("payment/create")
    suspend fun createQRCode(@Body amount: CheckoutRequest): Response<QRCodeResponse>
    @POST("payment/success")
    suspend fun verifyPaymentSuccess(@Body paymentCallback: PaymentCallback): Response<Any>

    @POST("payment/failed")
    suspend fun verifyPaymentFailed(@Body paymentCallback: PaymentCallback): Response<Any>
    @GET("orders/history")
    suspend fun getOrderHistory(): Response<OrderHistoryResponse>
    @POST("logout")
    suspend fun logout(): Response<ApiResponse<Nothing>>
    @GET("sesi/pagi")
    suspend fun getSesiPagi(): Response<SesiResponse>

    @GET("sesi/sore")
    suspend fun getSesiSore(): Response<SesiResponse>
    @POST("update-location")
    suspend fun updateUserLocation(
        @Body request: UpdateUserLocationRequest
    ): Response<UpdateUserLocationResponse>

}
data class SesiEntry(
    val id: Int,
    val sesi: String,
    val daerah: String?,
    @SerializedName("driver_id")
    val driverId: Long
)

data class SesiBaru(
    val id: Int,
    val sesi: String,
    val daerah: String?
)
data class SesiResponse(
    val success: Boolean,
    val data: List<SesiEntry>
)


