package com.example.currencyflow.data.remote

import com.google.gson.annotations.SerializedName
import java.math.BigDecimal

data class CurrencyResponseDto(
    @SerializedName("Date") val date: String?,
    @SerializedName("Valute") val currencies: Map<String, CurrencyDto?>?
)

data class CurrencyDto(
    @SerializedName("CharCode") val code: String?,
    @SerializedName("Name") val name: String?,
    @SerializedName("Nominal") val nominal: Int?,
    @SerializedName("Value") val value: BigDecimal?
)
