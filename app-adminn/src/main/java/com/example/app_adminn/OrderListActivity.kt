package com.example.app_adminn

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.models.Order
import com.example.app_adminn.network.OrderResponse
import com.example.app_adminn.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

class OrderListActivity : AppCompatActivity() {
    private lateinit var spinnerStatus: Spinner
    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var btnFilter: Button
    private lateinit var recyclerViewOrders: RecyclerView
    private lateinit var orderAdapter: OrderAdapter
    private lateinit var llLoadingState: LinearLayout
    private lateinit var llEmptyState: LinearLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var tvNoOrders: TextView

    private var startDate: Date? = null
    private var endDate: Date? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private var allOrders: List<Order> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_order_list)
        supportActionBar?.title = "Transaksi Penjualan"
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        // init views
        spinnerStatus     = findViewById(R.id.spinnerStatus)
        btnStartDate      = findViewById(R.id.btnStartDate)
        btnEndDate        = findViewById(R.id.btnEndDate)
        btnFilter         = findViewById(R.id.btnFilter)
        recyclerViewOrders= findViewById(R.id.recyclerViewOrders)
        llLoadingState    = findViewById(R.id.llLoadingState)
        llEmptyState      = findViewById(R.id.llEmptyState)
        progressBar       = findViewById(R.id.progressBar)
        tvNoOrders        = findViewById(R.id.tvNoOrders)

        // setup RecyclerView
        orderAdapter = OrderAdapter(arrayListOf()) { order ->
            val intent = Intent(this, OrderDetailActivity::class.java)
            intent.putExtra("order", order)
            startActivity(intent)
        }
        recyclerViewOrders.layoutManager = LinearLayoutManager(this)
        recyclerViewOrders.adapter = orderAdapter

        // date pickers
        btnStartDate.setOnClickListener { showDatePicker(true) }
        btnEndDate.setOnClickListener   { showDatePicker(false) }
        btnFilter.setOnClickListener    { applyFilters() }
    }

    override fun onResume() {
        super.onResume()
        loadOrders()
    }

    private fun showDatePicker(isStart: Boolean) {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                cal.set(year, month, day)

                // Set time untuk filter yang tepat
                if (isStart) {
                    // Untuk start date, set ke awal hari (00:00:00)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    startDate = cal.time
                    btnStartDate.text = "Dari: ${dateFormat.format(cal.time)}"
                } else {
                    // Untuk end date, set ke akhir hari (23:59:59)
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    endDate = cal.time
                    btnEndDate.text = "Sampai: ${dateFormat.format(cal.time)}"
                }
            },
            cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun loadOrders() {
        // show loading
        llLoadingState.visibility = View.VISIBLE
        llEmptyState.visibility   = View.GONE
        recyclerViewOrders.visibility = View.GONE

        RetrofitClient.instance.getOrders().enqueue(object : Callback<OrderResponse> {
            override fun onResponse(call: Call<OrderResponse>, response: Response<OrderResponse>) {
                llLoadingState.visibility = View.GONE
                if (response.isSuccessful) {
                    allOrders = response.body()?.data.orEmpty()
                    applyFilters() // apply default filters
                } else {
                    showEmpty("Gagal memuat order")
                }
            }
            override fun onFailure(call: Call<OrderResponse>, t: Throwable) {
                llLoadingState.visibility = View.GONE
                showEmpty("Error: ${t.message}")
            }
        })
    }

    private fun applyFilters() {
        // Validasi tanggal
        if (startDate != null && endDate != null) {
            // Bandingkan hanya tanggal (bukan waktu) untuk validasi
            val startCal = Calendar.getInstance().apply { time = startDate!! }
            val endCal = Calendar.getInstance().apply { time = endDate!! }

            // Reset ke awal hari untuk perbandingan
            startCal.set(Calendar.HOUR_OF_DAY, 0)
            startCal.set(Calendar.MINUTE, 0)
            startCal.set(Calendar.SECOND, 0)
            startCal.set(Calendar.MILLISECOND, 0)

            endCal.set(Calendar.HOUR_OF_DAY, 0)
            endCal.set(Calendar.MINUTE, 0)
            endCal.set(Calendar.SECOND, 0)
            endCal.set(Calendar.MILLISECOND, 0)

            if (startCal.time.after(endCal.time)) {
                Toast.makeText(this, "Tanggal mulai harus sebelum atau sama dengan tanggal akhir", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // Baca status yang dipilih
        val statusOpt = spinnerStatus.selectedItem as String

        val filtered = allOrders.filter { order ->
            // Filter tanggal - parse paid_at dengan error handling yang lebih baik
            val dateOk = if (startDate == null && endDate == null) {
                true // Jika tidak ada filter tanggal, loloskan semua
            } else {
                try {
                    val paidDate = dateFormat.parse(order.paid_at)
                    if (paidDate != null) {
                        val startOk = startDate?.let { paidDate >= it } ?: true
                        val endOk = endDate?.let { paidDate <= it } ?: true
                        startOk && endOk
                    } else {
                        false // Jika parsing gagal, tidak lolos filter
                    }
                } catch (e: Exception) {
                    false // Jika ada error parsing, tidak lolos filter
                }
            }

            // Filter payment_status
            val statusOk = statusOpt == "All" || order.payment_status.equals(statusOpt, ignoreCase = true)

            dateOk && statusOk
        }

        if (filtered.isEmpty()) {
            showEmpty("Tidak ada transaksi sesuai filter")
        } else {
            llEmptyState.visibility       = View.GONE
            recyclerViewOrders.visibility = View.VISIBLE
            orderAdapter.setOrders(filtered)
        }
    }

    private fun showEmpty(message: String) {
        tvNoOrders.text = message
        llEmptyState.visibility = View.VISIBLE
        recyclerViewOrders.visibility = View.GONE
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}