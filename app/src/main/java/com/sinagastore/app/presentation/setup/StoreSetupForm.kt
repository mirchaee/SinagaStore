package com.sinagastore.app.presentation.setup

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaTextField
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun StoreSetupForm(
    state: StoreSetupUiState,
    onStoreNameChange: (String) -> Unit,
    onStartDateChange: (LocalDate) -> Unit,
    onZoneChange: (String) -> Unit,
    onBalanceChange: (Long, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val dateFormatter = DateTimeFormatter.ofPattern(
        "EEEE, d MMMM yyyy",
        Locale.forLanguageTag("id-ID")
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        SinagaCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Informasi Toko",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                SinagaTextField(
                    value = state.storeName,
                    onValueChange = onStoreNameChange,
                    label = "Nama toko",
                    placeholder = "Masukkan nama toko",
                    maxLength = 100,
                    enabled = !state.isSaving,
                    errorMessage = state.storeNameError
                )

                Text(
                    text = "Tanggal mulai pencatatan",
                    style = MaterialTheme.typography.titleSmall
                )

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isSaving,
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        val selectedDate = state.startDate

                        val dialog = DatePickerDialog(
                            context,
                            { _, year, month, day ->
                                onStartDateChange(
                                    LocalDate.of(
                                        year,
                                        month + 1,
                                        day
                                    )
                                )
                            },
                            selectedDate.year,
                            selectedDate.monthValue - 1,
                            selectedDate.dayOfMonth
                        )

                        val today = LocalDate.now(
                            ZoneId.of(state.zone)
                        )

                        dialog.datePicker.maxDate = today
                            .atStartOfDay(ZoneId.systemDefault())
                            .toInstant()
                            .toEpochMilli()

                        dialog.show()
                    }
                ) {
                    Text(
                        text = state.startDate.format(dateFormatter),
                        modifier = Modifier.padding(vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                state.dateError?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Zona waktu toko",
                    style = MaterialTheme.typography.titleSmall
                )

                Column(
                    modifier = Modifier.selectableGroup()
                ) {
                    IndonesianTimeZone.entries.forEach { zone ->

                        val selected = state.zone == zone.zoneId

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = selected,
                                    enabled = !state.isSaving,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onZoneChange(zone.zoneId)
                                    }
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(
                                12.dp
                            )
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = null,
                                enabled = !state.isSaving
                            )

                            Text(
                                text = zone.label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        SinagaCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Saldo Awal Usaha",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Masukkan jumlah uang usaha yang tersedia saat ini. Pisahkan terlebih dahulu uang pribadi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.accounts.forEach { account ->

                    val existingBalance = account.openingBalance

                    if (existingBalance == null) {
                        SinagaTextField(
                            value = state.openingBalances[account.id]
                                .orEmpty(),
                            onValueChange = { value ->
                                onBalanceChange(
                                    account.id,
                                    value
                                )
                            },
                            label = account.name,
                            placeholder = "0",
                            type = SinagaFieldType.CURRENCY,
                            enabled = !state.isSaving,
                            supportingText = "Opsional"
                        )
                    } else {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.titleSmall
                        )

                        Text(
                            text = CurrencyFormatter.format(
                                existingBalance
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        SinagaCard(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            elevation = 0.dp
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Belum sempat menghitung saldo?",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Text(
                    text = "Kosongkan kolom saldo jika belum dihitung. Anda tetap dapat mulai mencatat transaksi dan mendata barang secara bertahap.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}