package com.nucleus.rupiku.ai

import com.nucleus.rupiku.data.db.entity.AssetWithPockets
import com.nucleus.rupiku.domain.Category

/**
 * Nama aset, kantong, dan kategori kustom diganti kode sebelum ke Gemini, lalu dikembalikan di HP (FR-034).
 * Aset di luar [allowed] tidak punya kode, jadi namanya tidak pernah bisa muncul di jawaban.
 */
class NameMask(assets: List<AssetWithPockets>, allowed: Set<Long>, custom: List<Category>) {
    private val assetAliases: Map<Long, String>
    private val pocketAliases: Map<Long, String>
    private val categoryAliases = custom.mapIndexed { index, category -> category.key to "KATEGORI${index + 1}" }.toMap()
    private val names: Map<String, String>
    private val replacements: List<Pair<String, String>>

    init {
        val (open, closed) = assets.partition { it.asset.id in allowed }
        assetAliases = open.mapIndexed { index, item -> item.asset.id to "ASET${index + 1}" }.toMap()
        pocketAliases = open.flatMap { item ->
            item.pockets.mapIndexed { index, pocket ->
                pocket.id to "${assetAliases.getValue(item.asset.id)}KANTONG${index + 1}"
            }
        }.toMap()
        val openNames = open.flatMap { item ->
            listOf(item.asset.name to asset(item.asset.id)) + item.pockets.map { it.name to pocket(it.id) }
        } + custom.map { it.label to category(it.key) }
        names = openNames.associate { (name, alias) -> alias to name }
        // Yang diizinkan didahulukan: nama kantong seperti "Utama" bisa ada di beberapa aset.
        replacements = openNames + closed.flatMap { item ->
            (listOf(item.asset.name) + item.pockets.map { it.name }).map { it to CLOSED }
        }
    }

    fun asset(id: Long): String = assetAliases.getValue(id)

    fun pocket(id: Long): String = pocketAliases.getValue(id)

    /** Label kategori bawaan tidak rahasia; yang kustom ditulis pengguna. */
    fun category(key: String): String = Category.fromKey(key)?.label ?: categoryAliases[key] ?: "Kategori lain"

    fun mask(text: String): String = SourceMatcher.replaceNames(text, replacements)

    /** True jika [text] menyebut aset atau kantong yang belum diizinkan. */
    fun mentionsClosed(text: String): Boolean = CLOSED in mask(text)

    fun unmask(text: String): String = ALIAS.replace(text) { names[it.value] ?: it.value }

    private companion object {
        const val CLOSED = "aset tanpa izin"
        val ALIAS = Regex("""ASET\d+(?:KANTONG\d+)?|KATEGORI\d+""")
    }
}
