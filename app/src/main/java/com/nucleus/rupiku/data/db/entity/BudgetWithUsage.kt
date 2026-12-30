package com.nucleus.rupiku.data.db.entity

import androidx.room.Embedded

/** [used]: total pengeluaran yang memakai bajet ini di dalam periodenya. */
data class BudgetWithUsage(@Embedded val budget: BudgetEntity, val used: Long)
