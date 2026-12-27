package com.example.attendance.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_records")
data class AttendanceRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val participantName: String,
    val subjectOrSession: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = STATUS_PRESENT, // PRESENT, ABSENT, LATE
    val method: String = METHOD_MANUAL, // QR_SCAN, MANUAL
    val notes: String = "",
    val syncedToCloud: Boolean = false
) {
    companion object {
        const val STATUS_PRESENT = "PRESENT"
        const val STATUS_ABSENT = "ABSENT"
        const val STATUS_LATE = "LATE"

        const val METHOD_QR = "QR_SCAN"
        const val METHOD_MANUAL = "MANUAL"
    }
}