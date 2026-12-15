package com.nucleus.rupiku.ui.category

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.ui.model.CategoryUsageUi

data class CategoryUiState(val used: List<CategoryUsageUi>) {
    val unused: List<Category> get() = Category.entries.filter { c -> used.none { it.category == c } }
}
