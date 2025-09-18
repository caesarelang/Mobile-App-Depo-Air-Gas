package com.example.depoairgas.user.models


// User.kt
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val email_verified_at: String?,
    val created_at: String,
    val updated_at: String
)

// LoginResponse.kt
data class LoginResponse(
    val message: String,
    val access_token: String,
    val user: User
)

// LoginRequest.kt (untuk kelengkapan)
data class LoginRequest(
    val email: String,
    val password: String
)