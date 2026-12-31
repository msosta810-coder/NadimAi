package com.example.data.repository

import com.example.data.local.CommandHistoryEntity
import com.example.data.local.NadeemDao
import com.example.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow

class NadeemRepository(private val dao: NadeemDao) {
    val allTasks: Flow<List<TaskEntity>> = dao.observeAllTasks()
    val history: Flow<List<CommandHistoryEntity>> = dao.observeHistory()

    suspend fun getActiveTasksOnce(): List<TaskEntity> = dao.getActiveTasksOnce()

    suspend fun addTask(
        title: String,
        notes: String = "",
        isReminder: Boolean = false,
        reminderTimeLabel: String = "",
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        isHighPriority: Boolean = false
    ): Long {
        return dao.insertTask(
            TaskEntity(
                title = title.trim(),
                notes = notes.trim(),
                isReminder = isReminder,
                reminderTimeLabel = reminderTimeLabel.trim(),
                reminderHour = reminderHour,
                reminderMinute = reminderMinute,
                isHighPriority = isHighPriority
            )
        )
    }

    suspend fun setTaskCompleted(id: Long, completed: Boolean) {
        dao.setTaskCompleted(id, completed)
    }

    suspend fun deleteTask(id: Long) {
        dao.deleteTaskById(id)
    }

    suspend fun saveHistory(
        userInput: String,
        assistantReply: String,
        actionType: String,
        actionLabel: String,
        generatedContent: String = "",
        targetParam: String = ""
    ): Long {
        return dao.insertHistory(
            CommandHistoryEntity(
                userInput = userInput.trim(),
                assistantReply = assistantReply.trim(),
                actionType = actionType,
                actionLabel = actionLabel,
                generatedContent = generatedContent.trim(),
                targetParam = targetParam.trim()
            )
        )
    }

    suspend fun deleteHistoryItem(id: Long) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearHistory() {
        dao.clearHistory()
    }
}
