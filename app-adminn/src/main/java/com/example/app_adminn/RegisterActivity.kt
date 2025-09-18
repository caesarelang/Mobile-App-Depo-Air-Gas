package com.example.app_adminn

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.example.app_adminn.databinding.ActivityRegisterBinding
import com.example.app_adminn.network.RegisterResponse
import com.example.app_adminn.network.RetrofitClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private var latitude: Double? = null
    private var longitude: Double? = null

    // Launcher untuk MapPickerActivity
    private val mapPickerLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            latitude  = data?.getDoubleExtra("lat", 0.0)
            longitude = data?.getDoubleExtra("lng", 0.0)
            binding.tvLatLng.text = "Lat: $latitude, Lng: $longitude"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnPickLocation.setOnClickListener {
            // Buka MapPicker untuk memilih lokasi
            val intent = Intent(this, MapPickerActivity::class.java)
            mapPickerLauncher.launch(intent)
        }

        binding.btnRegister.setOnClickListener {
            val name  = binding.etName.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Nama & nomor telepon harus diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (latitude == null || longitude == null) {
                Toast.makeText(this, "Silakan pilih lokasi terlebih dahulu", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            doRegister(name, phone, latitude!!, longitude!!)
        }
    }

    private fun doRegister(name: String, phone: String, lat: Double, lng: Double) {
        // Semua value diubah jadi String agar Map<String, String>
        val req = mapOf(
            "name"      to name,
            "phone"     to phone,
            "latitude"  to lat.toString(),
            "longitude" to lng.toString()
        )

        RetrofitClient.instance.registerDriver(req)
            .enqueue(object : Callback<RegisterResponse> {
                override fun onResponse(
                    call: Call<RegisterResponse>,
                    response: Response<RegisterResponse>
                ) {
                    if (response.isSuccessful && response.body()?.success == true) {
                        Toast.makeText(
                            this@RegisterActivity,
                            "Driver berhasil terdaftar",
                            Toast.LENGTH_LONG
                        ).show()
                        startActivity(Intent(this@RegisterActivity, MainActivity::class.java))
                        finish()
                    } else {
                        Toast.makeText(
                            this@RegisterActivity,
                            "Gagal: ${response.body()?.message ?: response.message()}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }

                override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                    Toast.makeText(
                        this@RegisterActivity,
                        "Error: ${t.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            })
    }
}
