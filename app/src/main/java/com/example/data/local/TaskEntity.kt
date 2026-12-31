package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String = "",
    val isCompleted: Boolean = false,
    val isReminder: Boolean = false,
    val reminderTimeLabel: String = "",
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val isHighPriority: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
