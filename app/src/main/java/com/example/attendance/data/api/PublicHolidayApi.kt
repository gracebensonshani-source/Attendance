package com.example.attendance.data.api

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path

data class PublicHolidayDto(
    val date: String,
    val localName: String,
    val name: String,
    val countryCode: String,
    val global: Boolean
)

interface PublicHolidayService {
    @GET("api/v3/PublicHolidays/{year}/{countryCode}")
    suspend fun getPublicHolidays(
        @Path("year") year: Int = 2026,
        @Path("countryCode") countryCode: String = "TZ"
    ): Response<List<PublicHolidayDto>>
}

object RetrofitClient {
    private const val BASE_URL = "https://date.nager.at/"

    val service: PublicHolidayService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PublicHolidayService::class.java)
    }
}