package com.elitegents.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        AgentEntity::class,
        TaskEntity::class,
        ExecutionLogEntity::class,
        AgentMemoryEntity::class,
        ChatMessageEntity::class,
        AutomationEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class ElitegentsDatabase : RoomDatabase() {
    abstract fun agentDao(): AgentDao
    abstract fun taskDao(): TaskDao
    abstract fun logDao(): ExecutionLogDao
    abstract fun memoryDao(): AgentMemoryDao
    abstract fun chatDao(): ChatMessageDao
    abstract fun automationDao(): AutomationDao

    companion object {
        @Volatile
        private var INSTANCE: ElitegentsDatabase? = null

        fun getInstance(context: Context): ElitegentsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ElitegentsDatabase::class.java,
                    "elitegents.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
