package com.sinagastore.app.presentation.party

import com.sinagastore.app.data.local.entity.PartyEntity
import com.sinagastore.app.data.local.entity.PartyRole

enum class PartyFilter(
    val label: String
) {
    ALL("Semua"),
    SINGLE_ROLE("Satu Peran"),
    BOTH("Dua Peran"),
    WITH_PHONE("Ada Telepon"),
    WITHOUT_PHONE("Tanpa Telepon")
}

enum class PartySort(
    val label: String
) {
    NAME_ASC("Nama A-Z"),
    NAME_DESC("Nama Z-A"),
    NEWEST("Terbaru"),
    OLDEST("Terlama")
}

fun PartyRole.displayLabel(): String {
    return when (this) {
        PartyRole.CUSTOMER -> "Pelanggan"
        PartyRole.SUPPLIER -> "Pemasok"
        PartyRole.BOTH -> "Pelanggan dan Pemasok"
    }
}

data class PartyUiState(
    val parties: List<PartyEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: PartyFilter = PartyFilter.ALL,
    val selectedSort: PartySort = PartySort.NAME_ASC,

    val selectedParty: PartyEntity? = null,
    val partyToDelete: PartyEntity? = null,

    val name: String = "",
    val phone: String = "",
    val role: PartyRole = PartyRole.CUSTOMER,

    val showFormDialog: Boolean = false,
    val showDeleteDialog: Boolean = false,

    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val loadFailed: Boolean = false,

    val nameError: String? = null,
    val phoneError: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null
) {
    val isEditing: Boolean
        get() = selectedParty != null

    val isProcessing: Boolean
        get() = isSaving || isDeleting

    val totalCustomers: Int
        get() = parties.count {
            it.role == PartyRole.CUSTOMER ||
                    it.role == PartyRole.BOTH
        }

    val totalSuppliers: Int
        get() = parties.count {
            it.role == PartyRole.SUPPLIER ||
                    it.role == PartyRole.BOTH
        }

    val totalBoth: Int
        get() = parties.count {
            it.role == PartyRole.BOTH
        }

    fun partiesByRole(
        pageRole: PartyRole
    ): List<PartyEntity> {
        return parties.filter {
            it.role == pageRole ||
                    it.role == PartyRole.BOTH
        }
    }

    fun filteredParties(
        pageRole: PartyRole
    ): List<PartyEntity> {
        val keyword = searchQuery.trim()

        val filtered = partiesByRole(pageRole)
            .filter { party ->
                val localPhone = party.phone
                    ?.replaceFirst(
                        Regex("^\\+62"),
                        "0"
                    )
                    .orEmpty()

                val matchesSearch =
                    keyword.isBlank() ||
                            party.name.contains(
                                keyword,
                                ignoreCase = true
                            ) ||
                            party.phone?.contains(keyword) == true ||
                            localPhone.contains(keyword)

                val matchesFilter = when (selectedFilter) {
                    PartyFilter.ALL -> true

                    PartyFilter.SINGLE_ROLE ->
                        party.role != PartyRole.BOTH

                    PartyFilter.BOTH ->
                        party.role == PartyRole.BOTH

                    PartyFilter.WITH_PHONE ->
                        !party.phone.isNullOrBlank()

                    PartyFilter.WITHOUT_PHONE ->
                        party.phone.isNullOrBlank()
                }

                matchesSearch && matchesFilter
            }

        return when (selectedSort) {
            PartySort.NAME_ASC ->
                filtered.sortedBy {
                    it.name.lowercase()
                }

            PartySort.NAME_DESC ->
                filtered.sortedByDescending {
                    it.name.lowercase()
                }

            PartySort.NEWEST ->
                filtered.sortedByDescending {
                    it.id
                }

            PartySort.OLDEST ->
                filtered.sortedBy {
                    it.id
                }
        }
    }
}