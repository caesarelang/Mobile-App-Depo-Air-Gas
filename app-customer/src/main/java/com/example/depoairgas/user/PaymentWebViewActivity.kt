package com.example.depoairgas.user

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.depoairgas.databinding.ActivityPaymentWebViewBinding
import com.example.depoairgas.user.CartManager.cartItems
import com.example.depoairgas.user.models.OrderItem
import com.example.depoairgas.user.models.PaymentCallback
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class PaymentWebViewActivity : AppCompatActivity() {
    private lateinit var binding: ActivityPaymentWebViewBinding
    private var orderId: String? = null
    private var amount: Double = 0.0
    private var driverId: Long = -1L
    private var sesiBaruId: Long = -1L
    private var totalAmount: Double = 0.0
    private var paidAmount: Double = 0.0
    private var deliveryAddress: String = ""
    private var estimatedTime: String = "" // Tambahkan variabel untuk estimated time

    companion object {
        const val EXTRA_ESTIMATED_TIME = "extra_estimated_time"
        const val EXTRA_PAYMENT_URL = "extra_payment_url"
        const val EXTRA_ORDER_ID = "extra_order_id"
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_DRIVER_ID = "extra_driver_id"
        const val EXTRA_SESI_BARU_ID = "extra_sesi_baru_id"
        const val EXTRA_TOTAL_AMOUNT = "extra_total_amount"
        const val EXTRA_PAID_AMOUNT = "extra_paid_amount"
        const val EXTRA_DELIVERY_ADDRESS = "extra_delivery_address"
        private const val TAG = "PaymentWebViewAct"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentWebViewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        orderId = intent.getStringExtra(EXTRA_ORDER_ID)
        val paymentUrl = intent.getStringExtra(EXTRA_PAYMENT_URL)
        amount = intent.getDoubleExtra(EXTRA_AMOUNT, 0.0)
        driverId = intent.getLongExtra(EXTRA_DRIVER_ID, -1L)
        sesiBaruId = intent.getLongExtra(EXTRA_SESI_BARU_ID, -1L)
        totalAmount = intent.getDoubleExtra(EXTRA_TOTAL_AMOUNT, 0.0)
        paidAmount = intent.getDoubleExtra(EXTRA_PAID_AMOUNT, totalAmount)
        deliveryAddress = intent.getStringExtra(EXTRA_DELIVERY_ADDRESS) ?: ""
        estimatedTime = intent.getStringExtra(EXTRA_ESTIMATED_TIME) ?: "" // Ambil estimated time

        if (driverId == -1L || sesiBaruId == -1L) {
            Toast.makeText(this, "Data driver atau sesi tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        if (paymentUrl.isNullOrEmpty() || orderId.isNullOrEmpty()) {
            Toast.makeText(this, "Data pembayaran tidak valid", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        setupWebView(paymentUrl)
    }

    private fun setupWebView(paymentUrl: String) {
        binding.webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = true
        }
        binding.webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                if (url == null) return true
                return when {
                    url.contains("/payment/success") -> {
                        verifyPaymentSuccess(url)
                        true
                    }
                    url.contains("/payment/failed") -> {
                        verifyPaymentFailed(url)
                        true
                    }
                    else -> false
                }
            }
        }
        binding.webView.loadUrl(paymentUrl)
    }

    private fun verifyPaymentSuccess(currentUrl: String) {
        val oid = orderId ?: return
        val uri = Uri.parse(currentUrl)
        val method = uri.getQueryParameter("payment_method") ?: "XENDIT"
        val paidAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val orderItems = CartManager.cartItems.map {
            OrderItem(
                productId = it.product.id.toLong(),
                quantity = it.quantity,
                price = it.product.price.toDouble(),
                product = it.product
            )
        }

        val userId = getSharedPreferences("MyApp", MODE_PRIVATE).getLong("user_id", -1L)
        if (userId == -1L) return

        val callback = PaymentCallback(
            external_id       = oid,
            status            = "PENDING",
            amount            = paidAmount,
            payment_method    = method,
            notes             = "Pembayaran Order #$oid",
            payment_url       = currentUrl,
            paid_at           = paidAt,
            order_items       = orderItems,
            user_id           = userId,
            driver_id         = driverId,
            sesi_baru_id      = sesiBaruId,
            delivery_address  = deliveryAddress,
            total_amount      = totalAmount
        )
        Log.d(TAG, "Send success callback: $callback")
        CoroutineScope(Dispatchers.Main).launch {
            try {
                val res = RetrofitClient.apiService.verifyPaymentSuccess(callback)
                if (res.isSuccessful) handlePaymentSuccess() else handlePaymentFailed()
            } catch (e: Exception) {
                handlePaymentFailed()
            }
        }
    }

    private fun verifyPaymentFailed(currentUrl: String) {
        val oid = orderId ?: return
        val uri = Uri.parse(currentUrl)
        val method = uri.getQueryParameter("payment_method") ?: "XENDIT"
        val paidAt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

        val userId = getSharedPreferences("MyApp", MODE_PRIVATE).getLong("user_id", -1L)
        if (userId == -1L) return

        val callback = PaymentCallback(
            external_id       = oid,
            status            = "FAILED",
            amount            = paidAmount,
            payment_method    = method,
            notes             = "Pembayaran Gagal #$oid",
            payment_url       = currentUrl,
            paid_at           = paidAt,
            order_items       = null,
            user_id           = userId,
            driver_id         = driverId,
            sesi_baru_id      = sesiBaruId,
            delivery_address  = deliveryAddress,
            total_amount      = totalAmount
        )
        Log.d(TAG, "Send failure callback: $callback")
        CoroutineScope(Dispatchers.Main).launch {
            try {
                RetrofitClient.apiService.verifyPaymentFailed(callback)
            } finally {
                handlePaymentFailed()
            }
        }
    }

    private fun handlePaymentSuccess() {
        // Tampilkan estimated time dalam toast atau dialog
        val message = if (estimatedTime.isNotEmpty()) {
            "Pembayaran berhasil! Estimasi waktu pengiriman: $estimatedTime dimulai sesuai sesi terpilih"
        } else {
            "Pembayaran berhasil!"
        }
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()

        // Kirim estimated time ke OrderHistoryActivity
        startActivity(Intent(this, OrderHistoryActivity::class.java).apply {
            putExtra("SHOW_ORDER_HISTORY", true)
            putExtra(EXTRA_ESTIMATED_TIME, estimatedTime) // Kirim estimated time
            putExtra(EXTRA_ORDER_ID, orderId) // Kirim order ID juga
        })
        finishAffinity()
    }

    private fun handlePaymentFailed() {
        Toast.makeText(this, "Pembayaran gagal", Toast.LENGTH_SHORT).show()
        finish()
    }
}