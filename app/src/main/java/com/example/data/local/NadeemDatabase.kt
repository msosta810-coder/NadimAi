package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TaskEntity::class, CommandHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class NadeemDatabase : RoomDatabase() {
    abstract fun nadeemDao(): NadeemDao

    companion object {
        @Volatile
        private var INSTANCE: NadeemDatabase? = null

        fun getInstance(context: Context): NadeemDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NadeemDatabase::class.java,
                    "nadeem_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
