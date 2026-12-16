package com.example.currencyflow.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    val name: String,
    val nominal: Int,
    val rubPerUnit: String,
    val rateDate: String
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val code: String
)
