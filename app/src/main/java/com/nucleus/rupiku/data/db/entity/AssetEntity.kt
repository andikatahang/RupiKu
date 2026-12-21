package com.nucleus.rupiku.data.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val provider: String,
    val source: String,
    val balance: Long,
) {
    companion object {
        const val SOURCE_BANK = "BANK"
        const val SOURCE_EWALLET = "EWALLET"
        const val SOURCE_CASH = "CASH"
    }
}
