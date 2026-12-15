package com.example.currencyflow.data.repository

import com.example.currencyflow.data.mapper.toRates
import com.example.currencyflow.data.remote.CurrencyApi
import com.example.currencyflow.domain.model.*
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.EOFException
import java.io.IOException

class CurrencyRepositoryImpl(private val api: CurrencyApi) : CurrencyRepository {
    private val current = MutableStateFlow<Rates?>(null)
    private val selected = MutableStateFlow(emptySet<String>())
    override val rates = current.asStateFlow()
    override val favorites = selected.asStateFlow()

    private val lock = Mutex()
    private var lastResult: Outcome<Unit>? = null

    override suspend fun refresh(): Outcome<Unit> {
        if (!lock.tryLock()) {
            return lock.withLock { lastResult ?: loadRates() }
        }
        try {
            lastResult = null
            return loadRates().also { lastResult = it }
        } finally {
            lock.unlock()
        }
    }

    private suspend fun loadRates(): Outcome<Unit> {
        val invalid = Outcome.Failure(CurrencyError.INVALID_DATA)
        return try {
            val response = api.getRates()
            if (!response.isSuccessful) {
                response.errorBody()?.close()
                return Outcome.Failure(CurrencyError.NETWORK)
            }
            current.value = response.body()?.toRates() ?: return invalid
            Outcome.Success(Unit)
        } catch (e: JsonParseException) {
            invalid
        } catch (e: MalformedJsonException) {
            invalid
        } catch (e: EOFException) {
            invalid
        } catch (e: NumberFormatException) {
            invalid
        } catch (e: IOException) {
            Outcome.Failure(CurrencyError.NETWORK)
        }
    }

    override suspend fun setFavorite(code: String, enabled: Boolean): Outcome<Unit> {
        if (current.value?.currencies?.any { it.code == code } != true) {
            return Outcome.Failure(CurrencyError.INVALID_DATA)
        }
        selected.update { if (enabled) it + code else it - code }
        return Outcome.Success(Unit)
    }
}
