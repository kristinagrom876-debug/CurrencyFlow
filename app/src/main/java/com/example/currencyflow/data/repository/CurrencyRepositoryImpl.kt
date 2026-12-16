package com.example.currencyflow.data.repository

import com.example.currencyflow.data.local.CurrencyDao
import com.example.currencyflow.data.local.FavoriteDao
import com.example.currencyflow.data.local.FavoriteEntity
import com.example.currencyflow.data.mapper.toEntities
import com.example.currencyflow.data.mapper.toRates
import com.example.currencyflow.data.remote.CurrencyApi
import com.example.currencyflow.domain.model.CurrencyError
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.EOFException
import java.io.IOException

class CurrencyRepositoryImpl(
    private val api: CurrencyApi,
    private val currencyDao: CurrencyDao,
    private val favoriteDao: FavoriteDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    autoRefresh: Boolean = true
) : CurrencyRepository {
    private val repositoryScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    private val refreshLock = Mutex()
    private var lastRefreshResult: Outcome<Unit>? = null

    override val rates: StateFlow<Rates?> = currencyDao.observeAll()
        .map { it.toRates() }
        .stateIn(repositoryScope, SharingStarted.Eagerly, null)

    override val favorites: StateFlow<Set<String>> = favoriteDao.observeAll()
        .map { it.toSet() }
        .stateIn(repositoryScope, SharingStarted.Eagerly, emptySet())

    init {
        if (autoRefresh) {
            repositoryScope.launch { refresh() }
        }
    }

    override suspend fun refresh(): Outcome<Unit> {
        if (!refreshLock.tryLock()) {
            return refreshLock.withLock {
                lastRefreshResult ?: Outcome.Failure(CurrencyError.NETWORK)
            }
        }

        try {
            lastRefreshResult = null
            val result = fetchAndSaveRates()
            lastRefreshResult = result
            return result
        } finally {
            refreshLock.unlock()
        }
    }

    private suspend fun fetchAndSaveRates(): Outcome<Unit> {
        val response = try {
            withContext(ioDispatcher) {
                val result = api.getRates()
                if (!result.isSuccessful) {
                    result.errorBody()?.close()
                    return@withContext Outcome.Failure(CurrencyError.NETWORK)
                }
                val rates = result.body()?.toRates()
                    ?: return@withContext Outcome.Failure(CurrencyError.INVALID_DATA)
                if (!rates.isValid()) {
                    return@withContext Outcome.Failure(CurrencyError.INVALID_DATA)
                }
                Outcome.Success(rates)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: JsonParseException) {
            return Outcome.Failure(CurrencyError.INVALID_DATA)
        } catch (e: MalformedJsonException) {
            return Outcome.Failure(CurrencyError.INVALID_DATA)
        } catch (e: EOFException) {
            return Outcome.Failure(CurrencyError.INVALID_DATA)
        } catch (e: IllegalArgumentException) {
            return Outcome.Failure(CurrencyError.INVALID_DATA)
        } catch (e: IOException) {
            return Outcome.Failure(CurrencyError.NETWORK)
        } catch (e: Exception) {
            return Outcome.Failure(CurrencyError.NETWORK)
        }

        return when (response) {
            is Outcome.Failure -> response
            is Outcome.Success -> try {
                withContext(ioDispatcher) {
                    currencyDao.replaceAll(response.value.toEntities())
                }
                Outcome.Success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Outcome.Failure(CurrencyError.STORAGE)
            }
        }
    }

    private fun Rates.isValid(): Boolean {
        if (currencies.isEmpty()) return false
        if (currencies.map { it.code }.toSet().size != currencies.size) return false
        val rub = currencies.singleOrNull { it.code == "RUB" } ?: return false
        return rub.rubPerUnit.compareTo(java.math.BigDecimal.ONE) == 0 &&
            currencies.all { it.rubPerUnit.signum() > 0 }
    }

    override suspend fun setFavorite(code: String, enabled: Boolean): Outcome<Unit> {
        return try {
            withContext(ioDispatcher) {
                if (currencyDao.getByCode(code) == null) {
                    Outcome.Failure(CurrencyError.INVALID_DATA)
                } else {
                    if (enabled) {
                        favoriteDao.insert(FavoriteEntity(code))
                    } else {
                        favoriteDao.delete(code)
                    }
                    Outcome.Success(Unit)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(CurrencyError.STORAGE)
        }
    }

    fun close() {
        repositoryScope.cancel()
    }
}
