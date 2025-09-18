package com.example.app_adminn

import android.graphics.Color
import android.widget.LinearLayout
import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.app_adminn.adapter.SalesReportAdapter
import com.example.app_adminn.models.Order2
import com.example.app_adminn.models.OrderItem
import com.example.app_adminn.models.SalesReportItem
import com.example.app_adminn.network.RetrofitClient
import com.example.app_adminn.network.ApiService
import com.github.mikephil.charting.charts.LineChart
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.components.YAxis
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.github.mikephil.charting.utils.ColorTemplate
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

class LaporanPenjualanActivity : AppCompatActivity() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: SalesReportAdapter
    private lateinit var progressBar: ProgressBar
    private lateinit var tvTotalSales: TextView
    private lateinit var tvTotalItems: TextView
    private lateinit var btnDateFrom: Button
    private lateinit var btnDateTo: Button
    private lateinit var btnFilter: Button
    private lateinit var btnReset: Button
    private lateinit var layoutNoData: LinearLayout
    private lateinit var lineChart: LineChart
    private lateinit var chartCardView: androidx.cardview.widget.CardView
    private var dateFrom: String? = null
    private var dateTo: String? = null
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    private val displayDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    private val currencyFormat = NumberFormat.getCurrencyInstance(Locale("id", "ID"))

    private val apiService: ApiService by lazy {
        RetrofitClient.instance
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_laporan_penjualan)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        initViews()
        setupRecyclerView()
        setupLineChart()
        setupClickListeners()
        loadSalesReport()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.rvSalesReport)
        progressBar = findViewById(R.id.progressBar)
        tvTotalSales = findViewById(R.id.tvTotalSales)
        tvTotalItems = findViewById(R.id.tvTotalItems)
        btnDateFrom = findViewById(R.id.btnDateFrom)
        btnDateTo = findViewById(R.id.btnDateTo)
        btnFilter = findViewById(R.id.btnFilter)
        btnReset = findViewById(R.id.btnReset)
        layoutNoData = findViewById(R.id.tvNoData)
        lineChart = findViewById(R.id.lineChart)
        chartCardView = findViewById(R.id.chartCardView)

        // Set toolbar
        supportActionBar?.apply {
            title = "Laporan Penjualan"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupRecyclerView() {
        adapter = SalesReportAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
    }

    private fun setupLineChart() {
        lineChart.apply {
            description.isEnabled = false
            setTouchEnabled(true)
            setDragEnabled(true)
            setScaleEnabled(true)
            setDrawGridBackground(false)
            setPinchZoom(true)

            // X-axis configuration
            xAxis.apply {
                position = XAxis.XAxisPosition.BOTTOM
                setDrawGridLines(false)
                granularity = 1f
                textColor = Color.parseColor("#2E3A59")
                textSize = 12f
                setLabelCount(5, false)
            }

            // Left Y-axis configuration
            axisLeft.apply {
                setDrawGridLines(true)
                gridColor = Color.parseColor("#E0E0E0")
                textColor = Color.parseColor("#2E3A59")
                textSize = 12f
                axisMinimum = 0f
            }

            // Right Y-axis configuration
            axisRight.isEnabled = false

            // Legend configuration
            legend.apply {
                isEnabled = true
                textColor = Color.parseColor("#2E3A59")
                textSize = 12f
                setDrawInside(false)
                yOffset = 10f
            }

            // Animation
            animateX(1000)
        }
    }

    private fun setupClickListeners() {
        btnDateFrom.setOnClickListener {
            showDatePicker { date ->
                dateFrom = dateFormat.format(date)
                btnDateFrom.text = "Dari: ${displayDateFormat.format(date)}"
            }
        }

        btnDateTo.setOnClickListener {
            showDatePicker { date ->
                dateTo = dateFormat.format(date)
                btnDateTo.text = "Sampai: ${displayDateFormat.format(date)}"
            }
        }

        btnFilter.setOnClickListener {
            loadSalesReport()
        }

        btnReset.setOnClickListener {
            resetFilters()
        }
    }

    private fun showDatePicker(onDateSelected: (Date) -> Unit) {
        val calendar = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                calendar.set(year, month, dayOfMonth)
                onDateSelected(calendar.time)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun resetFilters() {
        dateFrom = null
        dateTo = null
        btnDateFrom.text = "Pilih Tanggal Mulai"
        btnDateTo.text = "Pilih Tanggal Akhir"
        loadSalesReport()
    }

    private fun loadSalesReport() {
        showLoading(true)

        apiService.getAllLaporan(
            dateFrom = dateFrom,
            dateTo = dateTo,
            status = "completed" // Only show completed orders
        ).enqueue(object : Callback<List<Order2>> {
            override fun onResponse(call: Call<List<Order2>>, response: Response<List<Order2>>) {
                showLoading(false)
                if (response.isSuccessful) {
                    val orders = response.body() ?: emptyList()
                    processSalesData(orders)
                } else {
                    showError("Gagal memuat data: ${response.message()}")
                }
            }

            override fun onFailure(call: Call<List<Order2>>, t: Throwable) {
                showLoading(false)
                showError("Error: ${t.message}")
                Log.e("LaporanPenjualan", "Failed to load sales report", t)
            }
        })
    }

    private fun processSalesData(orders: List<Order2>) {
        // Group order items by product and sum quantities
        val salesMap = mutableMapOf<String, SalesReportItem>()
        var totalSalesAmount = 0.0
        var totalItemsSold = 0

        orders.forEach { order ->
            order.order_items?.forEach { orderItem ->
                val productName = orderItem.product.name
                val quantity = orderItem.quantity
                val price = orderItem.price.toDoubleOrNull() ?: 0.0
                val totalItemValue = quantity * price

                if (salesMap.containsKey(productName)) {
                    val existingItem = salesMap[productName]!!
                    salesMap[productName] = existingItem.copy(
                        quantitySold = existingItem.quantitySold + quantity,
                        totalRevenue = existingItem.totalRevenue + totalItemValue
                    )
                } else {
                    salesMap[productName] = SalesReportItem(
                        productName = productName,
                        quantitySold = quantity,
                        unitPrice = price,
                        totalRevenue = totalItemValue
                    )
                }

                totalSalesAmount += totalItemValue
                totalItemsSold += quantity
            }
        }

        val salesList = salesMap.values.toList().sortedByDescending { it.totalRevenue }

        updateUI(salesList, totalSalesAmount, totalItemsSold)
        updateLineChart(salesList)
    }

    private fun updateLineChart(salesList: List<SalesReportItem>) {
        if (salesList.isEmpty()) {
            chartCardView.visibility = View.GONE
            return
        }

        chartCardView.visibility = View.VISIBLE

        // Take top 10 products for better readability (sorted by quantity)
        val topProducts = salesList.sortedByDescending { it.quantitySold }.take(10)

        val entries = mutableListOf<Entry>()
        val labels = mutableListOf<String>()

        topProducts.forEachIndexed { index, item ->
            entries.add(Entry(index.toFloat(), item.quantitySold.toFloat()))
            // Truncate long product names
            val productName = if (item.productName.length > 15) {
                item.productName.substring(0, 15) + "..."
            } else {
                item.productName
            }
            labels.add(productName)
        }

        val dataSet = LineDataSet(entries, "Jumlah Terjual")

        dataSet.apply {
            color = Color.parseColor("#2196F3")
            setCircleColor(Color.parseColor("#2196F3"))
            lineWidth = 3f
            circleRadius = 6f
            setDrawCircleHole(false)
            valueTextSize = 10f
            valueTextColor = Color.parseColor("#2E3A59")
            setDrawFilled(true)
            fillColor = Color.parseColor("#E3F2FD")
            mode = LineDataSet.Mode.CUBIC_BEZIER
            setDrawValues(false) // Hide individual values for cleaner look
        }

        val lineData = LineData(dataSet)
        lineChart.data = lineData

        // Set custom labels for X-axis
        lineChart.xAxis.valueFormatter = IndexAxisValueFormatter(labels)
        lineChart.xAxis.labelCount = minOf(labels.size, 5)

        lineChart.invalidate()
    }

    private fun updateUI(salesList: List<SalesReportItem>, totalSales: Double, totalItems: Int) {
        if (salesList.isEmpty()) {
            layoutNoData.visibility = View.VISIBLE
            recyclerView.visibility = View.GONE
            chartCardView.visibility = View.GONE
        } else {
            layoutNoData.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE
            chartCardView.visibility = View.VISIBLE
            adapter.updateData(salesList)
        }

        tvTotalSales.text = "Total Penjualan: ${currencyFormat.format(totalSales)}"
        tvTotalItems.text = "Total Item Terjual: $totalItems"
    }

    private fun showLoading(show: Boolean) {
        progressBar.visibility = if (show) View.VISIBLE else View.GONE
        recyclerView.visibility = if (show) View.GONE else View.VISIBLE
        chartCardView.visibility = if (show) View.GONE else View.VISIBLE
    }

    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}