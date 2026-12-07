package com.example.chatapp

data class User(
    val uid: String = "",
    val name: String = "",
    val email: String = "",
    val lastMessage: String = "No messages yet"
)