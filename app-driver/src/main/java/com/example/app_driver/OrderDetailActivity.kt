package com.example.app_driver

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_driver.adapter.OrderItemAdapter
import com.example.app_driver.models.OrderDetail
import com.example.app_driver.network.DriverApiService
import com.example.app_driver.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OrderDetailActivity : AppCompatActivity() {

    private lateinit var tvOrderId: TextView
    private lateinit var tvDeliveryAddress: TextView
    private lateinit var tvTotalItems: TextView      // <<-- tambahkan
    private lateinit var tvTotalPrice: TextView      // <<-- tambahkan
    private lateinit var recyclerViewItems: RecyclerView
    private lateinit var orderItemAdapter: OrderItemAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_order_detail)

        tvOrderId          = findViewById(R.id.tvOrderId)
        tvDeliveryAddress  = findViewById(R.id.tvDeliveryAddress)
        tvTotalItems       = findViewById(R.id.tvTotalItems)      // <<-- inisialisasi
        tvTotalPrice       = findViewById(R.id.tvTotalPrice)      // <<-- inisialisasi
        recyclerViewItems  = findViewById(R.id.recyclerViewItems)

        recyclerViewItems.layoutManager = LinearLayoutManager(this)
        orderItemAdapter = OrderItemAdapter(emptyList())
        recyclerViewItems.adapter = orderItemAdapter

        val orderId = intent.getIntExtra("order_id", 0)
        if (orderId != 0) {
            fetchOrderDetail(orderId)
        } else {
            Toast.makeText(this, "Order ID tidak valid", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun fetchOrderDetail(orderId: Int) {
        val apiService = RetrofitClient.create(DriverApiService::class.java)
        apiService.getOrderDetail(orderId)
            .enqueue(object : Callback<OrderDetail> {
                override fun onResponse(call: Call<OrderDetail>, response: Response<OrderDetail>) {
                    if (response.isSuccessful) {
                        response.body()?.let { detail ->
                            displayOrderDetail(detail)
                        }
                    } else {
                        Toast.makeText(
                            this@OrderDetailActivity,
                            "Gagal memuat detail order",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                override fun onFailure(call: Call<OrderDetail>, t: Throwable) {
                    Toast.makeText(
                        this@OrderDetailActivity,
                        "Error: ${t.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            })
    }


    private fun displayOrderDetail(detail: OrderDetail) {
        tvOrderId.text         = "Order ID: ${detail.externalId}"
        tvDeliveryAddress.text = "Alamat: ${detail.deliveryAddress}"
        tvTotalItems.text      = "Total Item: ${detail.totalItems}"
        tvTotalPrice.text      = "Total Harga: Rp%,d".format(detail.totalPrice.toLong())

        orderItemAdapter = OrderItemAdapter(detail.orderItems)
        recyclerViewItems.adapter = orderItemAdapter
    }

}
