package com.nucleus.rupiku.data.db

import androidx.room.TypeConverter
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class Converters {
    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.format(DateTimeFormatter.ISO_LOCAL_DATE)

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) }

    @TypeConverter
    fun fromTransactionType(value: TransactionType?): String? = value?.name

    @TypeConverter
    fun toTransactionType(value: String?): TransactionType? = value?.let(TransactionType::valueOf)

    @TypeConverter
    fun fromInputSource(value: InputSource?): String? = value?.name

    @TypeConverter
    fun toInputSource(value: String?): InputSource? = value?.let(InputSource::valueOf)

    @TypeConverter
    fun fromLimitType(value: LimitType?): String? = value?.name

    @TypeConverter
    fun toLimitType(value: String?): LimitType? = value?.let(LimitType::valueOf)

    @TypeConverter
    fun fromBudgetPeriodType(value: BudgetPeriodType?): String? = value?.name

    @TypeConverter
    fun toBudgetPeriodType(value: String?): BudgetPeriodType? = value?.let(BudgetPeriodType::valueOf)

    @TypeConverter
    fun fromBillingPeriod(value: BillingPeriod?): String? = value?.name

    @TypeConverter
    fun toBillingPeriod(value: String?): BillingPeriod? = value?.let(BillingPeriod::valueOf)

    @TypeConverter
    fun fromBigDecimal(value: BigDecimal?): String? = value?.toPlainString()

    @TypeConverter
    fun toBigDecimal(value: String?): BigDecimal? = value?.let(::BigDecimal)
}
