package com.example.app_adminn.network

import com.example.app_adminn.models.Driver
import com.example.app_adminn.models.Order
import com.example.app_adminn.models.Order2
import com.example.app_adminn.models.Product
import com.example.app_adminn.models.SesiEntry
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface ApiService {
    // Get all products (admin route)
    @GET("admin/products")
    fun getAllProducts(): Call<ProductResponse>

    // Get a specific product (admin route)
    @GET("admin/products/{id}")
    fun getProduct(@Path("id") id: Long): Call<ProductDetailResponse>

    // Create a new product with image (admin route)
    @Multipart
    @POST("admin/products")
    fun createProduct(
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("price") price: RequestBody,
        @Part("stock") stock: RequestBody,
        @Part image: MultipartBody.Part
    ): Call<ProductResponse>

    // Add stock (adding amount to existing stock) - FIXED
    @FormUrlEncoded
    @POST("admin/products/{id}/add-stock")
    fun addProductStock(
        @Path("id") id: Long,
        @Field("add_amount") addAmount: Int
    ): Call<StockResponse>

    // Reduce stock (reducing amount from existing stock)
    @FormUrlEncoded
    @POST("admin/products/{id}/reduce-stock")
    fun reduceProductStock(
        @Path("id") id: Long,
        @Field("reduce_amount") reduceAmount: Int
    ): Call<StockResponse>

    // Set stock directly (replace stock with new value)
    @FormUrlEncoded
    @PUT("admin/products/{id}/set-stock")
    fun setProductStock(
        @Path("id") id: Long,
        @Field("stock") stock: Int
    ): Call<StockResponse>

    // Update product with image
    @Multipart
    @POST("admin/products/{id}/update-with-image")
    fun updateProduct(
        @Path("id") id: Long,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("price") price: RequestBody,
        @Part("stock") stock: RequestBody,
        @Part image: MultipartBody.Part
    ): Call<ProductResponse>

    // Update a product without image (admin route)
    @FormUrlEncoded
    @PUT("admin/products/{id}")
    fun updateProductWithoutImage(
        @Path("id") id: Long,
        @Field("name") name: String,
        @Field("description") description: String,
        @Field("price") price: Double,
        @Field("stock") stock: Int
    ): Call<ProductResponse>

    // Delete a product (admin route)
    @DELETE("admin/products/{id}")
    fun deleteProduct(@Path("id") id: Long): Call<MessageResponse>

    // GET all orders (admin route)
    @GET("admin/orders")
    fun getOrders(): Call<OrderResponse>

    // Update status order
    @FormUrlEncoded
    @PUT("admin/orders/{id}/status")
    fun updateOrderStatus(
        @Path("id") id: Long,
        @Field("status") status: String
    ): Call<OrderResponse>

    // Update driver untuk order
    @FormUrlEncoded
    @PUT("admin/orders/{id}/driver")
    fun updateOrderDriver(
        @Path("id") id: Long,
        @Field("driver_id") driverId: Long
    ): Call<OrderResponse>

    @POST("driver/register")
    fun registerDriver(@Body body: Map<String, String>): Call<RegisterResponse>

    @GET("drivers")
    fun listDrivers(): Call<ApiResponse<List<Driver>>>

    @POST("sesi/add")
    fun addToSesi(@Body body: Map<String, String>): Call<ApiResponse<SesiEntry>>

    @GET("sesi/{sesi}")
    fun getBySesi(@Path("sesi") sesi: String): Call<ApiResponse<List<SesiEntry>>>

    @DELETE("sesi/{id}")
    fun deleteFromSesi(@Path("id") id: Long): Call<ApiResponse<Any>>

    @GET("laporan")
    fun getAllLaporan(
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("status") status: String? = null,
        @Query("payment_status") paymentStatus: String? = null
    ): Call<List<Order2>>

    @GET("laporan/{id}")
    fun getLaporanById(@Path("id") id: Long): Call<Order2>

    @PUT("laporan/{id}/status")
    fun updateLaporanStatus(
        @Path("id") id: Long,
        @Body statusUpdate: Map<String, String>
    ): Call<Order2>

    @GET("laporan/search")
    fun searchLaporan(@Query("query") query: String): Call<List<Order2>>

    @GET("laporan/statistik")
    fun getLaporanStatistics(): Call<LaporanStatistics>
}

data class ApiResponse<T>(val success: Boolean, val data: T?, val message: String?)

// Response data classes
data class ProductResponse(
    val success: Boolean,
    val message: String,
    val data: List<Product>
)

// Add the LaporanStatistics data class to match backend response
data class LaporanStatistics(
    val total_laporan: Int,
    val total_amount: Double,
    val paid: Int,
    val unpaid: Int,
    val expired: Int,
    val failed: Int,
    val refunded: Int,
    val delivering: Int,
    val completed: Int,
    val cancelled: Int
)

data class ProductDetailResponse(
    val success: Boolean,
    val message: String,
    val data: Product
)

data class MessageResponse(
    val success: Boolean,
    val message: String,
    val data: Any?
)

data class OrderResponse(
    val success: Boolean,
    val message: String,
    val data: List<Order>
)

data class RegisterRequest(
    val name: String,
    val phone: String,
    val status: String
)

data class RegisterResponse(
    val success: Boolean,
    val data: Driver?,
    val message: String?
)

data class StockResponse(
    val success: Boolean,
    val message: String,
    val data: StockData
)

data class StockData(
    val productId: Long,
    val previousStock: Int,
    val addAmount: Int? = null,
    val reduceAmount: Int? = null,
    val newStock: Int,
    val updated_at: String
)