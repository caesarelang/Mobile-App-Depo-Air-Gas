package com.example.depoairgas.user

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.depoairgas.databinding.ActivityRegisterUserBinding
import com.example.depoairgas.user.models.RegisterRequest
import com.example.depoairgas.user.models.RegisterResponse
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import android.util.Log

class RegisterActivityUser : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterUserBinding
    private var latitude: Double? = null
    private var longitude: Double? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViews()
    }

    private fun setupViews() {
        binding.apply {
            btnRegister.setOnClickListener {
                val name = editTextName.text.toString().trim()
                val email = editTextEmail.text.toString().trim()
                val password = editTextPassword.text.toString().trim()
                val confirmPassword = editTextConfrimPassword.text.toString().trim()

                if (validateInputs(name, email, password, confirmPassword)) {
                    if (latitude == null || longitude == null) {
                        Toast.makeText(this@RegisterActivityUser, "Silakan pilih lokasi terlebih dahulu", Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    doRegister(name, email, password, confirmPassword)
                }
            }

            textViewLogin.setOnClickListener {
                startActivity(Intent(this@RegisterActivityUser, LoginActivityUser::class.java))
                finish()
            }

            // trigger pemilihan lokasi (tambahkan button baru jika belum ada)
            btnPickLocation.setOnClickListener {
                val intent = Intent(this@RegisterActivityUser, MapPickerActivity::class.java)
                startActivityForResult(intent, 1001)
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 1001 && resultCode == RESULT_OK) {
            latitude = data?.getDoubleExtra("lat", 0.0)
            longitude = data?.getDoubleExtra("lng", 0.0)
            Toast.makeText(this, "Lokasi dipilih: $latitude, $longitude", Toast.LENGTH_SHORT).show()
        }
    }

    private fun validateInputs(name: String, email: String, password: String, confirmPassword: String): Boolean {
        binding.apply {
            if (name.isEmpty()) {
                editTextName.error = "Nama tidak boleh kosong"
                return false
            }
            if (email.isEmpty()) {
                editTextEmail.error = "Email tidak boleh kosong"
                return false
            }
            if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                editTextEmail.error = "Format email tidak valid"
                return false
            }
            if (password.isEmpty()) {
                editTextPassword.error = "Password tidak boleh kosong"
                return false
            }
            if (password.length < 8) {
                editTextPassword.error = "Password minimal 8 karakter"
                return false
            }
            if (confirmPassword.isEmpty()) {
                editTextConfrimPassword.error = "Konfirmasi password tidak boleh kosong"
                return false
            }
            if (password != confirmPassword) {
                editTextConfrimPassword.error = "Password tidak cocok"
                return false
            }
            return true
        }
    }

    private fun doRegister(name: String, email: String, password: String, confirmPassword: String) {
        binding.btnRegister.isEnabled = false

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.register(
                    RegisterRequest(
                        name = name,
                        email = email,
                        password = password,
                        password_confirmation = confirmPassword,
                        latitude = latitude!!,
                        longitude = longitude!!
                    )
                )

                withContext(Dispatchers.Main) {
                    binding.btnRegister.isEnabled = true

                    if (response.isSuccessful) {
                        Toast.makeText(this@RegisterActivityUser, "Registrasi berhasil", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this@RegisterActivityUser, LoginActivityUser::class.java))
                        finish()
                    } else {
                        val errorBody = response.errorBody()?.string()
                        val errorMessage = try {
                            JSONObject(errorBody ?: "").optString("errors", "Unknown error")
                        } catch (e: Exception) {
                            "Registrasi gagal: ${response.code()}"
                        }
                        Toast.makeText(this@RegisterActivityUser, errorMessage, Toast.LENGTH_LONG).show()
                        Log.e("Register", "Error Body: $errorBody")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.btnRegister.isEnabled = true
                    Toast.makeText(this@RegisterActivityUser, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e("Register", "Exception: ", e)
                }
            }
        }
    }
}
