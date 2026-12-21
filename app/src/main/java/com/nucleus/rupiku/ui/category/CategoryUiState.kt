package com.nucleus.rupiku.ui.category

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.model.CategoryUsageUi

data class CategoryUiState(val used: List<CategoryUsageUi>, val custom: List<Category> = emptyList()) {
    val unused: List<Category> get() = Category.forType(TransactionType.EXPENSE, custom).filter { c -> used.none { it.category == c } }
}
