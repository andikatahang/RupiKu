package com.nucleus.rupiku.ai

import com.nucleus.rupiku.domain.FundSource

data class NamedSource(val source: FundSource, val assetName: String, val pocketName: String?)

object SourceMatcher {
    private const val PLACEHOLDER = "sumber dana"

    /** Null jika tidak ada yang cocok atau cocoknya lebih dari satu. */
    fun find(text: String, sources: List<NamedSource>): NamedSource? {
        val byAsset = sources.filter { mentions(text, it.assetName) }.mostSpecific { it.assetName }
        val byBoth = byAsset.filter { mentions(text, it.pocketName) }.mostSpecific { it.pocketName }
        if (byBoth.isNotEmpty()) return byBoth.singleOrNull()
        if (byAsset.isNotEmpty()) return byAsset.singleOrNull { it.pocketName == null }
        return sources.singleOrNull { mentions(text, it.pocketName) }
    }

    /** Mengganti nama aset dan kantong dengan "sumber dana" sebelum teks dikirim ke Gemini. */
    fun redact(text: String, sources: List<NamedSource>): String {
        // Semua posisi dikumpulkan dari teks asli dulu (FR-034): nama yang bertumpuk tidak menyisakan potongan,
        // dan "sumber dana" hasil penggantian tidak kena lagi oleh aset bernama "DANA".
        val ranges = sources.flatMap { listOf(it.assetName, it.pocketName) }
            .mapNotNull(::nameRegex)
            .flatMap { regex -> regex.findAll(text).map { it.groups[1]!!.range } }
            .sortedBy { it.first }
        val result = StringBuilder()
        var end = 0
        var start = -1
        for (range in ranges) {
            if (start >= 0 && range.first < end) {
                end = maxOf(end, range.last + 1)
                continue
            }
            if (start >= 0) result.append(PLACEHOLDER)
            result.append(text, end, range.first)
            start = range.first
            end = range.last + 1
        }
        if (start >= 0) result.append(PLACEHOLDER)
        return result.append(text.substring(end)).toString()
    }

    /** "BCA Syariah" mengalahkan "BCA" yang ikut cocok karena menjadi bagian namanya. */
    private fun List<NamedSource>.mostSpecific(name: (NamedSource) -> String?): List<NamedSource> = filter { source ->
        none { !name(it).equals(name(source), ignoreCase = true) && mentions(name(it).orEmpty(), name(source)) }
    }

    private fun mentions(text: String, name: String?): Boolean = nameRegex(name)?.containsMatchIn(text) == true

    /**
     * Nama sebagai kata utuh, boleh berakhiran -ku/-mu/-nya ("BCAku"). Batasnya lookaround, bukan \b, supaya
     * nama seperti "C++" tetap cocok; seluruhnya lookahead supaya posisi yang bertumpuk ikut ditemukan.
     */
    private fun nameRegex(name: String?): Regex? {
        val words = name.orEmpty().split(Regex("""\s+""")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return null
        val pattern = words.joinToString("""\s+""") { Regex.escape(it) }
        return Regex(
            """(?<![\p{L}\p{N}])(?=($pattern)(?:nya|ku|mu)?(?![\p{L}\p{N}]))""",
            RegexOption.IGNORE_CASE,
        )
    }
}
