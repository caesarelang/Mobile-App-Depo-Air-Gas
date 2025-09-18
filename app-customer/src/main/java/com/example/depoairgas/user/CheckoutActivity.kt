package com.example.depoairgas.user

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.depoairgas.Constants
import com.example.depoairgas.R
import com.example.depoairgas.databinding.ActivityCheckoutBinding
import com.example.depoairgas.user.CartManager.cartItems
import com.example.depoairgas.user.adapter.OrderSummaryAdapter
import com.example.depoairgas.user.models.Driver
import com.example.depoairgas.user.models.OrderProduct
import com.example.depoairgas.user.models.CheckoutRequest
import com.example.depoairgas.user.models.OrderItem
import com.example.depoairgas.user.models.PaymentCallback
import com.example.depoairgas.user.models.QRCodeResponse
import com.example.depoairgas.user.models.UpdateUserLocationRequest
import com.example.depoairgas.user.network.RetrofitClient
import com.example.depoairgas.user.network.SesiEntry
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import android.content.Context
import android.view.MotionEvent
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import com.example.depoairgas.user.models.AddressEntry
import kotlin.math.*
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import com.example.depoairgas.user.AddressMapDialog

class CheckoutActivity : AppCompatActivity(), AddressMapDialog.OnAddressSelectedListener {
    private lateinit var binding: ActivityCheckoutBinding
    private var selectedDriverId: Long = -1L
    private var selectedSessionId: Long = -1L
    private var drivers: List<Driver> = emptyList()
    private var sessions: List<SesiEntry> = emptyList()

    private lateinit var mMap: GoogleMap
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var selectedLocation: LatLng? = null
    private val LOCATION_PERMISSION_REQUEST_CODE = 1001
    private var isLocationConfirmed = false
    private var currentMarker: MarkerOptions? = null
    private var isSessionAvailable = false
    private var needsInitialDriverFilter = false
    private lateinit var spinnerAddresses: Spinner
    private lateinit var btnAddAddress: Button
    // Buku alamat lokal
    private val addressBook by lazy { AddressBook.load(this) }
    private var pendingAddressName: String? = null
    private val storeLatLng = LatLng(-8.0895972, 112.2701102)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckoutBinding.inflate(layoutInflater)
        setContentView(binding.root)
        spinnerAddresses = binding.spinnerAddresses
        btnAddAddress    = binding.btnAddAddress
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        setupAddressSpinner()

        // Cek apakah ada lokasi yang tersimpan
        val savedLoc = loadSavedLocation()
        if (savedLoc != null) {
            selectedLocation = savedLoc
            isLocationConfirmed = true
            updateLocationDisplay(savedLoc, "Lokasi tersimpan")
            needsInitialDriverFilter = true
        }

        setupViews()
        loadInitialData()
        checkSessionAvailability()
    }
    private fun updateLocationDisplay(latLng: LatLng, label: String) {
        binding.mapLayout.visibility = View.GONE
        binding.buttonConfirmLocation.visibility = View.GONE
        binding.locationConfirmedLayout.visibility = View.VISIBLE
        binding.buttonEditLocation.visibility = View.VISIBLE
        binding.buttonProceedPayment.visibility = View.VISIBLE
        binding.buttonCOD.visibility = View.VISIBLE
        binding.textLocationSelected.apply {
            visibility = View.VISIBLE
            text = "$label: ${latLng.latitude}, ${latLng.longitude}"
        }
    }
    // Perbaikan untuk method updateUserPreferredLocationInBackend
    private fun updateUserPreferredLocationInBackend(location: LatLng) {
        val userId = getSharedPreferences("MyApp", MODE_PRIVATE).getLong("user_id", -1L)

        if (userId == -1L) {
            Log.e("Checkout", "User ID tidak ditemukan")
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d("Checkout", "Mengirim update lokasi ke backend - UserID: $userId, Lat: ${location.latitude}, Lng: ${location.longitude}")

                val request = UpdateUserLocationRequest(
                    userId = userId,
                    latitude = location.latitude,
                    longitude = location.longitude
                )

                val response = RetrofitClient.apiService.updateUserLocation(request)

                withContext(Dispatchers.Main) {
                    if (response.isSuccessful) {
                        val body = response.body()
                        if (body?.success == true) {
                            Log.d("Checkout", "Lokasi preferensi berhasil disimpan ke backend: ${body.message}")
                            // Optional: Tampilkan toast sukses
                            Toast.makeText(this@CheckoutActivity, "Lokasi berhasil disimpan", Toast.LENGTH_SHORT).show()
                        } else {
                            Log.w("Checkout", "Response tidak sukses: ${body?.message}")
                            Toast.makeText(this@CheckoutActivity, "Gagal menyimpan lokasi: ${body?.message}", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        Log.e("Checkout", "Error response: ${response.code()} - $errorBody")
                        Toast.makeText(this@CheckoutActivity, "Gagal menyimpan lokasi ke server", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                Log.e("Checkout", "Exception saat update lokasi ke backend", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@CheckoutActivity, "Error koneksi: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Perbaikan untuk setupAddressSpinner - pastikan update backend dipanggil
    private fun setupAddressSpinner() {
        refreshSpinner()

        binding.spinnerAddresses.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, view: View?, pos: Int, id: Long) {
                if (pos < addressBook.size) {
                    val entry = addressBook[pos]
                    selectedLocation = LatLng(entry.lat, entry.lng)
                    isLocationConfirmed = true

                    // Update UI
                    updateLocationDisplay(selectedLocation!!, entry.name)

                    // Update backend - PENTING: Pastikan dipanggil
                    updateUserPreferredLocationInBackend(selectedLocation!!)

                    // Simpan ke preferences lokal
                    saveLocationToPrefs(selectedLocation!!)

                    // Filter driver jika data sudah tersedia
                    if (drivers.isNotEmpty() && sessions.isNotEmpty()) {
                        filterDriverBySessionAndLocation()
                    }
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>) {}
        }

        binding.btnAddAddress.setOnClickListener {
            AddressMapDialog.newInstance(this).show(supportFragmentManager, "AddressDialog")
        }

        binding.spinnerAddresses.setOnLongClickListener {
            val selectedPos = binding.spinnerAddresses.selectedItemPosition
            if (selectedPos >= 0 && selectedPos < addressBook.size) {
                showEditAddressDialog(selectedPos)
            }
            true
        }
    }

    // Perbaikan untuk callback saat alamat dipilih dari dialog
    override fun onAddressSelected(address: AddressEntry) {
        addressBook.add(address)
        AddressBook.save(this, addressBook)
        refreshSpinner()

        // Pilih alamat yang baru ditambahkan
        val newIndex = addressBook.size - 1
        binding.spinnerAddresses.setSelection(newIndex)

        // Update lokasi terpilih
        selectedLocation = LatLng(address.lat, address.lng)
        isLocationConfirmed = true

        // Update UI
        updateLocationDisplay(selectedLocation!!, address.name)

        // Update backend - PENTING: Pastikan dipanggil untuk alamat baru
        updateUserPreferredLocationInBackend(selectedLocation!!)

        // Simpan ke preferences lokal
        saveLocationToPrefs(selectedLocation!!)

        // Filter driver jika data sudah tersedia
        if (drivers.isNotEmpty() && sessions.isNotEmpty()) {
            filterDriverBySessionAndLocation()
        }

        Toast.makeText(this, "Alamat '${address.name}' berhasil ditambahkan", Toast.LENGTH_SHORT).show()
    }

    // Perbaikan untuk callback saat alamat diupdate
    override fun onAddressUpdated(oldAddress: AddressEntry, newAddress: AddressEntry) {
        val index = addressBook.indexOf(oldAddress)
        if (index >= 0) {
            addressBook[index] = newAddress
            AddressBook.save(this, addressBook)
            refreshSpinner()

            // Tetap pilih alamat yang di-edit
            binding.spinnerAddresses.setSelection(index)

            // Update lokasi terpilih jika alamat yang sedang dipilih yang diupdate
            if (binding.spinnerAddresses.selectedItemPosition == index) {
                selectedLocation = LatLng(newAddress.lat, newAddress.lng)
                isLocationConfirmed = true

                // Update UI
                updateLocationDisplay(selectedLocation!!, newAddress.name)

                // Update backend - PENTING: Pastikan dipanggil untuk alamat yang diupdate
                updateUserPreferredLocationInBackend(selectedLocation!!)

                // Simpan ke preferences lokal
                saveLocationToPrefs(selectedLocation!!)

                // Filter driver jika data sudah tersedia
                if (drivers.isNotEmpty() && sessions.isNotEmpty()) {
                    filterDriverBySessionAndLocation()
                }
            }

            Toast.makeText(this, "Alamat '${newAddress.name}' berhasil diperbarui", Toast.LENGTH_SHORT).show()
        }
    }
    private fun showEditAddressDialog(position: Int) {
        val address = addressBook[position]
        AlertDialog.Builder(this)
            .setTitle("Edit Alamat")
            .setMessage("Pilih aksi untuk alamat: ${address.name}")
            .setPositiveButton("Edit") { _, _ ->
                AddressMapDialog.newInstanceForEdit(address, this)
                    .show(supportFragmentManager, "EditAddressDialog")
            }
            .setNegativeButton("Hapus") { _, _ ->
                showDeleteConfirmation(position)
            }
            .setNeutralButton("Batal", null)
            .show()
    }

    private fun showDeleteConfirmation(position: Int) {
        val address = addressBook[position]
        AlertDialog.Builder(this)
            .setTitle("Hapus Alamat")
            .setMessage("Yakin ingin menghapus alamat: ${address.name}?")
            .setPositiveButton("Hapus") { _, _ ->
                addressBook.removeAt(position)
                AddressBook.save(this, addressBook)
                refreshSpinner()
                Toast.makeText(this, "Alamat berhasil dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun refreshSpinner() {
        val names = if (addressBook.isEmpty()) {
            listOf("Belum ada alamat tersimpan")
        } else {
            addressBook.map { it.name }
        }

        binding.spinnerAddresses.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_item, names
        ).also {
            it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        }

        // Disable spinner jika tidak ada alamat
        binding.spinnerAddresses.isEnabled = addressBook.isNotEmpty()
    }

    private fun loadSavedLocation(): LatLng? {
        val prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE)
        val lat = prefs.getString("saved_lat", null)
        val lng = prefs.getString("saved_lng", null)
        return if (lat != null && lng != null) LatLng(lat.toDouble(), lng.toDouble()) else null
    }

    private fun saveLocationToPrefs(latLng: LatLng) {
        getSharedPreferences("MyAppPrefs", MODE_PRIVATE).edit().apply {
            putString("saved_lat", latLng.latitude.toString())
            putString("saved_lng", latLng.longitude.toString())
            apply()
        }
    }

    // Tambahkan method ini di CheckoutActivity

    private fun setupViews() {
        // Cek saved location
        val savedLoc = loadSavedLocation()
        val hasSaved = savedLoc != null

        binding.apply {
            // Hide map layout since we're using spinner + dialog
            mapLayout.visibility = View.GONE
            buttonConfirmLocation.visibility = View.GONE

            if (hasSaved) {
                selectedLocation = savedLoc
                isLocationConfirmed = true
                locationConfirmedLayout.visibility = View.VISIBLE
                textLocationSelected.apply {
                    visibility = View.VISIBLE
                    text = "Lokasi tersimpan: ${String.format("%.6f", savedLoc!!.latitude)}, ${String.format("%.6f", savedLoc.longitude)}"
                }
                needsInitialDriverFilter = true
            } else {
                locationConfirmedLayout.visibility = View.GONE
                textLocationSelected.visibility = View.GONE
            }

            // Setup RecyclerView
            recyclerOrderItems.apply {
                adapter = OrderSummaryAdapter(CartManager.cartItems)
                layoutManager = LinearLayoutManager(this@CheckoutActivity)
                isNestedScrollingEnabled = false
            }

            // Setup buttons
            buttonEditLocation.setOnClickListener {
                // Reset ke mode pilih alamat
                selectedLocation = null
                isLocationConfirmed = false
                locationConfirmedLayout.visibility = View.GONE
                textLocationSelected.visibility = View.GONE

                // Clear saved location
                getSharedPreferences("MyAppPrefs", MODE_PRIVATE).edit().clear().apply()

                Toast.makeText(this@CheckoutActivity, "Pilih alamat dari daftar atau tambah alamat baru", Toast.LENGTH_LONG).show()
            }

            buttonProceedPayment.setOnClickListener { if (validateInput()) doCheckout("XENDIT") }
            buttonCOD.setOnClickListener { if (validateInput()) doCheckout("COD") }

            textTotal.text = "Total: Rp ${CartManager.getTotal()}"
            textSessionNotAvailable.visibility = View.GONE
        }
    }


    private fun filterDriverBySessionAndLocation() {
        val loc = selectedLocation
        if (loc == null) return

        // Tentukan tipe sesi (pagi/sore) dari selectedSessionId
        val currentEntry = sessions.firstOrNull { it.id.toLong() == selectedSessionId }
        if (currentEntry == null) {
            Toast.makeText(
                this@CheckoutActivity,
                "Sesi tidak ditemukan",
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        val sesiType = currentEntry.sesi

        // Filter sessions dengan sesi yang sama, ambil driver_id
        val driverIds = sessions.filter { it.sesi == sesiType }.map { it.driverId.toLong() }
        val driversInSession = drivers.filter { d -> d.id in driverIds }

        // Hitung jarak Haversine untuk tiap driver
        val candidates = driversInSession.mapNotNull { d ->
            d.latitude?.let { latD ->
                d.longitude?.let { lonD ->
                    val dist = haversine(loc.latitude, loc.longitude, latD, lonD)
                    Pair(d, dist)
                }
            }
        }
            .filter { it.second <= 15.0 }
            .sortedBy { it.second }

        if (candidates.isEmpty()) {
            Toast.makeText(
                this@CheckoutActivity,
                "Lokasi tidak terjangkau driver (>15 km)",
                Toast.LENGTH_SHORT
            ).show()
            binding.buttonProceedPayment.isEnabled = false
            binding.buttonCOD.isEnabled = false
        } else {
            val (driver, dist) = candidates.first()
            selectedDriverId = driver.id
            binding.textSelectedDriver.text = "Driver: ${driver.name} (Rating: ${driver.rating}), Jarak: ${"%.1f".format(dist)} km"
            binding.buttonProceedPayment.isEnabled = true && isSessionAvailable
            binding.buttonCOD.isEnabled = true && isSessionAvailable
        }
    }

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val R = 6371.0 // Earth radius km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2.0) + cos(Math.toRadians(lat1)) *
                cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2.0)
        val c = 2 * asin(sqrt(a))
        return R * c
    }

    private fun doCheckout(paymentMethod: String) {
        // Pastikan sudah ada lokasi
        selectedLocation?.let { loc ->
            // 1) Simpan lokasi ke prefs sebagai default baru
            saveLocationToPrefs(loc)
        }

        binding.apply {
            buttonProceedPayment.isEnabled = false
            buttonCOD.isEnabled = false
        }
        val desc    = CartManager.cartItems.joinToString(", ") { "${it.product.name} (${it.quantity}x)" }
        val orderId = "order-${System.currentTimeMillis()}"
        val locStr  = "${selectedLocation?.latitude},${selectedLocation?.longitude}"
        val userId  = getSharedPreferences("MyApp", MODE_PRIVATE).getLong("user_id", -1L)
        val req     = CheckoutRequest(
            externalId      = orderId,
            amount          = CartManager.getTotal().toDouble(),
            payerEmail      = "user@example.com",
            callbackUrl     = "${Constants.CALLBACK_BASE_URL}/api/callback",
            description     = desc,
            orderItems      = CartManager.cartItems.map { OrderProduct(it.product.id.toLong(), it.quantity) },
            driverId        = selectedDriverId,
            sesiBaruId      = selectedSessionId,
            deliveryAddress = locStr,
            userId          = userId,
            paymentMethod   = paymentMethod
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val r = RetrofitClient.apiService.createQRCode(req)
                withContext(Dispatchers.Main) {
                    binding.buttonProceedPayment.isEnabled = isSessionAvailable
                    binding.buttonCOD.isEnabled            = isSessionAvailable

                    if (r.isSuccessful && r.body() != null) {
                        val qr = r.body()!!
                        if (paymentMethod == "COD") {
                            sendCODCallback(orderId, userId)
                            cartItems.clear()
                        } else {
                            startPayment(qr)
                        }
                    } else {
                        Toast.makeText(
                            this@CheckoutActivity,
                            "Checkout gagal: ${r.errorBody()?.string()}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.buttonProceedPayment.isEnabled = isSessionAvailable
                    binding.buttonCOD.isEnabled            = isSessionAvailable
                    Toast.makeText(this@CheckoutActivity, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                    Log.e("CheckoutActivity", "Error during checkout", e)
                }
            }
        }
    }
    private fun sendCODCallback(orderId: String, userId: Long) {
        val paidAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val orderItems = CartManager.cartItems.map {
            OrderItem(
                productId = it.product.id.toLong(),
                quantity = it.quantity,
                price = it.product.price.toDouble(),
                product = it.product
            )
        }

        val callback = PaymentCallback(
            external_id = orderId,
            status = "PENDING",
            amount = CartManager.getTotal().toDouble(),
            payment_method = "COD",
            notes = "Order COD #$orderId",
            payment_url = null,
            paid_at = paidAt,
            order_items = orderItems,
            user_id = userId,
            driver_id = selectedDriverId,
            sesi_baru_id = selectedSessionId,
            delivery_address = "${selectedLocation?.latitude},${selectedLocation?.longitude}",
            total_amount = CartManager.getTotal().toDouble()
        )

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val res = RetrofitClient.apiService.verifyPaymentSuccess(callback)
                withContext(Dispatchers.Main) {
                    if (res.isSuccessful) {
                        // Hitung estimasi waktu pengiriman
                        val estimatedTime = calculateDeliveryTime()

                        // Tampilkan notifikasi dengan estimasi waktu
                        showDeliveryTimeNotification(estimatedTime)

                        // Clear cart setelah callback berhasil
                        CartManager.cartItems.clear()

                        // Delay sedikit agar user bisa membaca notifikasi
                        binding.root.postDelayed({
                            startActivity(Intent(this@CheckoutActivity, OrderHistoryActivity::class.java))
                            finish()
                        }, 3000) // 3 detik delay
                    } else {
                        Toast.makeText(
                            this@CheckoutActivity,
                            "Gagal membuat order COD: ${res.errorBody()?.string()}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(
                        this@CheckoutActivity,
                        "Error callback COD: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                Log.e("CheckoutActivity", "Error during COD callback", e)
            }
        }
    }



    private fun loadInitialData() {
        // 1) Ambil data driver & sesi di background thread
        CoroutineScope(Dispatchers.IO).launch {
            val driversResponse = RetrofitClient.apiService.getAvailableDrivers()
            val pagiResponse   = RetrofitClient.apiService.getSesiPagi()
            val soreResponse   = RetrofitClient.apiService.getSesiSore()

            // 2) Siapkan list hasil fetch (fallback ke emptyList jika gagal)
            val fetchedDrivers = if (driversResponse.isSuccessful) {
                driversResponse.body()!!.also { Log.d("Checkout", "Drivers fetched: ${it.size}") }
            } else {
                emptyList<Driver>().also { Log.w("Checkout", "Failed fetch drivers") }
            }

            val fetchedSessions = buildList<SesiEntry> {
                if (pagiResponse.isSuccessful && pagiResponse.body()?.success == true) {
                    addAll(pagiResponse.body()!!.data as List<SesiEntry>)
                }
                if (soreResponse.isSuccessful && soreResponse.body()?.success == true) {
                    addAll(soreResponse.body()!!.data as List<SesiEntry>)
                }
                Log.d("Checkout", "Sessions fetched: $size")
            }

            // 3) Kembali ke UI thread untuk update state & tampilan
            withContext(Dispatchers.Main) {
                drivers  = fetchedDrivers
                sessions = fetchedSessions
                showSelectedSession()
                if (needsInitialDriverFilter) {
                    needsInitialDriverFilter = false
                    filterDriverBySessionAndLocation()
                }
            }
        }
    }


    // Modifikasi untuk method checkSessionAvailability()
    private fun checkSessionAvailability() {
        // Hapus pembatasan waktu - sekarang selalu tersedia
        isSessionAvailable = true

        binding.apply {
            // Selalu sembunyikan notifikasi session tidak tersedia
            textSessionNotAvailable.visibility = View.GONE
            mapLayout.visibility = View.VISIBLE

            // Enable semua tombol (akan diatur ulang berdasarkan kondisi lain)
            buttonConfirmLocation.isEnabled = true
            buttonProceedPayment.isEnabled = true
            buttonCOD.isEnabled = true
        }
    }

    // Modifikasi untuk method showSelectedSession()
    private fun showSelectedSession() {
        if (sessions.isEmpty()) {
            selectedSessionId = -1L
            binding.textSelectedSession.text = "Tidak ada sesi tersedia"
            return
        }

        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)
        val currentMinute = calendar.get(Calendar.MINUTE)

        // Logika pemilihan sesi berdasarkan waktu order
        val (targetSesi, isNextDay) = when {
            // Dini hari - pagi awal (00:00 - 10:59): Masuk sesi pagi hari ini
            currentHour >= 0 && currentHour < 11 -> Pair("pagi", false)

            // Mepet siang (11:00 - 12:00): Masuk sesi sore hari ini
            currentHour >= 11 && currentHour <= 12 -> Pair("sore", false)

            // Sore (12:01 - 16:59): Masuk sesi sore hari ini
            currentHour >= 13 && currentHour < 17 -> Pair("sore", false)

            // Mepet malam (17:00 - 18:00): Masuk sesi pagi besok
            currentHour >= 17 && currentHour <= 18 -> Pair("pagi", true)

            // Malam (18:01 - 23:59): Masuk sesi pagi besok
            currentHour >= 19 -> Pair("pagi", true)

            else -> Pair("pagi", false) // Default fallback
        }

        // Cari sesi yang sesuai
        val sesiEntry = sessions.firstOrNull { it.sesi.equals(targetSesi, ignoreCase = true) }
            ?: sessions.first()

        selectedSessionId = sesiEntry.id.toLong()

        // Format tampilan dengan info waktu pengiriman
        val sesiLabel = targetSesi.replaceFirstChar { it.uppercase() }
        val timeInfo = when {
            isNextDay -> "besok"
            targetSesi == "pagi" -> "hari ini (06:00-12:00)"
            targetSesi == "sore" -> "hari ini (12:01-18:00)"
            else -> "hari ini"
        }

        binding.textSelectedSession.text = "Sesi: $sesiLabel $timeInfo"
    }

    // Tambahkan method helper untuk mendapatkan info waktu pengiriman yang lebih detail
    private fun getDeliveryScheduleInfo(): String {
        val calendar = Calendar.getInstance()
        val currentHour = calendar.get(Calendar.HOUR_OF_DAY)

        return when {
            // Dini hari - pagi awal (00:00 - 10:59): Sesi pagi hari ini
            currentHour >= 0 && currentHour < 11 -> {
                "Pesanan akan dikirim hari ini pagi (06:00-12:00)"
            }
            // Mepet siang (11:00 - 12:00): Sesi sore hari ini
            currentHour >= 11 && currentHour <= 12 -> {
                "Pesanan akan dikirim hari ini sore (12:01-18:00)"
            }
            // Sore (12:01 - 16:59): Sesi sore hari ini
            currentHour >= 13 && currentHour < 17 -> {
                "Pesanan akan dikirim hari ini sore (12:01-18:00)"
            }
            // Mepet malam (17:00 - 18:00): Sesi pagi besok
            currentHour >= 17 && currentHour <= 18 -> {
                "Pesanan akan dikirim besok pagi (06:00-12:00)"
            }
            // Malam (18:01 - 23:59): Sesi pagi besok
            currentHour >= 19 -> {
                "Pesanan akan dikirim besok pagi (06:00-12:00)"
            }
            else -> {
                "Pesanan akan dikirim hari ini pagi (06:00-12:00)"
            }
        }
    }

    // Modifikasi method calculateDeliveryTime() untuk menambahkan info jadwal
    private fun calculateDeliveryTime(): String {
        val deliveryLocation = selectedLocation
        if (deliveryLocation == null) return "Tidak dapat menghitung estimasi waktu"

        // Hitung jarak dari toko ke lokasi pengiriman
        val distanceKm = haversine(
            storeLatLng.latitude, storeLatLng.longitude,
            deliveryLocation.latitude, deliveryLocation.longitude
        )

        // Estimasi kecepatan rata-rata motor: 25 km/jam di area urban
        val averageSpeedKmh = 25.0

        // Tambahkan waktu persiapan (10-15 menit)
        val preparationTimeMinutes = 15

        // Hitung waktu perjalanan dalam menit
        val travelTimeMinutes = (distanceKm / averageSpeedKmh) * 60

        // Total estimasi waktu
        val totalTimeMinutes = preparationTimeMinutes + travelTimeMinutes.toInt()

        // Dapatkan info jadwal pengiriman
        val scheduleInfo = getDeliveryScheduleInfo()

        // Format waktu
        val timeEstimation = when {
            totalTimeMinutes < 60 -> "$totalTimeMinutes menit"
            totalTimeMinutes < 120 -> {
                val hours = totalTimeMinutes / 60
                val minutes = totalTimeMinutes % 60
                if (minutes == 0) "$hours jam" else "$hours jam $minutes menit"
            }
            else -> {
                val hours = totalTimeMinutes / 60
                val minutes = totalTimeMinutes % 60
                if (minutes == 0) "$hours jam" else "$hours jam $minutes menit"
            }
        }

        return "$timeEstimation\n$scheduleInfo"
    }

    // Modifikasi method showDeliveryTimeNotification()
    private fun showDeliveryTimeNotification(estimatedTime: String) {
        val scheduleInfo = getDeliveryScheduleInfo()
        val distance = haversine(
            storeLatLng.latitude, storeLatLng.longitude,
            selectedLocation!!.latitude, selectedLocation!!.longitude
        )

        val message = """
        ✅ Pesanan COD berhasil dibuat!
        
        📍 Jarak dari toko: ${"%.1f".format(distance)} km
        
        📅 $scheduleInfo
        
        ⏰ Estimasi waktu pengiriman: $estimatedTime
        
        💡 Catatan: Anda dapat memesan kapan saja, pesanan akan dijadwalkan sesuai sesi yang tersedia.
    """.trimIndent()

        // Gunakan AlertDialog untuk notifikasi yang lebih menonjol
        AlertDialog.Builder(this)
            .setTitle("Pesanan Berhasil")
            .setMessage(message)
            .setPositiveButton("OK") { dialog, _ ->
                dialog.dismiss()
                startActivity(Intent(this, OrderHistoryActivity::class.java))
                finish()
            }
            .setCancelable(false)
            .show()
    }

    // Modifikasi method validateInput() - hapus pengecekan jam
    private fun validateInput(): Boolean {
        return when {
            selectedDriverId == -1L -> { Toast.makeText(
                this@CheckoutActivity,
                "Tidak ada driver yang tersedia",
                Toast.LENGTH_SHORT
            ).show(); false }
            selectedSessionId == -1L -> { Toast.makeText(
                this@CheckoutActivity,
                "Tidak ada sesi pengiriman yang tersedia",
                Toast.LENGTH_SHORT
            ).show(); false }
            selectedLocation == null -> { Toast.makeText(
                this@CheckoutActivity,
                "Pilih lokasi pengiriman",
                Toast.LENGTH_SHORT
            ).show(); false }
            !isLocationConfirmed -> { Toast.makeText(
                this@CheckoutActivity,
                "Konfirmasi lokasi pengiriman terlebih dahulu",
                Toast.LENGTH_SHORT
            ).show(); false }
            else -> true
        }
    }

    private fun startPayment(qr: QRCodeResponse) {
        val addr = "Lat: ${selectedLocation?.latitude}, Long: ${selectedLocation?.longitude}"
        val estimatedTime = calculateDeliveryTime()

        Intent(this, PaymentWebViewActivity::class.java).apply {
            putExtra(PaymentWebViewActivity.EXTRA_PAYMENT_URL, qr.payment_url)
            putExtra(PaymentWebViewActivity.EXTRA_ORDER_ID, qr.order_id)
            putExtra(PaymentWebViewActivity.EXTRA_DRIVER_ID, selectedDriverId)
            putExtra(PaymentWebViewActivity.EXTRA_SESI_BARU_ID, selectedSessionId)
            putExtra(PaymentWebViewActivity.EXTRA_TOTAL_AMOUNT, CartManager.getTotal().toDouble())
            putExtra(PaymentWebViewActivity.EXTRA_DELIVERY_ADDRESS, addr)
            putExtra(PaymentWebViewActivity.EXTRA_ESTIMATED_TIME, estimatedTime) // Tambahkan estimasi waktu

        }.also { startActivity(it); finish() }
    }


}