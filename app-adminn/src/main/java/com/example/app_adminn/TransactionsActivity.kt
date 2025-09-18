package com.example.app_adminn

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.adapter.TransactionAdapter
import com.example.app_adminn.models.Order2
import com.example.app_adminn.network.ApiService
import com.example.app_adminn.network.LaporanStatistics
import com.example.app_adminn.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class TransactionsActivity : AppCompatActivity() {

    // UI Components
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TransactionAdapter
    private lateinit var btnDateFrom: Button
    private lateinit var btnDateTo: Button
    private lateinit var spinnerPaymentStatus: Spinner
    private lateinit var spinnerOrderStatus: Spinner
    private lateinit var spinnerPaymentMethod: Spinner
    private lateinit var btnFilter: Button
    private lateinit var btnClearFilter: Button
    private lateinit var tvTotalTransactions: TextView
    private lateinit var tvTotalAmount: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoData: LinearLayout

    // Data
    private var allOrders = mutableListOf<Order2>()
    private var filteredOrders = mutableListOf<Order2>()
    private lateinit var apiService: ApiService

    // Filter variables
    private var dateFrom: String? = null
    private var dateTo: String? = null
    private var selectedPaymentStatus: String = "Semua"
    private var selectedOrderStatus: String = "Semua"
    private var selectedPaymentMethod: String = "Semua"

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_transactions)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize API service
        apiService = RetrofitClient.instance

        initViews()
        setupSpinners()
        setupRecyclerView()
        setupListeners()
        loadTransactions()
        loadStatistics()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.recyclerViewTransactions)
        btnDateFrom = findViewById(R.id.btnDateFrom)
        btnDateTo = findViewById(R.id.btnDateTo)
        spinnerPaymentStatus = findViewById(R.id.spinnerPaymentStatus)
        spinnerOrderStatus = findViewById(R.id.spinnerOrderStatus)
        spinnerPaymentMethod = findViewById(R.id.spinnerPaymentMethod)
        btnFilter = findViewById(R.id.btnFilter)
        btnClearFilter = findViewById(R.id.btnClearFilter)
        tvTotalTransactions = findViewById(R.id.tvTotalTransactions)
        tvTotalAmount = findViewById(R.id.tvTotalAmount)
        progressBar = findViewById(R.id.progressBar)
        tvNoData = findViewById(R.id.tvNoData)
    }

    private fun setupSpinners() {
        // Payment Status Spinner - matches backend validation
        val paymentStatusOptions = arrayOf("Semua", "pending", "paid", "expired", "failed", "refunded")
        val paymentStatusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, paymentStatusOptions)
        paymentStatusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPaymentStatus.adapter = paymentStatusAdapter

        // Order Status Spinner - matches backend validation
        val orderStatusOptions = arrayOf("Semua", "pending", "processing", "delivering", "completed", "cancelled")
        val orderStatusAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, orderStatusOptions)
        orderStatusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerOrderStatus.adapter = orderStatusAdapter

        // Payment Method Spinner
        val paymentMethodOptions = arrayOf("Semua", "XENDIT", "COD")
        val paymentMethodAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, paymentMethodOptions)
        paymentMethodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPaymentMethod.adapter = paymentMethodAdapter
    }

    private fun setupRecyclerView() {
        adapter = TransactionAdapter(filteredOrders) { order2 ->
            showTransactionDetail(order2)
        }
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupListeners() {

        // Date pickers
        btnDateFrom.setOnClickListener { showDatePickerDialog(true) }
        btnDateTo.setOnClickListener { showDatePickerDialog(false) }

        // Filter buttons
        btnFilter.setOnClickListener { applyFilters() }
        btnClearFilter.setOnClickListener { clearAllFilters() }

        // Spinner listeners
        spinnerPaymentStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedPaymentStatus = parent?.getItemAtPosition(position).toString()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerOrderStatus.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedOrderStatus = parent?.getItemAtPosition(position).toString()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        spinnerPaymentMethod.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedPaymentMethod = parent?.getItemAtPosition(position).toString()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    private fun loadTransactions() {
        showLoading(true)

        // Call the corrected endpoint
        apiService.getAllLaporan().enqueue(object : Callback<List<Order2>> {
            override fun onResponse(call: Call<List<Order2>>, response: Response<List<Order2>>) {
                showLoading(false)
                if (response.isSuccessful) {
                    response.body()?.let { orders ->
                        allOrders.clear()
                        allOrders.addAll(orders)
                        filteredOrders.clear()
                        filteredOrders.addAll(orders)
                        adapter.notifyDataSetChanged()
                        updateSummary()
                        updateUIVisibility()
                    }
                } else {
                    showError("Gagal memuat data laporan: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<Order2>>, t: Throwable) {
                showLoading(false)
                showError("Error: ${t.message}")
            }
        })
    }

    private fun searchTransactions(query: String) {
        showLoading(true)

        apiService.searchLaporan(query).enqueue(object : Callback<List<Order2>> {
            override fun onResponse(call: Call<List<Order2>>, response: Response<List<Order2>>) {
                showLoading(false)
                if (response.isSuccessful) {
                    response.body()?.let { orders ->
                        filteredOrders.clear()
                        filteredOrders.addAll(orders)
                        adapter.notifyDataSetChanged()
                        updateSummary()
                        updateUIVisibility()
                    }
                } else {
                    showError("Gagal mencari data: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<Order2>>, t: Throwable) {
                showLoading(false)
                showError("Error: ${t.message}")
            }
        })
    }

    private fun loadStatistics() {
        apiService.getLaporanStatistics().enqueue(object : Callback<LaporanStatistics> {
            override fun onResponse(call: Call<LaporanStatistics>, response: Response<LaporanStatistics>) {
                if (response.isSuccessful) {
                    response.body()?.let { stats ->
                        // You can display these statistics in your UI
                        // For example, update summary TextViews with stats data
                        updateStatisticsDisplay(stats)
                    }
                }
            }

            override fun onFailure(call: Call<LaporanStatistics>, t: Throwable) {
                // Handle statistics loading failure silently or show a message
            }
        })
    }

    private fun updateStatisticsDisplay(stats: LaporanStatistics) {
        // Update UI with statistics from backend
        tvTotalTransactions.text = "Total Laporan: ${stats.total_laporan}"
        tvTotalAmount.text = "Total Nilai: ${currencyFormat.format(stats.total_amount)}"
    }

    private fun showDatePickerDialog(isFromDate: Boolean) {
        val calendar = Calendar.getInstance()
        val datePickerDialog = DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                val selectedDate = dateFormat.format(calendar.time)
                val displayDate = displayDateFormat.format(calendar.time)

                if (isFromDate) {
                    dateFrom = selectedDate
                    btnDateFrom.text = "Dari: $displayDate"
                } else {
                    dateTo = selectedDate
                    btnDateTo.text = "Sampai: $displayDate"
                }
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
        datePickerDialog.show()
    }

    private fun applyFilters() {
        showLoading(true)

        // Use backend filtering instead of local filtering
        val status = if (selectedOrderStatus == "Semua") null else selectedOrderStatus
        val paymentStatus = if (selectedPaymentStatus == "Semua") null else selectedPaymentStatus

        apiService.getAllLaporan(
            dateFrom = dateFrom,
            dateTo = dateTo,
            status = status,
            paymentStatus = paymentStatus
        ).enqueue(object : Callback<List<Order2>> {
            override fun onResponse(call: Call<List<Order2>>, response: Response<List<Order2>>) {
                showLoading(false)
                if (response.isSuccessful) {
                    response.body()?.let { orders ->
                        // Apply payment method filter locally since backend doesn't have this filter
                        val locallyFiltered = if (selectedPaymentMethod == "Semua") {
                            orders
                        } else {
                            orders.filter { order ->
                                when (selectedPaymentMethod) {
                                    "XENDIT" -> order.payment_method == "XENDIT"
                                    "COD" -> order.payment_method == "COD"
                                    else -> true
                                }
                            }
                        }

                        filteredOrders.clear()
                        filteredOrders.addAll(locallyFiltered)
                        adapter.notifyDataSetChanged()
                        updateSummary()
                        updateUIVisibility()
                    }
                } else {
                    showError("Gagal memfilter data: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<List<Order2>>, t: Throwable) {
                showLoading(false)
                showError("Error: ${t.message}")
            }
        })
    }

    private fun clearAllFilters() {
        dateFrom = null
        dateTo = null
        btnDateFrom.text = "Pilih Tanggal Awal"
        btnDateTo.text = "Pilih Tanggal Akhir"

        spinnerPaymentStatus.setSelection(0)
        spinnerOrderStatus.setSelection(0)
        spinnerPaymentMethod.setSelection(0)

        selectedPaymentStatus = "Semua"
        selectedOrderStatus = "Semua"
        selectedPaymentMethod = "Semua"

        loadTransactions()
    }

    private fun updateSummary() {
        val totalTransactions = filteredOrders.size
        var totalAmount = 0.0

        for (order2 in filteredOrders) {
            try {
                totalAmount += order2.total_amount.toDouble()
            } catch (e: NumberFormatException) {
                // Handle invalid amount format
            }
        }

        tvTotalTransactions.text = "Total Transaksi: $totalTransactions"
        tvTotalAmount.text = "Total Nilai: ${currencyFormat.format(totalAmount)}"
    }

    private fun updateUIVisibility() {
        if (filteredOrders.isEmpty()) {
            recyclerView.visibility = View.GONE
            tvNoData.visibility = View.VISIBLE
        } else {
            recyclerView.visibility = View.VISIBLE
            tvNoData.visibility = View.GONE
        }
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        recyclerView.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun showTransactionDetail(order2: Order2) {
        val detailMessage = buildString {
            append("ID: ${order2.id}\n")
            append("External ID: ${order2.external_id}\n")
            append("Customer: ${order2.user?.name ?: "N/A"}\n")
            append("Email: ${order2.user?.email ?: "N/A"}\n")
            append("Status: ${order2.status}\n")
            append("Payment Status: ${order2.payment_status}\n")
            append("Payment Method: ${order2.payment_method ?: "N/A"}\n")
            append("Total: ${currencyFormat.format(order2.total_amount.toDoubleOrNull() ?: 0.0)}\n")
            append("Paid At: ${order2.paid_at ?: "N/A"}\n")
            append("Created At: ${order2.created_at ?: "N/A"}\n")
            append("Items: ${order2.order_items?.size ?: 0} item(s)")
        }

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Detail Transaksi")
            .setMessage(detailMessage)
            .setPositiveButton("OK", null)
            .show()
    }

    // Function to update order status
    private fun updateOrderStatus(orderId: Long, newStatus: String) {
        val statusUpdate = mapOf("status" to newStatus)

        apiService.updateLaporanStatus(orderId, statusUpdate).enqueue(object : Callback<Order2> {
            override fun onResponse(call: Call<Order2>, response: Response<Order2>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@TransactionsActivity, "Status berhasil diupdate", Toast.LENGTH_SHORT).show()
                    loadTransactions() // Reload data
                } else {
                    showError("Gagal mengupdate status: ${response.code()}")
                }
            }

            override fun onFailure(call: Call<Order2>, t: Throwable) {
                showError("Error: ${t.message}")
            }
        })
    }
}