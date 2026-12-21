package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import java.math.BigDecimal
import java.time.LocalDate

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["category"])],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    /** Kunci `Category.key`. Satu kategori boleh memiliki beberapa bajet aktif. */
    val category: String,
    @ColumnInfo(name = "source_asset_id")
    val sourceAssetId: Long? = null,
    @ColumnInfo(name = "source_pocket_id")
    val sourcePocketId: Long? = null,
    @ColumnInfo(name = "limit_type")
    val limitType: LimitType,
    /** Nominal Rupiah (untuk RUPIAH) atau rasio 0 < value <= 1 (untuk VALUE). */
    @ColumnInfo(name = "limit_value")
    val limitValue: BigDecimal,
    /** Batas dalam Rupiah yang dibekukan untuk periode berjalan. */
    @ColumnInfo(name = "limit_amount")
    val limitAmount: Long,
    val period: BudgetPeriodType,
    val repeat: Boolean,
    @ColumnInfo(name = "daily_mode")
    val dailyMode: Boolean,
    val finished: Boolean = false,
    @ColumnInfo(name = "start_date")
    val startDate: LocalDate,
    @ColumnInfo(name = "end_date")
    val endDate: LocalDate,
)
