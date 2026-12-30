package com.elitegents.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.elitegents.app.core.model.AgentStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface AgentDao {
    @Query("SELECT * FROM agents ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<AgentEntity>>

    @Query("SELECT * FROM agents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AgentEntity?

    @Query("SELECT COUNT(*) FROM agents")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(agent: AgentEntity): Long

    @Update
    suspend fun update(agent: AgentEntity)

    @Delete
    suspend fun delete(agent: AgentEntity)

    @Query("UPDATE agents SET status = :status WHERE id = :agentId")
    suspend fun updateStatus(agentId: Long, status: AgentStatus)

    @Query("UPDATE agents SET status = :status")
    suspend fun updateAllStatuses(status: AgentStatus)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status, progressMessage = :message, updatedAt = :ts WHERE id = :taskId")
    suspend fun updateState(
        taskId: Long,
        status: AgentStatus,
        message: String,
        ts: Long = System.currentTimeMillis()
    )

    @Query("UPDATE tasks SET status = 'STOPPED', progressMessage = 'Emergency Stop All activated', updatedAt = :ts WHERE status IN ('PLANNING','RUNNING','AWAITING_CONFIRMATION','PAUSED')")
    suspend fun stopAllActive(ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM tasks WHERE status IN ('COMPLETED','STOPPED','FAILED')")
    suspend fun clearFinished()
}

@Dao
interface ExecutionLogDao {
    @Query("SELECT * FROM execution_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecent(): Flow<List<ExecutionLogEntity>>

    @Query("SELECT * FROM execution_logs WHERE taskId = :taskId ORDER BY timestamp ASC")
    fun observeByTask(taskId: Long): Flow<List<ExecutionLogEntity>>

    @Insert
    suspend fun insert(log: ExecutionLogEntity): Long

    @Query("DELETE FROM execution_logs")
    suspend fun clearAll()
}

@Dao
interface AgentMemoryDao {
    @Query("SELECT * FROM agent_memory WHERE agentId = :agentId ORDER BY updatedAt DESC")
    fun observeForAgent(agentId: Long): Flow<List<AgentMemoryEntity>>

    @Query("SELECT * FROM agent_memory WHERE agentId = :agentId")
    suspend fun getForAgent(agentId: Long): List<AgentMemoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(memory: AgentMemoryEntity): Long

    @Delete
    suspend fun delete(memory: AgentMemoryEntity)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE agentId = :agentId ORDER BY timestamp ASC")
    fun observeForAgent(agentId: Long): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE agentId = :agentId")
    suspend fun clearForAgent(agentId: Long)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automations ORDER BY id DESC")
    fun observeAll(): Flow<List<AutomationEntity>>

    @Query("SELECT * FROM automations WHERE isEnabled = 1")
    suspend fun getEnabled(): List<AutomationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(automation: AutomationEntity): Long

    @Update
    suspend fun update(automation: AutomationEntity)

    @Delete
    suspend fun delete(automation: AutomationEntity)
}
