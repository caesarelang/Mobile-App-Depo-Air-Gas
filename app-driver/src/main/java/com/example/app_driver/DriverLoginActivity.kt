package com.example.app_driver

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.app_driver.models.DriverLoginResponse
import com.example.app_driver.network.DriverApiService
import com.example.app_driver.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DriverLoginActivity : AppCompatActivity() {

    private lateinit var etName: EditText
    private lateinit var etPhone: EditText
    private lateinit var btnLogin: Button

    private val PREFS_NAME = "DriverPrefs"
    private val KEY_DRIVER_ID = "driverId"
    private val KEY_DRIVER_NAME = "driverName"
    private val KEY_DRIVER_STATUS = "driverStatus"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_driver_login)

        etName = findViewById(R.id.etName)
        etPhone = findViewById(R.id.etPhone)
        btnLogin = findViewById(R.id.btnLogin)

        val sharedPref: SharedPreferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        // Jika data driver sudah tersimpan, langsung masuk ke halaman map
        if (sharedPref.contains(KEY_DRIVER_ID)) {
            startActivity(Intent(this, DriverMapActivity::class.java))
            finish()
        }

        btnLogin.setOnClickListener {
            val name = etName.text.toString().trim()
            val phone = etPhone.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Tolong isi semua kolom", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val apiService = RetrofitClient.create(DriverApiService::class.java)
            apiService.loginDriver(name, phone)
                .enqueue(object : Callback<DriverLoginResponse> {
                    override fun onResponse(
                        call: Call<DriverLoginResponse>,
                        response: Response<DriverLoginResponse>
                    ) {
                        if (response.isSuccessful && response.body()?.success == true) {
                            val driver = response.body()!!.data
                            sharedPref.edit()
                                .putLong(KEY_DRIVER_ID, driver.id)
                                .putString(KEY_DRIVER_NAME, driver.name)
                                .putString(KEY_DRIVER_STATUS, driver.status)
                                .apply()
                            startActivity(Intent(this@DriverLoginActivity, DriverMapActivity::class.java))
                            finish()
                        } else {
                            Toast.makeText(this@DriverLoginActivity, "Login gagal", Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onFailure(call: Call<DriverLoginResponse>, t: Throwable) {
                        Toast.makeText(this@DriverLoginActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })

        }
    }
}
