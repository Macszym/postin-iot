package com.example.postin.core.network

class ApiRoutes(private val baseUrl: String) {
    val register = "$baseUrl/auth/signup"
    val login = "$baseUrl/auth/signin"
    val refreshTokens = "$baseUrl/auth/refresh"
}