package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import java.time.LocalDate

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val amount: Long,
    val period: BillingPeriod,
    /** Tanggal jatuh tempo asli (1–31) agar kembali ke tanggal asal setelah bulan pendek. */
    @ColumnInfo(name = "due_day")
    val dueDay: Int,
    @ColumnInfo(name = "next_due_date")
    val nextDueDate: LocalDate,
    /** Kunci `Category.key`. */
    val category: String,
    @ColumnInfo(name = "asset_id")
    val assetId: Long,
    @ColumnInfo(name = "pocket_id")
    val pocketId: Long? = null,
)
