package com.sinagastore.app.presentation.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.domain.model.InitialAccountBalance
import com.sinagastore.app.domain.model.StoreInitialization
import com.sinagastore.app.domain.model.StoreInitializationResult
import com.sinagastore.app.domain.repository.StoreRepository
import com.sinagastore.app.domain.usecase.InitializeStoreUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class StoreSetupViewModel @Inject constructor(
    private val storeRepository: StoreRepository,
    private val initializeStoreUseCase: InitializeStoreUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(StoreSetupUiState())

    val uiState: StateFlow<StoreSetupUiState> =
        _uiState.asStateFlow()

    init {
        checkStoreStatus()
    }

    fun checkStoreStatus() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isChecking = true,
                    hasLoadError = false,
                    errorMessage = null
                )
            }

            try {
                val initialized =
                    storeRepository.isStoreInitialized()

                if (initialized) {
                    _uiState.update {
                        it.copy(
                            isChecking = false,
                            isInitialized = true
                        )
                    }

                    return@launch
                }

                val accounts = storeRepository.getAccounts()

                _uiState.update {
                    it.copy(
                        accounts = accounts,
                        isChecking = false,
                        isInitialized = false,
                        hasLoadError = false
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isChecking = false,
                        hasLoadError = true,
                        errorMessage = exception.message
                            ?: "Gagal memuat data toko."
                    )
                }
            }
        }
    }

    fun onStoreNameChange(value: String) {
        _uiState.update {
            it.copy(
                storeName = value,
                storeNameError = null,
                errorMessage = null
            )
        }
    }

    fun onStartDateChange(date: LocalDate) {
        _uiState.update {
            it.copy(
                startDate = date,
                dateError = null,
                errorMessage = null
            )
        }
    }

    fun onZoneChange(zone: String) {
        val selectedZone = ZoneId.of(zone)
        val today = LocalDate.now(selectedZone)

        _uiState.update {
            it.copy(
                zone = zone,
                startDate = if (it.startDate.isAfter(today)) {
                    today
                } else {
                    it.startDate
                },
                dateError = null,
                errorMessage = null
            )
        }
    }

    fun onOpeningBalanceChange(
        accountId: Long,
        value: String
    ) {
        if (value.length > 15) return

        if (value.any { it !in '0'..'9' }) return

        _uiState.update {
            it.copy(
                openingBalances = it.openingBalances +
                        (accountId to value),
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _uiState.update {
            it.copy(errorMessage = null)
        }
    }

    fun saveStore() {
        val state = _uiState.value

        if (
            state.isSaving ||
            state.isChecking ||
            state.isInitialized ||
            state.hasLoadError
        ) {
            return
        }

        val name = state.storeName.trim()

        val nameError = when {
            name.isBlank() ->
                "Nama toko wajib diisi."

            name.length > 100 ->
                "Nama toko maksimal 100 karakter."

            else -> null
        }

        val today = LocalDate.now(ZoneId.of(state.zone))

        val dateError = if (state.startDate.isAfter(today)) {
            "Tanggal mulai tidak boleh melebihi hari ini."
        } else {
            null
        }

        if (nameError != null || dateError != null) {
            _uiState.update {
                it.copy(
                    storeNameError = nameError,
                    dateError = dateError
                )
            }

            return
        }

        val balances = state.accounts
            .filter { it.openingBalance == null }
            .mapNotNull { account ->
                val input = state.openingBalances[account.id]

                if (input.isNullOrBlank()) {
                    null
                } else {
                    InitialAccountBalance(
                        accountId = account.id,
                        amount = input.toLong()
                    )
                }
            }

        val initialization = StoreInitialization(
            name = name,
            startDay = state.startDate.toString(),
            zone = state.zone,
            openingBalances = balances
        )

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            when (
                val result = initializeStoreUseCase(initialization)
            ) {
                StoreInitializationResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            isInitialized = true,
                            errorMessage = null
                        )
                    }
                }

                is StoreInitializationResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage = result.message
                        )
                    }
                }
            }
        }
    }
}