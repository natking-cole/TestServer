package com.example

import kotlinx.serialization.Serializable

@Serializable
data class FriendRequest(
    val userId: Int,
    val friendId: Int,
    val status: String = "PENDING"
) {
}