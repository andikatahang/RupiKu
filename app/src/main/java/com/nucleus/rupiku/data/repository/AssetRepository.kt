package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.domain.FundSource
import kotlinx.coroutines.flow.Flow

/** [id] null untuk kantong baru. */
data class PocketInput(val id: Long?, val name: String, val balance: Long)

interface AssetRepository {
    fun observeAssets(): Flow<List<AssetWithPockets>>

    suspend fun addAsset(name: String, provider: String, source: String, balance: Long): Long

    /** Menyimpan seluruh isi Atur kantong; kantong yang tidak ada di [pockets] dihapus. */
    suspend fun savePockets(assetId: Long, pockets: List<PocketInput>)

    /** Saldo kantong, atau bagian Tak dialokasikan jika pocketId null. */
    suspend fun balanceOf(source: FundSource): Long
}
