package com.example.app_adminn

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Button
import android.widget.EditText
import android.widget.Toast

class LoginActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var btnLogin: Button

    // Nama file SharedPreferences dan key-nya
    private val PREFS_NAME = "MyAppPrefs"
    private val KEY_IS_LOGGED_IN = "isLoggedIn"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        btnLogin = findViewById(R.id.btnLogin)

        // Cek jika sudah login, langsung ke MainActivity
        val sharedPref = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        if (sharedPref.getBoolean(KEY_IS_LOGGED_IN, false)) {
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        }

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            // Contoh sederhana: validasi dummy login
            if (email == "admin@gmail.com" && password == "admin") {
                // Simpan status login ke SharedPreferences
                sharedPref.edit().putBoolean(KEY_IS_LOGGED_IN, true).apply()

                Toast.makeText(this, "Login success", Toast.LENGTH_SHORT).show()
                startActivity(Intent(this, MainActivity::class.java))
                finish()
            } else {
                Toast.makeText(this, "Login failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
