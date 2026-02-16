package com.example.learnign.model

data class UserDetails(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val profileImage: String? = null,
    val createdAt: Long = 0L,
    val isPremium: Boolean = false
)
