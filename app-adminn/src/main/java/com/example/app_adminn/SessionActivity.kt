package com.example.app_adminn

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.app_adminn.databinding.ActivitySessionBinding

class SessionActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySessionBinding

    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        binding = ActivitySessionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnPagi.setOnClickListener { openDriverList("pagi") }
        binding.btnSore.setOnClickListener { openDriverList("sore") }
    }

    private fun openDriverList(sesi: String) {
        val intent = Intent(this, DriverListActivity::class.java)
        intent.putExtra("sesi", sesi)
        startActivity(intent)
    }
}