package com.nucleus.rupiku.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Transaksi menyimpan bajetnya sendiri, dan struk menyimpan barangnya. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "ALTER TABLE `transactions` ADD COLUMN `budget_id` INTEGER " +
                "REFERENCES `budgets`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL",
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_budget_id` ON `transactions` (`budget_id`)")
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `transaction_items` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`transaction_id` INTEGER NOT NULL, `name` TEXT NOT NULL, `quantity` INTEGER NOT NULL, " +
                "`unit_price` INTEGER NOT NULL, FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_transaction_items_transaction_id` ON `transaction_items` (`transaction_id`)",
        )
        // Lebih dari satu bajet cocok: tidak bisa ditebak, pengguna memilihnya lewat Ubah transaksi.
        // GROUP BY wajib ada karena SQLite lama menolak HAVING tanpa itu.
        db.execSQL(
            "UPDATE transactions SET budget_id = (" +
                "SELECT MIN(b.id) FROM budgets b WHERE b.category = transactions.category " +
                "AND transactions.date BETWEEN b.start_date AND b.end_date " +
                "GROUP BY b.category HAVING COUNT(*) = 1) WHERE type = 'EXPENSE'",
        )
    }
}

/** Bajet tidak lagi terikat sumber dana dan tidak pernah selesai. Periode yang sudah lewat dimajukan oleh `refreshPeriods`. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Batas persentase butuh saldo sumber, jadi dibekukan menjadi Rupiah sebesar batas periode berjalan.
        db.execSQL(
            "UPDATE budgets SET limit_type = 'RUPIAH', limit_value = CAST(limit_amount AS TEXT) WHERE limit_type = 'VALUE'",
        )
        db.execSQL("UPDATE budgets SET source_asset_id = NULL, source_pocket_id = NULL, repeat = 1, finished = 0")
    }
}
