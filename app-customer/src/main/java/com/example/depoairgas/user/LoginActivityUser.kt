package com.example.depoairgas.user

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.depoairgas.databinding.ActivityLoginUserBinding
import com.example.depoairgas.user.models.LoginRequest
import com.example.depoairgas.user.models.LoginResponse
import com.example.depoairgas.user.network.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import android.util.Log

class LoginActivityUser : AppCompatActivity() {
    private lateinit var binding: ActivityLoginUserBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginUserBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Jika token sudah ada, langsung pindah ke MainActivityUser
        val sharedPref = getSharedPreferences("MyApp", MODE_PRIVATE)
        val token = sharedPref.getString("user_token", null)
        if (!token.isNullOrEmpty()) {
            RetrofitClient.setToken(token)
            startActivity(Intent(this, MainActivityUser::class.java))
            finish()
        }

        setupViews()
    }

    private fun setupViews() {
        binding.apply {
            btnLogin.setOnClickListener {
                val email = editTextEmail.text.toString().trim()
                val password = editTextPassword.text.toString().trim()

                if (validateInputs(email, password)) {
                    doLogin(email, password)
                }
            }

            textViewRegister.setOnClickListener {
                startActivity(Intent(this@LoginActivityUser, RegisterActivityUser::class.java))
                finish()
            }
        }
    }

    private fun validateInputs(email: String, password: String): Boolean {
        binding.apply {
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
            return true
        }
    }

    private fun doLogin(email: String, password: String) {
        binding.btnLogin.isEnabled = false // Disable button while processing

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val response = RetrofitClient.apiService.login(
                    LoginRequest(email = email, password = password)
                )

                withContext(Dispatchers.Main) {
                    binding.btnLogin.isEnabled = true

                    if (response.isSuccessful) {
                        response.body()?.let { loginResponse: LoginResponse ->
                            // Simpan token dan data user ke SharedPreferences
                            saveUserData(
                                token = loginResponse.access_token,
                                userId = loginResponse.user.id.toLong(), // Ubah ke Long jika diperlukan
                                userEmail = loginResponse.user.email
                            )

                            // Set token untuk RetrofitClient
                            RetrofitClient.setToken(loginResponse.access_token)

                            Toast.makeText(this@LoginActivityUser, "Login berhasil", Toast.LENGTH_SHORT).show()
                            startActivity(Intent(this@LoginActivityUser, MainActivityUser::class.java))
                            finish()
                        }
                    } else {
                        val errorBody = response.errorBody()?.string()
                        val errorMessage = try {
                            JSONObject(errorBody ?: "").optString("message", "Unknown error")
                        } catch (e: Exception) {
                            "Login gagal: ${response.code()}"
                        }
                        Toast.makeText(this@LoginActivityUser, errorMessage, Toast.LENGTH_LONG).show()
                        Log.e("Login", "Error Body: $errorBody")
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    binding.btnLogin.isEnabled = true
                    Toast.makeText(this@LoginActivityUser, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                    Log.e("Login", "Exception: ", e)
                }
            }
        }
    }

    // Fungsi untuk menyimpan token dan data user ke SharedPreferences
    private fun saveUserData(token: String, userId: Long, userEmail: String) {
        val sharedPref = getSharedPreferences("MyApp", MODE_PRIVATE)
        with(sharedPref.edit()) {
            putString("user_token", token)
            putLong("user_id", userId)
            putString("user_email", userEmail)
            apply()
        }
    }
}
