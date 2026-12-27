package com.example.attendance.data.firebase

import android.util.Log
import com.example.attendance.data.local.AttendanceDao
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirebaseSyncManager(
    private val attendanceDao: AttendanceDao
) {
    private val TAG = "FirebaseSyncManager"

    suspend fun syncUnsyncedRecords(): Result<Int> {
        return try {
            val firestore = FirebaseFirestore.getInstance()
            val auth = FirebaseAuth.getInstance()

            if (auth.currentUser == null) {
                try {
                    auth.signInAnonymously().await()
                } catch (e: Exception) {
                    Log.w(TAG, "Firebase auth optional sign-in skipped: ${e.message}")
                }
            }

            val unsyncedList = attendanceDao.getUnsyncedRecords()
            if (unsyncedList.isEmpty()) {
                return Result.success(0)
            }

            var count = 0
            for (record in unsyncedList) {
                val recordMap = hashMapOf(
                    "participantName" to record.participantName,
                    "subjectOrSession" to record.subjectOrSession,
                    "timestamp" to record.timestamp,
                    "status" to record.status,
                    "method" to record.method,
                    "notes" to record.notes,
                    "syncedAt" to System.currentTimeMillis()
                )

                firestore.collection("attendance_records")
                    .document("rec_${record.id}")
                    .set(recordMap)
                    .await()

                attendanceDao.update(record.copy(syncedToCloud = true))
                count++
            }
            Result.success(count)
        } catch (e: Exception) {
            Log.e(TAG, "Firebase Cloud Sync Exception: ${e.message}")
            Result.failure(e)
        }
    }
}