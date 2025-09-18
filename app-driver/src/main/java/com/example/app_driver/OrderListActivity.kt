package com.example.app_driver

import android.content.SharedPreferences
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_driver.adapter.OrderAdapter
import com.example.app_driver.models.GenericResponse
import com.example.app_driver.models.Order
import com.example.app_driver.network.DriverApiService
import com.example.app_driver.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.math.*

class OrderListActivity : AppCompatActivity(), OrderAdapter.OrderItemListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var orderAdapter: OrderAdapter
    private val orderList: MutableList<Order> = mutableListOf()
    private val originalList = mutableListOf<Order>()
    private val filteredList = mutableListOf<Order>()
    private val PREFS_NAME = "DriverPrefs"
    private val KEY_DRIVER_ID = "driverId"
    private lateinit var spinnerStatus: Spinner

    // Koordinat toko (ganti sesuai lokasi toko Anda)
    private val STORE_LATITUDE = -8.0895972
    private val STORE_LONGITUDE = 112.2701102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_list)
        spinnerStatus   = findViewById(R.id.spinnerStatusFilter)
        recyclerView    = findViewById(R.id.recyclerViewOrders)
        recyclerView = findViewById(R.id.recyclerViewOrders)
        recyclerView.layoutManager = LinearLayoutManager(this)
        orderAdapter = OrderAdapter(orderList, this)
        recyclerView.adapter = orderAdapter
        recyclerView.layoutManager = LinearLayoutManager(this)
        orderAdapter = OrderAdapter(filteredList, this)
        recyclerView.adapter = orderAdapter

        setupSpinner()
        fetchDriverOrders()
    }
    private fun setupSpinner() {
        spinnerStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>, view: View?, pos: Int, id: Long
            ) {
                val choice = parent.getItemAtPosition(pos) as String
                applyFilter(choice)
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }
    }
    private fun fetchDriverOrders() {
        val sharedPref: SharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val driverId = sharedPref.getLong(KEY_DRIVER_ID, 0L)
        if (driverId == 0L) return

        val apiService = RetrofitClient.create(DriverApiService::class.java)
        apiService.getDeliveryOrders(driverId)   // ← cukup satu panggilan
            .enqueue(object : Callback<List<Order>> {
                override fun onResponse(call: Call<List<Order>>, response: Response<List<Order>>) {
                    if (!response.isSuccessful) {
                        Toast.makeText(this@OrderListActivity,
                            "Gagal memuat orders", Toast.LENGTH_SHORT).show()
                        return
                    }
                    response.body()?.let { orders ->
                        // hitung jarak & sort
                        originalList.clear()
                        originalList.addAll(orders.map { order ->
                            val dist = parseCoordinates(order.deliveryAddress)
                                ?.let { calculateDistance(
                                    STORE_LATITUDE, STORE_LONGITUDE, it.first, it.second
                                ) } ?: Double.MAX_VALUE
                            order.copy(distance = dist)
                        }.sortedBy { it.distance })

                        // apply current filter (default = "All")
                        val current = spinnerStatus.selectedItem as String
                        applyFilter(current)
                    }
                }

                override fun onFailure(call: Call<List<Order>>, t: Throwable) {
                    Toast.makeText(this@OrderListActivity,
                        "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun applyFilter(choice: String) {
        filteredList.clear()
        if (choice == "All") {
            filteredList.addAll(originalList)
        } else {
            // cocokkan lowercase
            val target = choice.lowercase()
            filteredList.addAll(originalList.filter { it.status == target })
        }
        orderAdapter.notifyDataSetChanged()
    }
    /**
     * Parse koordinat dari alamat delivery
     * Mendukung format:
     * - "Lat: <latitude>, Long: <longitude>"
     * - "<latitude>,<longitude>"
     */
    private fun parseCoordinates(address: String): Pair<Double, Double>? {
        return try {
            // Cek format dengan raw string regex
            val latRegex = Regex("Lat:\\s*([+-]?\\d*\\.?\\d+)")
            val longRegex = Regex("Long:\\s*([+-]?\\d*\\.?\\d+)")
            val latMatch = latRegex.find(address)
            val longMatch = longRegex.find(address)

            if (latMatch != null && longMatch != null) {
                val lat = latMatch.groupValues[1].toDouble()
                val lng = longMatch.groupValues[1].toDouble()
                return Pair(lat, lng)
            }
            // Fallback format "lat,lng"
            val parts = address.split(",").map { it.trim() }
            if (parts.size >= 2) {
                val lat = parts[0].toDoubleOrNull()
                val lng = parts[1].toDoubleOrNull()
                if (lat != null && lng != null) return Pair(lat, lng)
            }
            null
        } catch (e: Exception) {
            null
        }
    }

    /** Hitung jarak (km) dengan Haversine */
    private fun calculateDistance(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val earthRadius = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    override fun onAcceptOrder(order: Order) {
        val sharedPref: SharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        val driverId = sharedPref.getLong(KEY_DRIVER_ID, 0L)
        if (driverId == 0L) return

        val apiService = RetrofitClient.create(DriverApiService::class.java)
        apiService.acceptOrder(order.id, driverId)
            .enqueue(object : Callback<GenericResponse> {
                override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@OrderListActivity, "Order diterima", Toast.LENGTH_SHORT).show()
                        Intent(this@OrderListActivity, DriverMapActivity::class.java).apply {
                            putExtra("order_id", order.id)
                            putExtra("order_delivery_address", order.deliveryAddress)
                            startActivity(this)
                        }
                        finish()
                    } else {
                        Toast.makeText(this@OrderListActivity, "Gagal menerima order", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                    Toast.makeText(this@OrderListActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}