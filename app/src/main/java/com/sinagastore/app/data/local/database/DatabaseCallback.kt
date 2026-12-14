package com.sinagastore.app.data.local.database

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DatabaseCallback @Inject constructor() : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)

        installTriggers(db)
        insertInitialCategories(db)
        insertInitialUnits(db)
        insertInitialAccounts(db)
    }

    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)

        installTriggers(db)
    }

    private fun installTriggers(db: SupportSQLiteDatabase) {
        createPeriodLockTriggers(db)
        createDailyRevenueTriggers(db)
        createStoreTriggers(db)
        createAuditLogTriggers(db)
    }

    private fun createPeriodLockTriggers(
        db: SupportSQLiteDatabase
    ) {
        val tables = mapOf(
            "document" to "@.day",

            "cash_move" to "@.day",

            "item" to """
                (
                    SELECT day
                    FROM document
                    WHERE id = @.doc_id
                )
            """.trimIndent(),

            "stock_move" to """
                (
                    SELECT d.day
                    FROM document AS d
                    INNER JOIN item AS i
                        ON i.doc_id = d.id
                    WHERE i.id = @.item_id
                )
            """.trimIndent()
        )

        val operations = mapOf(
            "INSERT" to listOf("NEW"),
            "UPDATE" to listOf("OLD", "NEW"),
            "DELETE" to listOf("OLD")
        )

        tables.forEach { (table, dateExpression) ->
            operations.forEach { (operation, references) ->

                val condition = references.joinToString(" OR ") { reference ->
                    val expression = dateExpression.replace(
                        "@",
                        reference
                    )

                    "$expression BETWEEN first_day AND last_day"
                }

                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS lock_${table}_$operation
                    BEFORE $operation ON $table
                    WHEN EXISTS(
                        SELECT 1
                        FROM period_lock
                        WHERE reopened_ms IS NULL
                        AND ($condition)
                    )
                    BEGIN
                        SELECT RAISE(
                            ABORT,
                            'Periode transaksi sudah dikunci.'
                        );
                    END
                    """.trimIndent()
                )
            }
        }
    }

    private fun createDailyRevenueTriggers(
        db: SupportSQLiteDatabase
    ) {
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS daily_insert
            BEFORE INSERT ON document
            WHEN NEW.kind = 'DAILY'
            AND EXISTS(
                SELECT 1
                FROM document
                WHERE day = NEW.day
                AND kind = 'DAILY'
            )
            BEGIN
                SELECT RAISE(
                    ABORT,
                    'Omzet harian sudah tersedia pada tanggal ini.'
                );
            END
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS daily_update
            BEFORE UPDATE ON document
            WHEN NEW.kind = 'DAILY'
            AND EXISTS(
                SELECT 1
                FROM document
                WHERE day = NEW.day
                AND kind = 'DAILY'
                AND id != OLD.id
            )
            BEGIN
                SELECT RAISE(
                    ABORT,
                    'Omzet harian sudah tersedia pada tanggal ini.'
                );
            END
            """.trimIndent()
        )
    }

    private fun createStoreTriggers(
        db: SupportSQLiteDatabase
    ) {
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS store_single_insert
            BEFORE INSERT ON store
            WHEN NEW.id != 1
            BEGIN
                SELECT RAISE(
                    ABORT,
                    'Hanya satu profil toko yang diperbolehkan.'
                );
            END
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS store_single_update
            BEFORE UPDATE ON store
            WHEN NEW.id != 1
            BEGIN
                SELECT RAISE(
                    ABORT,
                    'ID profil toko tidak dapat diubah.'
                );
            END
            """.trimIndent()
        )
    }

    private fun createAuditLogTriggers(
        db: SupportSQLiteDatabase
    ) {
        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS audit_log_no_update
            BEFORE UPDATE ON audit_log
            BEGIN
                SELECT RAISE(
                    ABORT,
                    'Riwayat audit tidak dapat diubah.'
                );
            END
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TRIGGER IF NOT EXISTS audit_log_no_delete
            BEFORE DELETE ON audit_log
            BEGIN
                SELECT RAISE(
                    ABORT,
                    'Riwayat audit tidak dapat dihapus.'
                );
            END
            """.trimIndent()
        )
    }

    private fun insertInitialCategories(
        db: SupportSQLiteDatabase
    ) {
        val categories = listOf(
            "Sembako",
            "Rokok",
            "Mi Instan",
            "Minuman",
            "Makanan Ringan",
            "Bumbu Dapur",
            "Produk Susu",
            "Perawatan Diri",
            "Kebutuhan Rumah Tangga",
            "Perlengkapan Bayi",
            "Obat dan Kesehatan",
            "Lainnya"
        )

        categories.forEach { name ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO category(name)
                VALUES (?)
                """.trimIndent(),
                arrayOf<Any>(name)
            )
        }
    }

    private fun insertInitialUnits(
        db: SupportSQLiteDatabase
    ) {
        val units = listOf(
            "Pcs",
            "Bungkus",
            "Dus",
            "Botol",
            "Sachet",
            "Renteng",
            "Batang",
            "Pak",
            "Gram",
            "Kilogram",
            "Liter",
            "Mililiter",
            "Kaleng",
            "Lusin",
            "Karung",
            "Slop",
            "Kotak",
            "Gelas",
            "Roll",
            "Bal",
            "Karton",
            "Butir"
        )

        units.forEach { name ->
            db.execSQL(
                """
                INSERT OR IGNORE INTO unit(name)
                VALUES (?)
                """.trimIndent(),
                arrayOf<Any>(name)
            )
        }
    }

    private fun insertInitialAccounts(
        db: SupportSQLiteDatabase
    ) {
        db.execSQL(
            """
            INSERT OR IGNORE INTO account(
                name,
                opening,
                opened_ms
            )
            VALUES (?, NULL, NULL)
            """.trimIndent(),
            arrayOf<Any>("Laci Kasir")
        )
    }
}