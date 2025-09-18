package com.example.depoairgas.user

import android.R
import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.depoairgas.databinding.ActivityOrderHistoryBinding
import com.example.depoairgas.user.adapter.OrderHistoryAdapter
import com.example.depoairgas.user.models.Order
import com.example.depoairgas.user.models.OrderHistoryResponse
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class OrderHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityOrderHistoryBinding
    private lateinit var adapter: OrderHistoryAdapter
    private var selectedStatus: String? = null
    private val statuses = listOf("All", "pending", "processing", "completed", "cancelled", "delivering")

    private var allOrders = listOf<Order>()
    private var startDate: Date? = null
    private var endDate: Date? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOrderHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        adapter = OrderHistoryAdapter()
        binding.recyclerOrders.layoutManager = LinearLayoutManager(this)
        binding.recyclerOrders.adapter = adapter

        // Setup filter tanggal
        binding.btnStartDate.setOnClickListener { showDatePicker(true) }
        binding.btnEndDate.setOnClickListener { showDatePicker(false) }
        binding.btnFilter.setOnClickListener { applyFilters() }

        val statusAdapter = ArrayAdapter(this,
            R.layout.simple_spinner_item,
            statuses
        ).apply {
            setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }
        binding.spinnerPaymentStatus.adapter = statusAdapter
        binding.spinnerPaymentStatus.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedStatus = statuses[position].takeIf { it != "All" }
                    applyFilters()
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {
                    selectedStatus = null
                    applyFilters()
                }
            }

        loadOrderHistory()
    }

    private fun applyFilters() {
        // Validasi tanggal
        if (startDate != null && endDate != null && startDate!!.after(endDate)) {
            Toast.makeText(this, "Tanggal mulai harus sebelum tanggal akhir", Toast.LENGTH_SHORT).show()
            return
        }

        val filtered = allOrders.filter { order ->
            // Filter berdasarkan tanggal
            val dateMatch = filterByDate(order)

            // Filter berdasarkan status (bukan payment status)
            val statusMatch = selectedStatus?.let {
                order.status.equals(it, ignoreCase = true)
            } ?: true

            dateMatch && statusMatch
        }

        adapter.submitList(filtered)

        if (filtered.isEmpty()) {
            val message = when {
                startDate != null && endDate != null && selectedStatus != null ->
                    "Tidak ada data dengan status '$selectedStatus' pada rentang tanggal yang dipilih"
                startDate != null && endDate != null ->
                    "Tidak ada data pada rentang tanggal yang dipilih"
                selectedStatus != null ->
                    "Tidak ada data dengan status '$selectedStatus'"
                else -> "Riwayat Pesanan"
            }
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun filterByDate(order: Order): Boolean {
        // Jika tidak ada filter tanggal, return true
        if (startDate == null || endDate == null) return true

        return try {
            // Parse tanggal dari createdAt (ambil bagian tanggal saja)
            val dateStr = order.createdAt.substring(0, 10) // YYYY-MM-DD
            val orderDate = dateFormat.parse(dateStr)

            if (orderDate != null) {
                // Normalkan tanggal untuk perbandingan (set waktu ke 00:00:00)
                val orderCalendar = Calendar.getInstance().apply {
                    time = orderDate
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val startCalendar = Calendar.getInstance().apply {
                    time = startDate!!
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }

                val endCalendar = Calendar.getInstance().apply {
                    time = endDate!!
                    set(Calendar.HOUR_OF_DAY, 23)
                    set(Calendar.MINUTE, 59)
                    set(Calendar.SECOND, 59)
                    set(Calendar.MILLISECOND, 999)
                }

                val normalizedOrderDate = orderCalendar.time
                val normalizedStartDate = startCalendar.time
                val normalizedEndDate = endCalendar.time

                // Periksa apakah tanggal order berada dalam rentang
                !normalizedOrderDate.before(normalizedStartDate) &&
                        !normalizedOrderDate.after(normalizedEndDate)
            } else {
                false
            }
        } catch (e: Exception) {
            Log.e("OrderHistoryActivity", "Error parsing date: ${order.createdAt}", e)
            false
        }
    }

    private fun showDatePicker(isStart: Boolean) {
        val calendar = Calendar.getInstance()

        // Set default tanggal jika sudah ada yang dipilih
        if (isStart && startDate != null) {
            calendar.time = startDate!!
        } else if (!isStart && endDate != null) {
            calendar.time = endDate!!
        }

        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth, 0, 0, 0)
                calendar.set(Calendar.MILLISECOND, 0)

                if (isStart) {
                    startDate = calendar.time
                    binding.btnStartDate.text = "Dari: ${dateFormat.format(startDate!!)}"
                } else {
                    endDate = calendar.time
                    binding.btnEndDate.text = "Sampai: ${dateFormat.format(endDate!!)}"
                }

                // Auto apply filter jika kedua tanggal sudah dipilih
                if (startDate != null && endDate != null) {
                    applyFilters()
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun loadOrderHistory() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.getOrderHistory()
                if (response.isSuccessful) {
                    val ordersResponse: OrderHistoryResponse? = response.body()
                    withContext(Dispatchers.Main) {
                        ordersResponse?.orders?.let { orders ->
                            allOrders = orders
                            adapter.submitList(allOrders)
                        } ?: run {
                            Toast.makeText(this@OrderHistoryActivity, "Tidak ada data order", Toast.LENGTH_SHORT).show()
                        }
                    }
                } else {
                    withContext(Dispatchers.Main) {
                        Toast.makeText(this@OrderHistoryActivity, "Error: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@OrderHistoryActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    Log.e("OrderHistoryActivity", "Exception: ", e)
                }
            }
        }
    }
}