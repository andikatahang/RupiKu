package com.nucleus.rupiku.data.repository

import com.nucleus.rupiku.data.db.dao.CustomCategoryDao
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.prefs.UserPreferencesRepository
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock

/** Kategori kustom dan urutan kartu di halaman Kategori. */
class CategoryRepository(
    private val dao: CustomCategoryDao,
    private val prefs: UserPreferencesRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    val custom: Flow<List<Category>> = dao.observeAll().map { entities -> entities.map { it.toCategory() } }

    val order: Flow<List<String>> = prefs.preferences.map { it.categoryOrder }

    /** Melempar IllegalArgumentException jika Category.validateCustomName menolak nama. */
    suspend fun add(name: String, icon: Category, type: TransactionType): Category {
        require(type != TransactionType.TRANSFER) { "Pindah dana tidak punya kategori" }
        val existing = Category.entries + dao.getAll().map { it.toCategory() }
        val error = Category.validateCustomName(name, existing)
        require(error == null) { "Nama kategori ditolak: $error" }
        val entity = CustomCategoryEntity(name = name.trim(), iconKey = icon.key, type = type, createdAt = clock.millis())
        return entity.copy(id = dao.insert(entity)).toCategory()
    }

    suspend fun saveOrder(keys: List<String>) = prefs.setCategoryOrder(keys)

    private fun CustomCategoryEntity.toCategory(): Category =
        Category.custom(id, name, Category.fromKey(iconKey) ?: Category.LAINNYA, type)
}
