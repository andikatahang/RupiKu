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

/** Membuang isian draf sebelumnya yang tidak diubah pengguna, supaya data yang tidak terbaca tampil kosong. */
fun TransactionFormUiState.withoutDraft(today: LocalDate): TransactionFormUiState = copy(
    amount = if (DraftField.AMOUNT in drafted) KeypadExpression() else amount,
    category = category.takeUnless { DraftField.CATEGORY in drafted },
    note = if (DraftField.NOTE in drafted) "" else note,
    itemName = if (DraftField.ITEM_NAME in drafted) "" else itemName,
    source = source.takeUnless { DraftField.SOURCE in drafted },
    date = if (DraftField.DATE in drafted) today else date,
    receiptItems = emptyList(),
    drafted = emptySet(),
)

/** Mengisi form dari draf suara atau struk. Draf adalah data tidak tepercaya; [TransactionFormUiState.canSave] tetap berlaku. */
fun TransactionFormUiState.withDraft(
    draft: TransactionDraft,
    today: LocalDate,
    spoken: String = "",
): TransactionFormUiState = withoutDraft(today).fill(draft, spoken)

private fun TransactionFormUiState.fill(draft: TransactionDraft, spoken: String): TransactionFormUiState {
    val said = listOf(spoken, draft.itemName, draft.note)
    val words = (said + draft.items.map { it.name }).joinToString(" ")
    // Kategori tidak bergantung pada bajet: nama kustom yang disebut, lalu hasil parser, lalu kata kunci.
    val detected = CategoryKeywords.findCustom(said.joinToString(" "), draft.type, customCategories)
        ?: draft.category
        ?: CategoryKeywords.find(words, draft.type)
    // Catatan transaksi tersimpan sudah memuat nama produk; pindai ulang tidak boleh menimpanya.
    val keepNote = isEditing && note.isNotBlank()
    val amountRead = draft.amount?.takeIf { it > 0 }
    val filled = copy(
        type = draft.type,
        category = detected ?: category.takeIf { draft.type == type },
        amount = amountRead?.let(KeypadExpression::of) ?: amount,
        note = if (keepNote) note else draft.note.ifBlank { note },
        itemName = if (keepNote) "" else draft.itemName.ifBlank { itemName },
        drafted = buildSet {
            if (amountRead != null) add(DraftField.AMOUNT)
            if (detected != null) add(DraftField.CATEGORY)
            if (!keepNote && draft.note.isNotBlank()) add(DraftField.NOTE)
            if (!keepNote && draft.itemName.isNotBlank()) add(DraftField.ITEM_NAME)
            if (draft.date != null) add(DraftField.DATE)
        },
        date = draft.date ?: date,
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
    if (source == null) return filled.copy(source = this.source.takeIf { draft.type == type })
    return filled.copy(source = filled.orFundedPocket(source), drafted = filled.drafted + DraftField.SOURCE)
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
