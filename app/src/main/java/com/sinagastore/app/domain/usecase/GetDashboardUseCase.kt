package com.sinagastore.app.domain.usecase

import com.sinagastore.app.domain.repository.DashboardAlertData
import com.sinagastore.app.domain.repository.DashboardData
import com.sinagastore.app.domain.repository.DashboardInventoryData
import com.sinagastore.app.domain.repository.DashboardRepository
import com.sinagastore.app.domain.repository.DashboardStoreProfile
import com.sinagastore.app.domain.repository.DashboardTransactionData
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject

class GetDashboardUseCase @Inject constructor(
    private val repository: DashboardRepository
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<DashboardResult> {
        return repository.observeStoreProfile()
            .flatMapLatest { profile ->

                val zone = resolveZone(profile?.zone)

                observeDashboardDate(zone)
                    .flatMapLatest { date ->

                        val day = date.toString()

                        combine(
                            repository.observeDashboard(day),
                            repository.observeRecentTransactions(5),
                            repository.observeInventorySummary(),
                            repository.observeAlerts(),
                            repository.observeReportComplete(day)
                        ) { dashboard, transactions, inventory,
                            alerts, reportComplete ->

                            DashboardResult(
                                profile = profile,
                                dashboard = dashboard,
                                transactions = transactions,
                                inventory = inventory,
                                alerts = alerts,
                                reportComplete = reportComplete,
                                date = date,
                                zone = zone
                            )
                        }
                    }
            }
            .distinctUntilChanged()
    }

    private fun observeDashboardDate(
        zone: ZoneId
    ): Flow<LocalDate> = flow {
        while (true) {
            emit(ZonedDateTime.now(zone).toLocalDate())
            delay(60_000L)
        }
    }.distinctUntilChanged()

    private fun resolveZone(
        zone: String?
    ): ZoneId {
        return if (zone.isNullOrBlank()) {
            ZoneId.systemDefault()
        } else {
            runCatching {
                ZoneId.of(zone)
            }.getOrDefault(ZoneId.systemDefault())
        }
    }
}

data class DashboardResult(
    val profile: DashboardStoreProfile?,
    val dashboard: DashboardData,
    val transactions: List<DashboardTransactionData>,
    val inventory: DashboardInventoryData,
    val alerts: DashboardAlertData,
    val reportComplete: Boolean,
    val date: LocalDate,
    val zone: ZoneId
)