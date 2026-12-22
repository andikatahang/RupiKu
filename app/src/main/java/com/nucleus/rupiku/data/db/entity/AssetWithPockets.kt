package com.nucleus.rupiku.data.db.entity

import androidx.room.Embedded
import androidx.room.Relation

data class AssetWithPockets(
    @Embedded val asset: AssetEntity,
    @Relation(parentColumn = "id", entityColumn = "asset_id") val pockets: List<PocketEntity>,
) {
    val unallocated: Long get() = asset.balance - pockets.sumOf { it.balance }
}
