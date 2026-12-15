package com.nucleus.rupiku.ui.sample

import androidx.compose.runtime.mutableStateListOf
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.PocketDraft
import com.nucleus.rupiku.ui.model.PocketUi

/** Penyimpanan aset sementara di memori untuk Fase 1 (sebelum Room & ViewModel di Fase 2–4). */
object SampleAssetStore {
    val assets = mutableStateListOf<AssetUi>().apply { addAll(SampleData.assets) }

    fun find(assetId: Long): AssetUi? = assets.firstOrNull { it.id == assetId }

    fun addAsset(name: String, source: AssetSource, balance: Long): AssetUi {
        val nextId = (assets.maxOfOrNull { it.id } ?: 0L) + 1L
        val created = AssetUi(
            id = nextId,
            name = name.trim(),
            source = source,
            balance = balance,
            pockets = emptyList(),
        )
        assets.add(created)
        return created
    }

    fun updatePockets(assetId: Long, drafts: List<PocketDraft>): AssetUi? {
        val index = assets.indexOfFirst { it.id == assetId }
        if (index < 0) return null
        val current = assets[index]
        var nextPocketId = (assets.flatMap { it.pockets }.maxOfOrNull { it.id } ?: (assetId * 10L)) + 1L
        val pockets = drafts.map { draft ->
            PocketUi(
                id = draft.id ?: nextPocketId++,
                name = draft.name.trim(),
                balance = draft.amount,
            )
        }
        val updated = current.copy(pockets = pockets)
        assets[index] = updated
        return updated
    }
}
