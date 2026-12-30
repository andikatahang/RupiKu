package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.domain.FundSource
import kotlinx.coroutines.flow.Flow

/** [id] null untuk kantong baru. */
data class PocketInput(val id: Long?, val name: String, val balance: Long)

data class AssetUsage(val transactions: Int, val bills: Int)

interface AssetRepository {
    fun observeAssets(): Flow<List<AssetWithPockets>>

    suspend fun addAsset(name: String, provider: String, source: String, balance: Long): Long

    /** Mengubah nama aset tanpa memengaruhi saldo, kantong, maupun riwayat transaksi. */
    suspend fun renameAsset(assetId: Long, name: String)

    /** Menyimpan seluruh isi Atur kantong; kantong yang tidak ada di [pockets] dihapus. */
    suspend fun savePockets(assetId: Long, pockets: List<PocketInput>)

    /** Yang ikut hilang jika aset dihapus. */
    suspend fun usageOf(assetId: Long): AssetUsage

    /**
     * Permanen: kantong, transaksi (termasuk pindah dana dari dan ke aset ini), dan tagihannya ikut terhapus.
     * Saldo aset lain tidak berubah; bajet yang memakai aset ini tetap ada tanpa sumber dana.
     */
    suspend fun deleteAsset(assetId: Long)

    /** Saldo kantong, atau bagian Tak dialokasikan jika pocketId null. */
    suspend fun balanceOf(source: FundSource): Long
}
