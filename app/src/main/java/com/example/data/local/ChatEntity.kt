package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sender: String, // "user" or "baby_ai"
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val language: String = "en" // "en" or "hi"
)
