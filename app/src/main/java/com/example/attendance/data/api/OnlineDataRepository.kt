package com.example.attendance.data.api

import com.example.attendance.data.datastore.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

sealed class ApiResult<out T> {
    data class Success<T>(val data: T, val isLive: Boolean) : ApiResult<T>()
    data class Error(val message: String, val cachedData: String? = null) : ApiResult<Nothing>()
}

class OnlineDataRepository(
    private val preferencesRepository: UserPreferencesRepository
) {
    suspend fun fetchUpcomingHolidays(): ApiResult<String> {
        return try {
            val response = RetrofitClient.service.getPublicHolidays(2026, "TZ")
            if (response.isSuccessful && !response.body().isNullOrEmpty()) {
                val holidays = response.body()!!
                val firstUpcoming = holidays.firstOrNull()
                val summary = if (firstUpcoming != null) {
                    "Next Holiday in TZ: ${firstUpcoming.localName} (${firstUpcoming.date})"
                } else {
                    "Tanzania Public Holidays API Connected (${holidays.size} holidays listed)"
                }
                preferencesRepository.setCachedHolidayInfo(summary)
                ApiResult.Success(summary, isLive = true)
            } else {
                ApiResult.Error("API call failed with code ${response.code()}")
            }
        } catch (e: Exception) {
            // Offline fallback
            ApiResult.Error("Offline: Unable to reach public API (${e.localizedMessage})")
        }
    }

    val cachedHolidayFlow: Flow<String> = preferencesRepository.userSettingsFlow.map { it.cachedHolidayInfo }
}