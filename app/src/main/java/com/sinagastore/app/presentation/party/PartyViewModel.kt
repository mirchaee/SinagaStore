package com.sinagastore.app.presentation.party

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sinagastore.app.data.local.entity.PartyEntity
import com.sinagastore.app.data.local.entity.PartyRole
import com.sinagastore.app.data.repository.DuplicatePartyPhoneException
import com.sinagastore.app.data.repository.PartyInUseException
import com.sinagastore.app.data.repository.PartyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PartyViewModel @Inject constructor(
    private val repository: PartyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        PartyUiState()
    )

    val uiState: StateFlow<PartyUiState> =
        _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadParties()
    }

    fun loadParties() {
        loadJob?.cancel()

        _uiState.update {
            it.copy(
                isLoading = true,
                loadFailed = false,
                errorMessage = null
            )
        }

        loadJob = viewModelScope.launch {
            repository.observeAllParties()
                .catch {
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            loadFailed = true,
                            errorMessage =
                                "Gagal memuat data kontak."
                        )
                    }
                }
                .collect { parties ->
                    _uiState.update { state ->
                        state.copy(
                            parties = parties,
                            isLoading = false,
                            loadFailed = false
                        )
                    }
                }
        }
    }

    fun onSearchChange(value: String) {
        _uiState.update {
            it.copy(searchQuery = value)
        }
    }

    fun onFilterChange(filter: PartyFilter) {
        _uiState.update {
            it.copy(selectedFilter = filter)
        }
    }

    fun onSortChange(sort: PartySort) {
        _uiState.update {
            it.copy(selectedSort = sort)
        }
    }

    fun resetFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedFilter = PartyFilter.ALL,
                selectedSort = PartySort.NAME_ASC
            )
        }
    }

    fun openAddDialog(
        defaultRole: PartyRole
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                selectedParty = null,
                name = "",
                phone = "",
                role = defaultRole,
                showFormDialog = true,
                nameError = null,
                phoneError = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun openEditDialog(
        party: PartyEntity
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                selectedParty = party,
                name = party.name,
                phone = party.phone.orEmpty(),
                role = party.role,
                showFormDialog = true,
                nameError = null,
                phoneError = null,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeFormDialog() {
        if (_uiState.value.isSaving) return

        _uiState.update {
            it.copy(
                selectedParty = null,
                showFormDialog = false,
                name = "",
                phone = "",
                nameError = null,
                phoneError = null,
                errorMessage = null
            )
        }
    }

    fun onNameChange(value: String) {
        _uiState.update {
            it.copy(
                name = value,
                nameError = null,
                errorMessage = null
            )
        }
    }

    fun onPhoneChange(value: String) {
        _uiState.update {
            it.copy(
                phone = value,
                phoneError = null,
                errorMessage = null
            )
        }
    }

    fun onRoleChange(value: PartyRole) {
        _uiState.update {
            it.copy(
                role = value,
                errorMessage = null
            )
        }
    }

    private fun validate(
        state: PartyUiState
    ): Boolean {
        val nameError = when {
            state.name.isBlank() ->
                "Nama wajib diisi."

            state.name.trim().length > 150 ->
                "Nama maksimal 150 karakter."

            else -> null
        }

        val phoneError = when {
            state.phone.isBlank() -> null

            !state.phone.matches(
                Regex("^\\+?[0-9]+$")
            ) -> "Nomor telepon tidak valid."

            else -> null
        }

        _uiState.update {
            it.copy(
                nameError = nameError,
                phoneError = phoneError
            )
        }

        return nameError == null &&
                phoneError == null
    }

    fun saveParty() {
        val state = _uiState.value

        if (state.isProcessing) return
        if (!state.showFormDialog) return
        if (!validate(state)) return

        _uiState.update {
            it.copy(
                isSaving = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                val selected = state.selectedParty

                val message = if (selected == null) {
                    repository.addParty(
                        name = state.name,
                        phone = state.phone,
                        role = state.role
                    )

                    "${state.name.trim()} berhasil ditambahkan."
                } else {
                    repository.updateParty(
                        partyId = selected.id,
                        name = state.name,
                        phone = state.phone,
                        role = state.role
                    )

                    "${state.name.trim()} berhasil diperbarui."
                }

                _uiState.update {
                    it.copy(
                        isSaving = false,
                        showFormDialog = false,
                        selectedParty = null,
                        name = "",
                        phone = "",
                        nameError = null,
                        phoneError = null,
                        errorMessage = null,
                        successMessage = message
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: DuplicatePartyPhoneException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        phoneError = exception.message
                    )
                }

            } catch (exception: IllegalArgumentException) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = exception.message
                            ?: "Data kontak tidak valid."
                    )
                }

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage =
                            "Gagal menyimpan data kontak."
                    )
                }
            }
        }
    }

    fun openDeleteDialog(
        party: PartyEntity
    ) {
        if (_uiState.value.isProcessing) return

        _uiState.update {
            it.copy(
                partyToDelete = party,
                showDeleteDialog = true,
                errorMessage = null,
                successMessage = null
            )
        }
    }

    fun closeDeleteDialog() {
        if (_uiState.value.isDeleting) return

        _uiState.update {
            it.copy(
                partyToDelete = null,
                showDeleteDialog = false
            )
        }
    }

    fun deleteParty() {
        val state = _uiState.value

        if (state.isProcessing) return

        val party = state.partyToDelete ?: return

        _uiState.update {
            it.copy(
                isDeleting = true,
                errorMessage = null,
                successMessage = null
            )
        }

        viewModelScope.launch {
            try {
                repository.deleteParty(
                    partyId = party.id
                )

                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        partyToDelete = null,
                        successMessage =
                            "${party.name} berhasil dihapus."
                    )
                }

            } catch (exception: CancellationException) {
                throw exception

            } catch (exception: PartyInUseException) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        partyToDelete = null,
                        errorMessage = exception.message
                    )
                }

            } catch (exception: Exception) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        showDeleteDialog = false,
                        partyToDelete = null,
                        errorMessage =
                            "Gagal menghapus kontak."
                    )
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(
                errorMessage = null,
                successMessage = null
            )
        }
    }
}