package com.sinagastore.app.navigation

enum class SinagaDestination(
    val route: String,
    val title: String,
    val isBottomBar: Boolean = false
) {
    DASHBOARD(
        route = "dashboard",
        title = "Beranda",
        isBottomBar = true
    ),

    INVENTORY(
        route = "inventory",
        title = "Inventaris",
        isBottomBar = true
    ),

    TRANSACTION(
        route = "transaction",
        title = "Transaksi",
        isBottomBar = true
    ),

    REPORT(
        route = "report",
        title = "Laporan",
        isBottomBar = true
    ),

    MORE(
        route = "more",
        title = "Lainnya",
        isBottomBar = true
    ),

    SALE(
        route = "sale",
        title = "Catat Penjualan"
    ),

    PURCHASE(
        route = "purchase",
        title = "Catat Pembelian"
    ),

    EXPENSE(
        route = "expense",
        title = "Biaya Operasional"
    ),

    PERSONAL_WITHDRAWAL(
        route = "personal_withdrawal",
        title = "Pengambilan Pribadi"
    ),

    CAPITAL(
        route = "capital",
        title = "Setoran Modal"
    ),

    RECEIVABLE(
        route = "receivable",
        title = "Piutang Pelanggan"
    ),

    PAYABLE(
        route = "payable",
        title = "Utang Pemasok"
    ),

    TRANSACTION_HISTORY(
        route = "transaction_history",
        title = "Riwayat Transaksi"
    ),

    ADD_PRODUCT(
        route = "add_product",
        title = "Tambah Barang"
    ),

    CATEGORY(
        route = "category",
        title = "Kategori Barang"
    ),

    UNIT(
        route = "unit",
        title = "Satuan Barang"
    ),

    STOCK_OPNAME(
        route = "stock_opname",
        title = "Stok Opname"
    ),

    CUSTOMER(
        route = "customer",
        title = "Pelanggan"
    ),

    SUPPLIER(
        route = "supplier",
        title = "Pemasok"
    ),

    AUDIT(
        route = "audit",
        title = "Audit Toko"
    ),

    PERIOD_LOCK(
        route = "period_lock",
        title = "Tutup Buku"
    ),

    BACKUP(
        route = "backup",
        title = "Backup dan Restore"
    ),

    SETTINGS(
        route = "settings",
        title = "Pengaturan"
    ),

    RETURN(
        route = "return",
        title = "Retur Barang"
    ),

    DESIGN_SYSTEM(
        route = "design_system",
        title = "Design System"
    );

    companion object {
        val bottomBarDestinations: List<SinagaDestination>
            get() = entries.filter { it.isBottomBar }

        fun fromRoute(route: String?): SinagaDestination? {
            return entries.find { it.route == route }
        }
    }
}