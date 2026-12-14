package com.sinagastore.app.presentation.preview

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sinagastore.app.core.util.CurrencyFormatter
import com.sinagastore.app.ui.component.SinagaButton
import com.sinagastore.app.ui.component.SinagaButtonType
import com.sinagastore.app.ui.component.SinagaCard
import com.sinagastore.app.ui.component.SinagaFieldType
import com.sinagastore.app.ui.component.SinagaSummaryCard
import com.sinagastore.app.ui.component.SinagaSummaryType
import com.sinagastore.app.ui.component.SinagaTextField
import com.sinagastore.app.ui.theme.SinagaStoreTheme
import com.sinagastore.app.ui.theme.SinagaTheme

@Composable
fun DesignSystemScreen(
    isDarkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var productName by rememberSaveable {
        mutableStateOf("")
    }

    var productPrice by rememberSaveable {
        mutableStateOf("")
    }

    var productStock by rememberSaveable {
        mutableStateOf("")
    }

    var searchQuery by rememberSaveable {
        mutableStateOf("")
    }

    var notes by rememberSaveable {
        mutableStateOf("")
    }

    var showValidation by rememberSaveable {
        mutableStateOf(false)
    }

    val price = productPrice.toLongOrNull()
    val stock = productStock.toLongOrNull()

    val isFormValid = productName.isNotBlank() &&
            price != null &&
            price > 0 &&
            stock != null &&
            stock >= 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Sinaga Store",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Pratinjau desain aplikasi",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        SinagaCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Mode Gelap",
                        style = MaterialTheme.typography.titleSmall
                    )

                    Text(
                        text = if (isDarkMode) "Aktif" else "Tidak aktif",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Switch(
                    checked = isDarkMode,
                    onCheckedChange = onDarkModeChange
                )
            }
        }

        PreviewSectionTitle(
            title = "Ringkasan Hari Ini"
        )

        SinagaCard(
            containerColor = MaterialTheme.colorScheme.primary,
            contentPadding = 22.dp,
            elevation = 0.dp
        ) {
            Text(
                text = "Total Omzet Hari Ini",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimary
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = CurrencyFormatter.format(2450000L),
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(16.dp))

            HorizontalDivider(
                color = MaterialTheme.colorScheme.onPrimary.copy(
                    alpha = 0.25f
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "48 transaksi penjualan",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }

        SinagaSummaryCard(
            title = "Pemasukan Kas",
            value = CurrencyFormatter.format(1850000L),
            subtitle = "Total uang masuk hari ini",
            type = SinagaSummaryType.INCOME
        )

        SinagaSummaryCard(
            title = "Pengeluaran Kas",
            value = CurrencyFormatter.format(450000L),
            subtitle = "Total uang keluar hari ini",
            type = SinagaSummaryType.EXPENSE
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SinagaSummaryCard(
                title = "Total Produk",
                value = "548",
                subtitle = "Barang terdaftar",
                type = SinagaSummaryType.INFO,
                modifier = Modifier.weight(1f)
            )

            SinagaSummaryCard(
                title = "Stok Menipis",
                value = "12",
                subtitle = "Perlu diperiksa",
                type = SinagaSummaryType.WARNING,
                modifier = Modifier.weight(1f)
            )
        }

        PreviewSectionTitle(
            title = "Pencarian Barang"
        )

        SinagaTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
            },
            label = "Cari barang",
            placeholder = "Nama atau kode barang",
            type = SinagaFieldType.SEARCH
        )

        PreviewSectionTitle(
            title = "Formulir Barang"
        )

        SinagaCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SinagaTextField(
                    value = productName,
                    onValueChange = {
                        productName = it
                    },
                    label = "Nama barang",
                    placeholder = "Contoh: Indomie Goreng",
                    type = SinagaFieldType.TEXT,
                    errorMessage = if (
                        showValidation && productName.isBlank()
                    ) {
                        "Nama barang wajib diisi"
                    } else {
                        null
                    }
                )

                SinagaTextField(
                    value = productPrice,
                    onValueChange = {
                        productPrice = it
                    },
                    label = "Harga jual",
                    placeholder = "0",
                    type = SinagaFieldType.CURRENCY,
                    errorMessage = if (
                        showValidation &&
                        (price == null || price <= 0)
                    ) {
                        "Harga jual harus lebih dari nol"
                    } else {
                        null
                    }
                )

                SinagaTextField(
                    value = productStock,
                    onValueChange = {
                        productStock = it
                    },
                    label = "Jumlah stok",
                    placeholder = "0",
                    type = SinagaFieldType.NUMBER,
                    errorMessage = if (
                        showValidation &&
                        (stock == null || stock < 0)
                    ) {
                        "Jumlah stok wajib diisi"
                    } else {
                        null
                    }
                )

                SinagaTextField(
                    value = notes,
                    onValueChange = {
                        notes = it
                    },
                    label = "Catatan",
                    placeholder = "Tambahkan catatan barang",
                    type = SinagaFieldType.MULTILINE
                )

                SinagaButton(
                    text = "Simpan Barang",
                    onClick = {
                        showValidation = true

                        if (isFormValid) {
                            Toast.makeText(
                                context,
                                "Formulir valid. Data belum disimpan.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )

                SinagaButton(
                    text = "Kosongkan Formulir",
                    type = SinagaButtonType.SECONDARY,
                    onClick = {
                        productName = ""
                        productPrice = ""
                        productStock = ""
                        notes = ""
                        showValidation = false
                    }
                )
            }
        }

        PreviewSectionTitle(
            title = "Variasi Tombol"
        )

        SinagaCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SinagaButton(
                    text = "Tambah Transaksi",
                    onClick = {
                        Toast.makeText(
                            context,
                            "Tombol utama ditekan",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                SinagaButton(
                    text = "Batalkan",
                    type = SinagaButtonType.SECONDARY,
                    onClick = {
                        Toast.makeText(
                            context,
                            "Tombol sekunder ditekan",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                SinagaButton(
                    text = "Hapus Barang",
                    type = SinagaButtonType.DANGER,
                    onClick = {
                        Toast.makeText(
                            context,
                            "Simulasi hapus barang",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                SinagaButton(
                    text = "Lihat Semua",
                    type = SinagaButtonType.TEXT,
                    onClick = {
                        Toast.makeText(
                            context,
                            "Lihat semua ditekan",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )

                SinagaButton(
                    text = "Tombol Nonaktif",
                    enabled = false,
                    onClick = {}
                )

                SinagaButton(
                    text = "Simpan",
                    isLoading = true,
                    onClick = {}
                )
            }
        }

        PreviewSectionTitle(
            title = "Palet Warna"
        )

        SinagaCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PreviewColorItem(
                    title = "Primary",
                    color = MaterialTheme.colorScheme.primary
                )

                PreviewColorItem(
                    title = "Secondary",
                    color = MaterialTheme.colorScheme.secondary
                )

                PreviewColorItem(
                    title = "Pemasukan",
                    color = SinagaTheme.colors.income
                )

                PreviewColorItem(
                    title = "Pengeluaran",
                    color = SinagaTheme.colors.expense
                )

                PreviewColorItem(
                    title = "Peringatan",
                    color = SinagaTheme.colors.warning
                )

                PreviewColorItem(
                    title = "Informasi",
                    color = SinagaTheme.colors.info
                )
            }
        }

        PreviewSectionTitle(
            title = "Tipografi"
        )

        SinagaCard {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Rp 1.500.000",
                    style = MaterialTheme.typography.displaySmall
                )

                Text(
                    text = "Judul Halaman",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = "Judul Bagian",
                    style = MaterialTheme.typography.titleMedium
                )

                Text(
                    text = "Indomie Goreng",
                    style = MaterialTheme.typography.titleSmall
                )

                Text(
                    text = "Informasi utama mengenai barang.",
                    style = MaterialTheme.typography.bodyMedium
                )

                Text(
                    text = "Informasi tambahan dan keterangan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "LABEL",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        HorizontalDivider()

        Text(
            text = "Sinaga Store • Design System v1.0",
            modifier = Modifier.align(Alignment.CenterHorizontally),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun PreviewSectionTitle(
    title: String
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun PreviewColorItem(
    title: String,
    color: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Preview(
    name = "Light Mode",
    showBackground = true
)
@Composable
private fun DesignSystemLightPreview() {
    SinagaStoreTheme(darkTheme = false) {
        DesignSystemScreen(
            isDarkMode = false,
            onDarkModeChange = {}
        )
    }
}

@Preview(
    name = "Dark Mode",
    showBackground = true
)
@Composable
private fun DesignSystemDarkPreview() {
    SinagaStoreTheme(darkTheme = true) {
        DesignSystemScreen(
            isDarkMode = true,
            onDarkModeChange = {}
        )
    }
}