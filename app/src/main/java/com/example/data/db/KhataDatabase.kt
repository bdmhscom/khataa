package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ContactEntity
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.data.model.KvMetaEntity
import com.example.data.model.RecurringEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.WalletEntity

@Database(
  entities = [
    WalletEntity::class,
    AccountEntity::class,
    CategoryEntity::class,
    ContactEntity::class,
    TransactionEntity::class,
    TransferEntity::class,
    DpsPlanEntity::class,
    DpsInstallmentEntity::class,
    RecurringEntity::class,
    KvMetaEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class KhataDatabase : RoomDatabase() {
  abstract fun khataDao(): KhataDao

  companion object {
    @Volatile private var INSTANCE: KhataDatabase? = null

    fun getInstance(context: Context): KhataDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          KhataDatabase::class.java,
          "khata_offline.db",
        )
          .fallbackToDestructiveMigration(true)
          .build()
          .also { INSTANCE = it }
      }
    }
  }
}
