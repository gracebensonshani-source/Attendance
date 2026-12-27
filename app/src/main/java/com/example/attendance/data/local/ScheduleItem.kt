package com.example.attendance.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "schedule_items")
data class ScheduleItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val time: String, // e.g. "09:00 AM"
    val dayOfWeek: String, // e.g. "Monday"
    val location: String = "",
    val reminderEnabled: Boolean = true
)