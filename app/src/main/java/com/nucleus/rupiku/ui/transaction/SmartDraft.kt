package com.nucleus.rupiku.ui.transaction

import com.nucleus.rupiku.ai.CategoryKeywords
import com.nucleus.rupiku.ai.NamedSource
import com.nucleus.rupiku.ai.SourceMatcher
import com.nucleus.rupiku.ai.TransactionDraft
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.model.available
import java.time.LocalDate

/** Mengisi form dari draf suara atau struk. Draf adalah data tidak tepercaya; [TransactionFormUiState.canSave] tetap berlaku. */
fun TransactionFormUiState.withDraft(
    draft: TransactionDraft,
    today: LocalDate,
    spoken: String = "",
): TransactionFormUiState {
    val words = (listOf(spoken, draft.itemName, draft.note) + draft.items.map { it.name }).joinToString(" ")
    // Kategori tidak bergantung pada bajet: nama kustom yang disebut, lalu hasil parser, lalu kata kunci.
    val detected = CategoryKeywords.findCustom(words, draft.type, customCategories)
        ?: draft.category
        ?: CategoryKeywords.find(words, draft.type)
    // Catatan transaksi tersimpan sudah memuat nama produk; pindai ulang tidak boleh menimpanya.
    val keepNote = isEditing && note.isNotBlank()
    val filled = copy(
        type = draft.type,
        category = detected ?: category.takeIf { draft.type == type },
        amount = draft.amount?.takeIf { it > 0 }?.let(KeypadExpression::of) ?: amount,
        note = if (keepNote) note else draft.note.ifBlank { note },
        itemName = if (keepNote) "" else draft.itemName.ifBlank { itemName },
        date = draft.date ?: today,
        source = null,
        target = target.takeIf { draft.type == type },
        receiptUri = draft.receiptUri ?: receiptUri,
        inputSource = draft.inputSource,
    )
    val named = assets.flatMap { asset ->
        listOf(NamedSource(FundSource(asset.id, null), asset.name, null)) +
            asset.pockets.map { NamedSource(FundSource(asset.id, it.id), asset.name, it.name) }
    }
    val source = draft.sourceHint?.let { SourceMatcher.find(it, named)?.source }
        ?: filled.category?.takeIf { filled.type == TransactionType.EXPENSE }?.let { budgetSources[it] }
    return filled.copy(source = source?.let(filled::orFundedPocket) ?: this.source.takeIf { draft.type == type })
}

/** Tak dialokasikan yang tidak cukup diganti kantong pertama di aset itu yang cukup. */
private fun TransactionFormUiState.orFundedPocket(source: FundSource): FundSource {
    if (source.pocketId != null || type == TransactionType.INCOME) return source
    fun isEnough(candidate: FundSource) = assets.available(candidate) + debitCredit(candidate) >= amountValue
    if (isEnough(source)) return source
    return assets.firstOrNull { it.id == source.assetId }
        ?.pockets
        ?.map { FundSource(source.assetId, it.id) }
        ?.firstOrNull(::isEnough)
        ?: source
}
