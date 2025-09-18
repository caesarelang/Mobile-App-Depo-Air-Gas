package com.example.app_adminn

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.firestore.Transaction

class MainActivity : AppCompatActivity() {

    private lateinit var btnProduct: Button
    private lateinit var btnOrder: Button
    private lateinit var btnDriverSession: Button
    private lateinit var btnReceivables: Button
    private lateinit var btnLogout: Button
    private lateinit var btnReportDriver: Button
    private lateinit var btnReportTransactions: Button
    private lateinit var btnReportPenjualan: Button

    private val PREFS_NAME = "MyAppPrefs"
    private val KEY_IS_LOGGED_IN = "isLoggedIn"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnProduct = findViewById(R.id.btnProduct)
        btnOrder = findViewById(R.id.btnOrder)
        btnDriverSession = findViewById(R.id.btnDriverSession)
        btnReceivables = findViewById(R.id.btnReceivables)
        btnLogout = findViewById(R.id.btnLogout)
        btnReportDriver = findViewById(R.id.btnReportDriver)
        btnReportTransactions = findViewById(R.id.btnReportTransactions)
        btnReportPenjualan = findViewById(R.id.btnReportPenjualan)

        btnProduct.setOnClickListener {
            startActivity(Intent(this, ProductListActivity::class.java))
        }

        btnOrder.setOnClickListener {
            startActivity(Intent(this, OrderListActivity::class.java))
        }

        btnDriverSession.setOnClickListener {
            startActivity(Intent(this, SessionActivity::class.java))
        }

        btnReceivables.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        btnReportDriver.setOnClickListener {
            startActivity(Intent(this, LaporanDriverActivity::class.java))
        }
        btnReportTransactions.setOnClickListener {
            startActivity(Intent(this, TransactionsActivity::class.java))
        }
        btnReportPenjualan.setOnClickListener {
            startActivity(Intent(this, LaporanPenjualanActivity::class.java))
        }

        btnLogout.setOnClickListener {
            val sharedPref = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            sharedPref.edit().remove(KEY_IS_LOGGED_IN).apply()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}