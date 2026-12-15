package com.example.currencyflow.data.remote

import retrofit2.Response
import retrofit2.http.GET

fun interface CurrencyApi {
    @GET("daily_json.js")
    suspend fun getRates(): Response<CurrencyResponseDto>
}
