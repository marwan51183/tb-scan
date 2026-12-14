package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.ReminderItem
import com.example.data.model.ReminderRepeat
import com.example.data.model.ReminderType

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val notes: String,
    val type: String,
    val repeatInterval: String,
    val hourOfDay: Int,
    val minute: Int,
    val nextTriggerAtMillis: Long,
    val isEnabled: Boolean,
    val createdAtMillis: Long
) {
    fun toDomain(): ReminderItem = ReminderItem(
        id = id,
        title = title,
        notes = notes,
        type = ReminderType.fromKey(type),
        repeatInterval = ReminderRepeat.fromKey(repeatInterval),
        hourOfDay = hourOfDay,
        minute = minute,
        nextTriggerAtMillis = nextTriggerAtMillis,
        isEnabled = isEnabled,
        createdAtMillis = createdAtMillis
    )

    companion object {
        fun fromDomain(item: ReminderItem): ReminderEntity = ReminderEntity(
            id = item.id,
            title = item.title,
            notes = item.notes,
            type = item.type.key,
            repeatInterval = item.repeatInterval.key,
            hourOfDay = item.hourOfDay,
            minute = item.minute,
            nextTriggerAtMillis = item.nextTriggerAtMillis,
            isEnabled = item.isEnabled,
            createdAtMillis = item.createdAtMillis
        )
    }
}
