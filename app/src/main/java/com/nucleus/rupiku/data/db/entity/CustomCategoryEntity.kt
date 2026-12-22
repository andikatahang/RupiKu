package com.nucleus.rupiku.data.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nucleus.rupiku.domain.TransactionType

/** Kategori kustom; dirujuk tabel lain lewat kunci `custom_<id>`. */
@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    // AUTOINCREMENT: id yang sudah dihapus tidak dipakai ulang.
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    /** `Category.key` bawaan pemilik ikon, bukan id drawable, agar tetap valid antar-build. */
    @ColumnInfo(name = "icon_key")
    val iconKey: String,
    val type: TransactionType,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
)
