package com.example.app_adminn

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.models.Driver
import com.example.app_adminn.models.Order
import com.example.app_adminn.network.ApiResponse
import com.example.app_adminn.network.OrderResponse
import com.example.app_adminn.network.RetrofitClient
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.SimpleDateFormat
import java.util.*

class LaporanDriverActivity : AppCompatActivity() {

    private lateinit var recyclerOrders: RecyclerView
    private lateinit var orderAdapter: OrderAdapter
    private lateinit var btnStartDate: Button
    private lateinit var btnEndDate: Button
    private lateinit var tvTotalItems: TextView
    private lateinit var tvTotalDrivers: TextView
    private lateinit var barChart: BarChart

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private var startDate: String? = null
    private var endDate: String? = null

    private var driversList: List<Driver> = emptyList()
    private var allOrders: List<Order> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_laporan_driver)

        // Inisialisasi view
        recyclerOrders = findViewById(R.id.recyclerOrders)
        btnStartDate = findViewById(R.id.btnStartDate)
        btnEndDate = findViewById(R.id.btnEndDate)
        tvTotalItems = findViewById(R.id.tvTotalItems)
        tvTotalDrivers = findViewById(R.id.tvTotalDrivers)
        barChart = findViewById(R.id.barChart)

        // Setup RecyclerView
        orderAdapter = OrderAdapter(arrayListOf()) { /* Gaperlu */ }
        recyclerOrders.layoutManager = LinearLayoutManager(this)
        recyclerOrders.adapter = orderAdapter

        // Date pickers
        btnStartDate.setOnClickListener { pickDate(true) }
        btnEndDate.setOnClickListener { pickDate(false) }

        // Load data pertama kali
        loadDrivers()
        loadAllOrders()
    }

    private fun pickDate(isStart: Boolean) {
        val cal = Calendar.getInstance()
        DatePickerDialog(this,
            { _, y, m, d ->
                val formatted = String.format("%04d-%02d-%02d", y, m+1, d)
                if (isStart) {
                    startDate = formatted
                    btnStartDate.text = "Dari: $formatted"
                } else {
                    endDate = formatted
                    btnEndDate.text = "Sampai: $formatted"
                }
                // Filter and update chart dengan semua driver
                filterAndUpdateData()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun loadDrivers() {
        RetrofitClient.instance.listDrivers().enqueue(object : Callback<ApiResponse<List<Driver>>> {
            override fun onResponse(
                call: Call<ApiResponse<List<Driver>>>,
                response: Response<ApiResponse<List<Driver>>>
            ) {
                if (response.isSuccessful) {
                    driversList = response.body()?.data.orEmpty()
                    filterAndUpdateData()
                } else {
                    Toast.makeText(this@LaporanDriverActivity,
                        "Gagal memuat driver", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<ApiResponse<List<Driver>>>, t: Throwable) {
                Toast.makeText(this@LaporanDriverActivity,
                    "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun loadAllOrders() {
        RetrofitClient.instance.getOrders().enqueue(object : Callback<OrderResponse> {
            override fun onResponse(call: Call<OrderResponse>, response: Response<OrderResponse>) {
                if (response.isSuccessful) {
                    allOrders = response.body()?.data.orEmpty()
                    filterAndUpdateData()
                } else {
                    Toast.makeText(this@LaporanDriverActivity,
                        "Gagal memuat orders", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<OrderResponse>, t: Throwable) {
                Toast.makeText(this@LaporanDriverActivity,
                    "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filterAndUpdateData() {
        if (allOrders.isEmpty() || driversList.isEmpty()) return

        val filtered = allOrders.filter { order ->
            (startDate?.let { order.paid_at.substring(0,10) >= it } ?: true) &&
                    (endDate?.let { order.paid_at.substring(0,10) <= it } ?: true)
        }

        val totalItems = filtered.sumBy { it.order_items.sumBy { it.quantity } }
        val activeDrivers = filtered.map { it.driver_id }.distinct().size

        orderAdapter.setOrders(filtered)
        tvTotalItems.text = "Total barang: $totalItems"
        tvTotalDrivers.text = "Driver aktif: $activeDrivers dari ${driversList.size}"

        renderChartAllDrivers(filtered)

        if (filtered.isEmpty()) {
            Toast.makeText(this@LaporanDriverActivity,
                "Tidak ada order sesuai filter tanggal", Toast.LENGTH_SHORT).show()
        }
    }

    private fun renderChartAllDrivers(orders: List<Order>) {
        // Group orders by driver
        val driverOrdersMap = mutableMapOf<Long, Int>()

        for (order in orders) {
            val driverId = order.driver_id
            val itemCount = order.order_items.sumBy { it.quantity }
            driverOrdersMap[driverId] = (driverOrdersMap[driverId] ?: 0) + itemCount
        }

        // Siapkan entries & labels untuk chart
        val entries = mutableListOf<BarEntry>()
        val labels = mutableListOf<String>()
        var idx = 0f

        // Sort drivers by total items (descending) untuk tampilan yang lebih baik
        val sortedDrivers = driverOrdersMap.entries.sortedByDescending { it.value }

        sortedDrivers.forEach { (driverId, totalItems) ->
            val driver = driversList.find { it.id == driverId }
            val driverName = driver?.name?.take(10) ?: "Driver $driverId" // Batasi nama untuk chart

            entries.add(BarEntry(idx, totalItems.toFloat()))
            labels.add(driverName)
            idx += 1f
        }

        // Jika tidak ada data, tampilkan chart kosong
        if (entries.isEmpty()) {
            entries.add(BarEntry(0f, 0f))
            labels.add("Tidak ada data")
        }

        val dataSet = BarDataSet(entries, "Total Barang per Driver").apply {
            // Gunakan warna yang berbeda untuk setiap bar
            colors = ColorTemplate.MATERIAL_COLORS.toList()
            valueTextSize = 10f
        }

        barChart.apply {
            data = BarData(dataSet)
            xAxis.apply {
                valueFormatter = IndexAxisValueFormatter(labels)
                granularity = 1f
                labelRotationAngle = -45f
                labelCount = labels.size
            }
            axisLeft.axisMinimum = 0f
            axisRight.isEnabled = false
            description.apply {
                text = "Performa Driver (${if (startDate != null || endDate != null) "Filtered" else "Semua Data"})"
                textSize = 12f
            }
            legend.isEnabled = true
            setFitBars(true)
            animateY(1000)
            invalidate()
        }
    }
}