package com.example.currencyflow.data.repository

import com.example.currencyflow.data.local.CurrencyDao
import com.example.currencyflow.data.local.FavoriteDao
import com.example.currencyflow.data.local.FavoriteEntity
import com.example.currencyflow.data.mapper.toEntities
import com.example.currencyflow.data.mapper.toRates
import com.example.currencyflow.data.remote.CurrencyApi
import com.example.currencyflow.data.remote.CurrencyResponseDto
import com.example.currencyflow.domain.model.CurrencyError
import com.example.currencyflow.domain.model.Outcome
import com.example.currencyflow.domain.model.Rates
import com.example.currencyflow.domain.repository.CurrencyRepository
import com.google.gson.JsonParseException
import com.google.gson.stream.MalformedJsonException
import java.io.EOFException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.Response

class CurrencyRepositoryImpl(
    private val api: CurrencyApi,
    private val currencyDao: CurrencyDao,
    private val favoriteDao: FavoriteDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : CurrencyRepository {
    private val repositoryScope: CoroutineScope
    private val refreshLock: Mutex
    private var lastRefreshResult: Outcome<Unit>?
    override val rates: StateFlow<Rates?>
    override val favorites: StateFlow<Set<String>>

    init {
        repositoryScope = CoroutineScope(SupervisorJob() + ioDispatcher)
        refreshLock = Mutex()
        lastRefreshResult = null
        rates = currencyDao.observeAll()
            .map { it.toRates() }
            .stateIn(repositoryScope, SharingStarted.Eagerly, null)
        favorites = favoriteDao.observeAll()
            .map { it.toSet() }
            .stateIn(repositoryScope, SharingStarted.Eagerly, emptySet())
    }

    override suspend fun refresh(): Outcome<Unit> {
        if (!refreshLock.tryLock()) {
            return refreshLock.withLock {
                lastRefreshResult ?: Outcome.Failure(CurrencyError.NETWORK)
            }
        }

        try {
            lastRefreshResult = null
            val result: Outcome<Unit>
            result = fetchAndSaveRates()
            lastRefreshResult = result
            return result
        } finally {
            refreshLock.unlock()
        }
    }

    private suspend fun fetchAndSaveRates(): Outcome<Unit> {
        return withContext(ioDispatcher) {
            val response: Outcome<Rates>
            response = downloadRates()
            when (response) {
                is Outcome.Failure -> response
                is Outcome.Success -> saveRates(response.value)
            }
        }
    }

    private suspend fun downloadRates(): Outcome<Rates> {
        try {
            val result: Response<CurrencyResponseDto>
            result = api.getRates()
            if (!result.isSuccessful) {
                result.errorBody()?.close()
                return Outcome.Failure(CurrencyError.NETWORK)
            }
            val rates: Rates
            rates = result.body()?.toRates() ?: return Outcome.Failure(CurrencyError.INVALID_DATA)
            return Outcome.Success(rates)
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
    }

    private suspend fun saveRates(rates: Rates): Outcome<Unit> {
        return try {
            currencyDao.replaceAll(rates.toEntities())
            Outcome.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Outcome.Failure(CurrencyError.STORAGE)
        }
    }

    override suspend fun setFavorite(code: String, enabled: Boolean): Outcome<Unit> {
        return try {
            withContext(ioDispatcher) {
                if (currencyDao.getByCode(code) == null) {
                    return@withContext Outcome.Failure(CurrencyError.INVALID_DATA)
                }
                if (enabled) {
                    favoriteDao.insert(FavoriteEntity(code))
                } else {
                    favoriteDao.delete(code)
                }
                Outcome.Success(Unit)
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
