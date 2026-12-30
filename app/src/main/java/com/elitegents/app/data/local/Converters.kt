package com.elitegents.app.data.local

import androidx.room.TypeConverter
import com.elitegents.app.core.model.AgentStatus

class Converters {
    @TypeConverter
    fun fromStatus(status: AgentStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): AgentStatus = runCatching {
        AgentStatus.valueOf(value)
    }.getOrDefault(AgentStatus.IDLE)
}
