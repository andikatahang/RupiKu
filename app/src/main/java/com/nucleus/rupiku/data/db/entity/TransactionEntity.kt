package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import java.time.LocalDate

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = BudgetEntity::class,
            parentColumns = ["id"],
            childColumns = ["budget_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["date"]),
        Index(value = ["category"]),
        Index(value = ["asset_id"]),
        Index(value = ["pocket_id"]),
        Index(value = ["budget_id"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: TransactionType,
    val amount: Long,
    val date: LocalDate,
    /** Epoch millis saat transaksi disimpan, terpisah dari [date] yang bisa diubah pengguna; dasar hitungan streak. */
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    val note: String,
    /** Kunci `Category.key`; null hanya untuk pindah dana. */
    val category: String?,
    @ColumnInfo(name = "asset_id")
    val assetId: Long,
    @ColumnInfo(name = "pocket_id")
    val pocketId: Long? = null,
    @ColumnInfo(name = "to_asset_id")
    val toAssetId: Long? = null,
    @ColumnInfo(name = "to_pocket_id")
    val toPocketId: Long? = null,
    @ColumnInfo(name = "receipt_uri")
    val receiptUri: String? = null,
    @ColumnInfo(name = "input_source")
    val inputSource: InputSource = InputSource.MANUAL,
    /** Satu-satunya bajet yang terpotong transaksi ini; null = tanpa bajet. */
    @ColumnInfo(name = "budget_id")
    val budgetId: Long? = null,
)
