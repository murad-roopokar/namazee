package com.namazee.app.data.remote

import com.google.gson.annotations.SerializedName
import com.namazee.app.BuildConfig
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class CountryDto(val id: Int, val name: String, val code: String?, val timezone: String?)
data class DistrictDto(val id: Int, val name: String, val timezone: String?)
data class ListResp<T>(val status: Boolean?, val data: List<T>?)
data class SettingsResp(val status: Boolean?, val data: Map<String, String?>?)

data class PrayerDto(
    val name: String?,
    @SerializedName("jamaat_time") val jamaatTime: String?,
    @SerializedName("silent_start") val silentStart: String?,
    @SerializedName("silent_end") val silentEnd: String?,
    @SerializedName("is_active") val isActive: Boolean?
)
data class ScheduleDto(
    val level: String?,
    val timezone: String?,
    @SerializedName("start_date") val startDate: String?,
    @SerializedName("end_date") val endDate: String?,
    val prayers: List<PrayerDto>?
)
data class ScheduleResp(val status: Boolean?, val schedules: List<ScheduleDto>?)

interface NamazeeApi {
    @GET("countries") suspend fun countries(): ListResp<CountryDto>
    @GET("districts/{id}") suspend fun districts(@Path("id") id: Int): ListResp<DistrictDto>
    @GET("prayer-schedules") suspend fun schedules(
        @Query("country_id") countryId: Int,
        @Query("district_id") districtId: Int?
    ): ScheduleResp
    @GET("settings") suspend fun settings(): SettingsResp
}

object Api {
    val service: NamazeeApi by lazy {
        Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NamazeeApi::class.java)
    }
}
