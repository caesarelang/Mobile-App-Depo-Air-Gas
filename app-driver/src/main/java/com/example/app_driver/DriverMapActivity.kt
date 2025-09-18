package com.example.app_driver

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import android.widget.ToggleButton
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.lifecycle.lifecycleScope
import com.example.app_driver.models.GenericResponse
import com.example.app_driver.models.Driver
import com.example.app_driver.network.DriverApiService
import com.example.app_driver.network.RetrofitClient
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.google.maps.android.PolyUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DriverMapActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    // Lokasi toko (marker tetap)
    private val storeLatLng = LatLng(-8.0895972, 112.2701102)

    // SharedPreferences key untuk driver
    private val PREFS_NAME = "DriverPrefs"
    private val KEY_DRIVER_ID = "driverId"
    private val KEY_DRIVER_NAME = "driverName" // Tambahan untuk nama driver

    // Optional order info (jika order diterima)
    private var orderId: Int = 0
    private var orderDeliveryAddress: String? = null

    // Driver info
    private var driverId: Long = 0L
    private var driverName: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_map)

        val toggleStatus = findViewById<ToggleButton>(R.id.toggleDriverStatus)
        val tvDriverInfo = findViewById<TextView>(R.id.tvDriverInfo)

        val sharedPref: SharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        driverId = sharedPref.getLong(KEY_DRIVER_ID, 0L)
        driverName = sharedPref.getString(KEY_DRIVER_NAME, "") ?: ""

        // Tampilkan informasi driver
        if (driverId != 0L && driverName.isNotEmpty()) {
            tvDriverInfo.text = "Driver: $driverName (ID: $driverId)"
            tvDriverInfo.visibility = View.VISIBLE
        } else {
            // Jika nama tidak tersimpan, ambil dari API
            fetchDriverInfo()
        }

        toggleStatus.isChecked = true
        val mapFragment = supportFragmentManager.findFragmentById(R.id.map_fragment) as SupportMapFragment
        mapFragment.getMapAsync(this)

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        // Tombol Daftar Order
        findViewById<Button>(R.id.btnOrders).setOnClickListener {
            startActivity(Intent(this, OrderListActivity::class.java))
        }

        toggleStatus.setOnCheckedChangeListener { _, isChecked ->
            val newStatus = if (isChecked) "available" else "offline"
            // Update status driver melalui API
            val apiService = RetrofitClient.create(DriverApiService::class.java)
            apiService.updateDriverStatus(driverId, newStatus).enqueue(object : Callback<GenericResponse> {
                override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@DriverMapActivity, "Status diupdate ke $newStatus", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this@DriverMapActivity, "Gagal mengupdate status", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<GenericResponse>, t: Throwable) {
                    Toast.makeText(this@DriverMapActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
        }

        // Tombol Logout
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            val sharedPref: SharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            sharedPref.edit().clear().apply()
            startActivity(Intent(this, DriverLoginActivity::class.java))
            finish()
        }

        // Cek apakah ada extra order dari OrderListActivity
        orderId = intent.getIntExtra("order_id", 0)
        orderDeliveryAddress = intent.getStringExtra("order_delivery_address")

        // Jika order ada, tampilkan tombol "Pesanan Selesai"
        val btnCompleteOrder = findViewById<Button>(R.id.btnCompleteOrder)
        if (orderId != 0 && orderDeliveryAddress != null) {
            btnCompleteOrder.visibility = View.VISIBLE
            btnCompleteOrder.setOnClickListener {
                completeOrder()
            }
        }
    }

    private fun fetchDriverInfo() {
        if (driverId == 0L) return

        val apiService = RetrofitClient.create(DriverApiService::class.java)
        apiService.getDriverInfo(driverId).enqueue(object : Callback<Driver> {
            override fun onResponse(call: Call<Driver>, response: Response<Driver>) {
                if (response.isSuccessful) {
                    response.body()?.let { driver ->
                        driverName = driver.name
                        // Simpan nama driver ke SharedPreferences
                        val sharedPref: SharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                        sharedPref.edit().putString(KEY_DRIVER_NAME, driverName).apply()

                        // Update tampilan
                        findViewById<TextView>(R.id.tvDriverInfo).apply {
                            text = "Driver: $driverName (ID: $driverId)"
                            visibility = View.VISIBLE
                        }
                    }
                } else {
                    Toast.makeText(this@DriverMapActivity, "Gagal mengambil info driver", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<Driver>, t: Throwable) {
                Toast.makeText(this@DriverMapActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // Tambahkan marker untuk toko
        mMap.addMarker(MarkerOptions().position(storeLatLng).title("Toko"))
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(storeLatLng, 12f))

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED ||
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
            return
        }
        mMap.isMyLocationEnabled = true

        fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
            location?.let { loc ->
                val driverLatLng = LatLng(loc.latitude, loc.longitude)
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(driverLatLng, 15f))

                // Jika ada order, parse delivery_address dan tampilkan marker order
                orderDeliveryAddress?.let { rawAddress ->
                    // Misal, rawAddress: "Lat: -7.817440600088446, Long: 111.9883381202817"
                    val cleaned = rawAddress.replace("Lat:", "", ignoreCase = true)
                        .replace("Long:", "", ignoreCase = true)
                        .trim()
                    val latLngArray = cleaned.split(",")
                    if (latLngArray.size == 2) {
                        val lat = latLngArray[0].trim().toDoubleOrNull()
                        val lng = latLngArray[1].trim().toDoubleOrNull()
                        if (lat != null && lng != null) {
                            val orderLatLng = LatLng(lat, lng)
                            mMap.addMarker(MarkerOptions().position(orderLatLng).title("Order: $orderId"))

                            // Ambil dan gambar rute dari driver -> toko -> order menggunakan OSRM
                            lifecycleScope.launch {
                                try {
                                    val routeJson = getOSRMDirectionsData(driverLatLng, storeLatLng, orderLatLng)
                                    // Parsing response JSON untuk ambil polyline
                                    val jsonObj = JSONObject(routeJson)
                                    val routesArray = jsonObj.getJSONArray("routes")
                                    if (routesArray.length() > 0) {
                                        val routeObj = routesArray.getJSONObject(0)
                                        val encodedPolyline = routeObj.getString("geometry")
                                        // Decode polyline menggunakan PolyUtil dari Maps Utils
                                        val decodedPath = PolyUtil.decode(encodedPolyline)
                                        mMap.addPolyline(PolylineOptions()
                                            .addAll(decodedPath)
                                            .color(Color.BLUE)
                                            .width(10f))
                                    } else {
                                        Toast.makeText(this@DriverMapActivity, "Tidak ada rute", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    Toast.makeText(this@DriverMapActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        } else {
                            Toast.makeText(this, "Gagal parsing koordinat order", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this, "Format delivery_address tidak valid", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    // Fungsi suspend untuk mengambil data rute dari OSRM (driver -> toko -> order)
    private suspend fun getOSRMDirectionsData(
        driver: LatLng,
        store: LatLng,
        order: LatLng
    ): String {
        return withContext(Dispatchers.IO) {
            val baseUrl = "https://router.project-osrm.org/route/v1/driving"
            // Format: lon,lat;lon,lat;lon,lat
            val coordinates = "${driver.longitude},${driver.latitude};" +
                    "${store.longitude},${store.latitude};" +
                    "${order.longitude},${order.latitude}"
            val urlStr = "$baseUrl/$coordinates?overview=full&geometries=polyline"
            val url = URL(urlStr)
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.connect()
                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    throw Exception("HTTP error code: ${connection.responseCode}")
                }
                BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                    val stringBuilder = StringBuilder()
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        stringBuilder.append(line)
                    }
                    stringBuilder.toString()
                }
            } finally {
                connection.disconnect()
            }
        }
    }

    private fun completeOrder() {
        if (driverId == 0L || orderId == 0) return

        val apiService = RetrofitClient.create(DriverApiService::class.java)
        apiService.completeOrder(orderId, driverId).enqueue(object : Callback<GenericResponse> {
            override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                if (response.isSuccessful && response.body()?.success == true) {
                    // Setelah order selesai, update status driver menjadi "available"
                    apiService.updateDriverStatus(driverId, "available").enqueue(object : Callback<GenericResponse> {
                        override fun onResponse(call: Call<GenericResponse>, response: Response<GenericResponse>) {
                            Toast.makeText(this@DriverMapActivity, "Pesanan selesai", Toast.LENGTH_SHORT).show()
                            findViewById<Button>(R.id.btnCompleteOrder).visibility = View.GONE
                        }
                        override fun onFailure(call: Call<GenericResponse>, t: Throwable) {}
                    })
                } else {
                    Toast.makeText(this@DriverMapActivity, "Gagal menyelesaikan order", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<GenericResponse>, t: Throwable) {}
        })
    }
}