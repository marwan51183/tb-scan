package com.example.data.local

import com.example.data.model.ReminderItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ReminderRepository(private val reminderDao: ReminderDao) {

    val allReminders: Flow<List<ReminderItem>> = reminderDao.observeAllReminders()
        .map { entities -> entities.map { it.toDomain() } }

    suspend fun getEnabledReminders(): List<ReminderItem> =
        reminderDao.getEnabledRemindersOnce().map { it.toDomain() }

    suspend fun getById(id: Long): ReminderItem? =
        reminderDao.getReminderById(id)?.toDomain()

    suspend fun insert(item: ReminderItem): Long =
        reminderDao.insertReminder(ReminderEntity.fromDomain(item))

    suspend fun update(item: ReminderItem) =
        reminderDao.updateReminder(ReminderEntity.fromDomain(item))

    suspend fun delete(item: ReminderItem) =
        reminderDao.deleteReminder(ReminderEntity.fromDomain(item))
}
