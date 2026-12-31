package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "command_history")
data class CommandHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userInput: String,
    val assistantReply: String,
    val actionType: String,
    val actionLabel: String,
    val generatedContent: String = "",
    val targetParam: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
