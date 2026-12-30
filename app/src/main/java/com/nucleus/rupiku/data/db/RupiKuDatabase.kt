package com.nucleus.rupiku.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.nucleus.rupiku.data.db.dao.AssetDao
import com.nucleus.rupiku.data.db.dao.BudgetDao
import com.nucleus.rupiku.data.db.dao.ChatMessageDao
import com.nucleus.rupiku.data.db.dao.CustomCategoryDao
import com.nucleus.rupiku.data.db.dao.PocketDao
import com.nucleus.rupiku.data.db.dao.SubscriptionDao
import com.nucleus.rupiku.data.db.dao.TransactionDao
import com.nucleus.rupiku.data.db.entity.AssetEntity
import com.nucleus.rupiku.data.db.entity.BudgetEntity
import com.nucleus.rupiku.data.db.entity.ChatMessageEntity
import com.nucleus.rupiku.data.db.entity.CustomCategoryEntity
import com.nucleus.rupiku.data.db.entity.PocketEntity
import com.nucleus.rupiku.data.db.entity.SubscriptionEntity
import com.nucleus.rupiku.data.db.entity.TransactionEntity
import com.nucleus.rupiku.data.db.entity.TransactionItemEntity

@Database(
    entities = [
        AssetEntity::class,
        PocketEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        SubscriptionEntity::class,
        ChatMessageEntity::class,
        CustomCategoryEntity::class,
        TransactionItemEntity::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class RupiKuDatabase : RoomDatabase() {
    abstract fun assetDao(): AssetDao
    abstract fun pocketDao(): PocketDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun subscriptionDao(): SubscriptionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun customCategoryDao(): CustomCategoryDao

    companion object {
        const val DATABASE_NAME = "rupiku.db"

        fun build(context: Context): RupiKuDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                RupiKuDatabase::class.java,
                DATABASE_NAME,
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    }
}
