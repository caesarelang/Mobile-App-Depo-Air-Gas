package com.example.app_adminn

import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.app_adminn.models.Driver
import com.example.app_adminn.models.Order
import com.example.app_adminn.network.ApiResponse
import com.example.app_adminn.network.OrderResponse
import com.example.app_adminn.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class OrderDetailActivity : AppCompatActivity() {

    private lateinit var tvExternalId: TextView
    private lateinit var tvUserName: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var tvPaymentStatus: TextView
    private lateinit var tvOrderItems: TextView
    private lateinit var spinnerStatus: Spinner
    private lateinit var spinnerDriver: Spinner
    private lateinit var btnUpdateStatus: Button
    private lateinit var btnUpdateDriver: Button
    private lateinit var progressBar: ProgressBar

    private var order: Order? = null
    private var driverList: List<Driver> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_detail)

        tvExternalId = findViewById(R.id.tvExternalId)
        tvUserName = findViewById(R.id.tvUserName)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        tvPaymentStatus = findViewById(R.id.tvPaymentStatus)
        tvOrderItems = findViewById(R.id.tvOrderItems)
        spinnerStatus = findViewById(R.id.spinnerStatus)
        spinnerDriver = findViewById(R.id.spinnerDriver)
        btnUpdateStatus = findViewById(R.id.btnUpdateStatus)
        btnUpdateDriver = findViewById(R.id.btnUpdateDriver)
        progressBar = findViewById(R.id.progressBar)

        supportActionBar?.title = "Detail Order"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        order = intent.getSerializableExtra("order") as? Order
        if (order == null) {
            Toast.makeText(this, "Order tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        populateOrderDetails()
        setupStatusSpinner()
        loadDriverList()

        btnUpdateStatus.setOnClickListener {
            updateOrderStatus()
        }

        btnUpdateDriver.setOnClickListener {
            updateOrderDriver()
        }
    }

    private fun populateOrderDetails() {
        order?.let { ord ->
            tvExternalId.text = "Order: ${ord.external_id}"
            tvUserName.text = "User: ${ord.user?.name ?: "Unknown"}"
            tvTotalAmount.text = "Total: ${ord.total_amount}"
            tvPaymentStatus.text = "Payment: ${ord.payment_status}"
            val itemsText = ord.order_items.joinToString("\n") { item ->
                "${item.product.name} - Qty: ${item.quantity}"
            }
            tvOrderItems.text = itemsText
        }
    }

    private fun setupStatusSpinner() {
        val statusOptions = arrayOf("pending", "processing", "delivering", "completed", "cancelled")
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, statusOptions)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerStatus.adapter = adapter

        // Set spinner ke status order saat ini
        val currentStatusIndex = statusOptions.indexOf(order!!.status)
        if (currentStatusIndex >= 0) {
            spinnerStatus.setSelection(currentStatusIndex)
        }
    }

    private fun loadDriverList() {
        progressBar.visibility = View.VISIBLE

        RetrofitClient.instance.listDrivers()
            .enqueue(object : Callback<ApiResponse<List<Driver>>> {
                override fun onResponse(call: Call<ApiResponse<List<Driver>>>, response: Response<ApiResponse<List<Driver>>>) {
                    progressBar.visibility = View.GONE
                    if (response.isSuccessful && response.body()?.success == true) {
                        driverList = response.body()?.data ?: emptyList()
                        setupDriverSpinner()
                    } else {
                        Toast.makeText(this@OrderDetailActivity, "Gagal memuat daftar driver", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse<List<Driver>>>, t: Throwable) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@OrderDetailActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun setupDriverSpinner() {
        val driverNames = driverList.map { "${it.name} (${it.phone})" }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, driverNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerDriver.adapter = adapter

        // Set spinner ke driver saat ini jika ada
        val currentDriverIndex = driverList.indexOfFirst { it.id == order?.driver_id }
        if (currentDriverIndex >= 0) {
            spinnerDriver.setSelection(currentDriverIndex)
        }
    }

    private fun updateOrderStatus() {
        val newStatus = spinnerStatus.selectedItem as String
        progressBar.visibility = View.VISIBLE

        RetrofitClient.instance.updateOrderStatus(order!!.id, newStatus)
            .enqueue(object : Callback<OrderResponse> {
                override fun onResponse(call: Call<OrderResponse>, response: Response<OrderResponse>) {
                    progressBar.visibility = View.GONE
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@OrderDetailActivity, "Status berhasil diupdate", Toast.LENGTH_SHORT).show()
                        order?.status = newStatus
                    } else {
                        Toast.makeText(this@OrderDetailActivity, "Gagal update status", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<OrderResponse>, t: Throwable) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@OrderDetailActivity, "Status berhasil diupdate", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun updateOrderDriver() {
        if (driverList.isEmpty()) {
            Toast.makeText(this, "Daftar driver kosong", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedDriverIndex = spinnerDriver.selectedItemPosition
        val selectedDriver = driverList[selectedDriverIndex]

        progressBar.visibility = View.VISIBLE

        RetrofitClient.instance.updateOrderDriver(order!!.id, selectedDriver.id!!)
            .enqueue(object : Callback<OrderResponse> {
                override fun onResponse(call: Call<OrderResponse>, response: Response<OrderResponse>) {
                    progressBar.visibility = View.GONE
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(this@OrderDetailActivity, "Driver berhasil diupdate", Toast.LENGTH_SHORT).show()
                        // Update driver_id di order lokal
                        order?.let { it.driver_id = selectedDriver.id }
                    } else {
                        Toast.makeText(this@OrderDetailActivity, "Gagal update driver", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<OrderResponse>, t: Throwable) {
                    progressBar.visibility = View.GONE
                    Toast.makeText(this@OrderDetailActivity, "Driver berhasil diupdate", Toast.LENGTH_SHORT).show()
                }
            })
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}