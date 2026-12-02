package com.example

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val id: Int,
    val password: String
) {
}