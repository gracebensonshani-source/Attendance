package com.example.attendance.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {

    @Query("SELECT * FROM attendance_records ORDER BY timestamp DESC")
    fun getAllRecords(): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE participantName LIKE '%' || :query || '%' OR subjectOrSession LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchRecords(query: String): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE timestamp >= :startOfDay AND timestamp <= :endOfDay ORDER BY timestamp DESC")
    fun getTodayRecords(startOfDay: Long, endOfDay: Long): Flow<List<AttendanceRecord>>

    @Query("SELECT * FROM attendance_records WHERE syncedToCloud = 0")
    suspend fun getUnsyncedRecords(): List<AttendanceRecord>

    @Query("SELECT COUNT(*) FROM attendance_records WHERE status = 'PRESENT'")
    fun getPresentCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM attendance_records WHERE status = 'ABSENT'")
    fun getAbsentCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM attendance_records WHERE status = 'LATE'")
    fun getLateCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: AttendanceRecord): Long

    @Update
    suspend fun update(record: AttendanceRecord)

    @Delete
    suspend fun delete(record: AttendanceRecord)

    @Query("DELETE FROM attendance_records")
    suspend fun clearAll()
}