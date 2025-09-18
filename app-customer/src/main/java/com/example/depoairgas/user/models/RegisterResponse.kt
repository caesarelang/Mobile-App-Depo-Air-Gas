package com.example.depoairgas.user.models

data class RegisterResponse(
    val message: String,
    val token: String
)
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val password_confirmation: String,
    val latitude: Double,
    val longitude: Double
)
