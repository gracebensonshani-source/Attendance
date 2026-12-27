package com.example.attendance.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.attendance.data.api.OnlineDataRepository
import com.example.attendance.data.datastore.UserPreferencesRepository
import com.example.attendance.data.datastore.UserSettings
import com.example.attendance.data.firebase.FirebaseSyncManager
import com.example.attendance.data.local.AppDatabase
import com.example.attendance.data.local.AttendanceRecord
import com.example.attendance.data.local.ScheduleItem
import com.example.attendance.worker.ScheduleReminderWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AttendanceViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val attendanceDao = db.attendanceDao()
    private val scheduleDao = db.scheduleDao()
    val preferencesRepository = UserPreferencesRepository(application)
    private val onlineRepository = OnlineDataRepository(preferencesRepository)
    private val firebaseSyncManager = FirebaseSyncManager(attendanceDao)

    val userSettings: StateFlow<UserSettings> = preferencesRepository.userSettingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = UserSettings()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow("ALL")
    val statusFilter: StateFlow<String> = _statusFilter.asStateFlow()

    val allRecords: StateFlow<List<AttendanceRecord>> = combine(
        attendanceDao.getAllRecords(),
        _searchQuery,
        _statusFilter
    ) { records, query, filter ->
        records.filter { record ->
            val matchesSearch = query.isEmpty() ||
                    record.participantName.contains(query, ignoreCase = true) ||
                    record.subjectOrSession.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                "PRESENT" -> record.status == AttendanceRecord.STATUS_PRESENT
                "ABSENT" -> record.status == AttendanceRecord.STATUS_ABSENT
                "LATE" -> record.status == AttendanceRecord.STATUS_LATE
                else -> true
            }

            matchesSearch && matchesFilter
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val schedules: StateFlow<List<ScheduleItem>> = scheduleDao.getAllSchedules().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _syncMessage = MutableStateFlow<String?>(null)
    val syncMessage: StateFlow<String?> = _syncMessage.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _holidayApiResult = MutableStateFlow<String>("Loading...")
    val holidayApiResult: StateFlow<String> = _holidayApiResult.asStateFlow()

    init {
        fetchOnlineHolidays()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(filter: String) {
        _statusFilter.value = filter
    }

    fun addAttendanceRecord(
        name: String,
        subject: String,
        status: String = AttendanceRecord.STATUS_PRESENT,
        method: String = AttendanceRecord.METHOD_MANUAL,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val record = AttendanceRecord(
                participantName = name.ifBlank { "Participant" },
                subjectOrSession = subject.ifBlank { "General" },
                status = status,
                method = method,
                notes = notes,
                syncedToCloud = false
            )
            attendanceDao.insert(record)
            // Attempt background sync if online
            syncWithFirebase()
        }
    }

    fun deleteAttendanceRecord(record: AttendanceRecord) {
        viewModelScope.launch {
            attendanceDao.delete(record)
        }
    }

    fun clearAllRecords() {
        viewModelScope.launch {
            attendanceDao.clearAll()
        }
    }

    fun addScheduleItem(title: String, time: String, dayOfWeek: String, location: String, reminderEnabled: Boolean) {
        viewModelScope.launch {
            val item = ScheduleItem(
                title = title.ifBlank { "Class Session" },
                time = time.ifBlank { "09:00 AM" },
                dayOfWeek = dayOfWeek,
                location = location,
                reminderEnabled = reminderEnabled
            )
            scheduleDao.insert(item)

            if (reminderEnabled) {
                ScheduleReminderWorker.scheduleOneTimeReminder(
                    context = getApplication(),
                    title = item.title,
                    timeStr = item.time,
                    delaySeconds = 10 // Trigger reminder notification after 10 seconds for demo/test
                )
            }
        }
    }

    fun deleteScheduleItem(item: ScheduleItem) {
        viewModelScope.launch {
            scheduleDao.delete(item)
        }
    }

    fun updateTheme(theme: String) {
        viewModelScope.launch {
            preferencesRepository.setTheme(theme)
        }
    }

    fun updateLanguage(language: String) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
        }
    }

    fun updateBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setBiometricEnabled(enabled)
        }
    }

    fun updateUserProfile(name: String, role: String) {
        viewModelScope.launch {
            preferencesRepository.setUserProfile(name, role)
        }
    }

    fun fetchOnlineHolidays() {
        viewModelScope.launch {
            val result = onlineRepository.fetchUpcomingHolidays()
            when (result) {
                is com.example.attendance.data.api.ApiResult.Success -> {
                    _holidayApiResult.value = result.data
                }
                is com.example.attendance.data.api.ApiResult.Error -> {
                    val cached = userSettings.value.cachedHolidayInfo
                    _holidayApiResult.value = "$cached (Offline Mode)"
                }
            }
        }
    }

    fun syncWithFirebase() {
        viewModelScope.launch {
            _isSyncing.value = true
            val result = firebaseSyncManager.syncUnsyncedRecords()
            if (result.isSuccess) {
                val count = result.getOrDefault(0)
                _syncMessage.value = if (count > 0) "Synced $count records with Firebase" else "All records up to date"
            } else {
                _syncMessage.value = "Offline Mode: Saved locally on device"
            }
            _isSyncing.value = false
        }
    }

    fun exportRecordsToCsv(context: Context) {
        viewModelScope.launch {
            val records = allRecords.value
            if (records.isEmpty()) {
                Toast.makeText(context, "No records to export", Toast.LENGTH_SHORT).show()
                return@launch
            }

            try {
                val file = File(context.cacheDir, "attendance_report_${System.currentTimeMillis()}.csv")
                val writer = FileWriter(file)
                writer.append("ID,Participant,Subject/Session,Status,Method,Timestamp,Notes\n")

                val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                for (rec in records) {
                    val dateStr = sdf.format(Date(rec.timestamp))
                    writer.append("${rec.id},\"${rec.participantName}\",\"${rec.subjectOrSession}\",${rec.status},${rec.method},\"$dateStr\",\"${rec.notes}\"\n")
                }
                writer.flush()
                writer.close()

                val uri: Uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )

                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "Digital Attendance Report")
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Export Attendance CSV"))
            } catch (e: Exception) {
                Toast.makeText(context, "Error exporting CSV: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}