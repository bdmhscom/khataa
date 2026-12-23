package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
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
import kotlinx.coroutines.flow.Flow

@Dao
interface KhataDao {
  @Query("SELECT * FROM wallets ORDER BY CASE WHEN countryRole = 'home' THEN 0 ELSE 1 END, currencyCode ASC")
  fun observeWallets(): Flow<List<WalletEntity>>

  @Query("SELECT * FROM wallets")
  suspend fun getWalletsOnce(): List<WalletEntity>

  @Query("SELECT COUNT(*) FROM wallets")
  suspend fun walletCount(): Int

  @Query("SELECT * FROM accounts ORDER BY isActive DESC, bankName ASC, name ASC")
  fun observeAccounts(): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts")
  suspend fun getAccountsOnce(): List<AccountEntity>

  @Query("SELECT * FROM categories ORDER BY type ASC, name ASC")
  fun observeCategories(): Flow<List<CategoryEntity>>

  @Query("SELECT * FROM categories")
  suspend fun getCategoriesOnce(): List<CategoryEntity>

  @Query("SELECT * FROM contacts ORDER BY name ASC")
  fun observeContacts(): Flow<List<ContactEntity>>

  @Query("SELECT * FROM contacts")
  suspend fun getContactsOnce(): List<ContactEntity>

  @Query("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC")
  fun observeTransactions(): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions ORDER BY date DESC, createdAt DESC")
  suspend fun getTransactionsOnce(): List<TransactionEntity>

  @Query("SELECT * FROM transfers ORDER BY date DESC, uuid DESC")
  fun observeTransfers(): Flow<List<TransferEntity>>

  @Query("SELECT * FROM transfers ORDER BY date DESC")
  suspend fun getTransfersOnce(): List<TransferEntity>

  @Query("SELECT * FROM dps_plans ORDER BY closed ASC, startDate DESC")
  fun observeDpsPlans(): Flow<List<DpsPlanEntity>>

  @Query("SELECT * FROM dps_plans")
  suspend fun getDpsPlansOnce(): List<DpsPlanEntity>

  @Query("SELECT * FROM dps_installments ORDER BY date DESC")
  fun observeDpsInstallments(): Flow<List<DpsInstallmentEntity>>

  @Query("SELECT * FROM dps_installments ORDER BY date DESC")
  suspend fun getDpsInstallmentsOnce(): List<DpsInstallmentEntity>

  @Query("SELECT * FROM recurring_items ORDER BY isActive DESC, nextDate ASC")
  fun observeRecurring(): Flow<List<RecurringEntity>>

  @Query("SELECT * FROM recurring_items")
  suspend fun getRecurringOnce(): List<RecurringEntity>

  @Query("SELECT * FROM kv_meta")
  fun observeKvMeta(): Flow<List<KvMetaEntity>>

  @Query("SELECT * FROM kv_meta")
  suspend fun getKvMetaOnce(): List<KvMetaEntity>

  @Query("SELECT value FROM kv_meta WHERE key = :key LIMIT 1")
  suspend fun getMetaValue(key: String): String?

  @Upsert suspend fun upsertWallet(wallet: WalletEntity)
  @Upsert suspend fun upsertWallets(wallets: List<WalletEntity>)
  @Delete suspend fun deleteWallet(wallet: WalletEntity)

  @Upsert suspend fun upsertAccount(account: AccountEntity)
  @Upsert suspend fun upsertAccounts(accounts: List<AccountEntity>)
  @Delete suspend fun deleteAccount(account: AccountEntity)

  @Upsert suspend fun upsertCategory(category: CategoryEntity)
  @Upsert suspend fun upsertCategories(categories: List<CategoryEntity>)
  @Delete suspend fun deleteCategory(category: CategoryEntity)

  @Upsert suspend fun upsertContact(contact: ContactEntity)
  @Upsert suspend fun upsertContacts(contacts: List<ContactEntity>)
  @Delete suspend fun deleteContact(contact: ContactEntity)

  @Upsert suspend fun upsertTransaction(transaction: TransactionEntity)
  @Upsert suspend fun upsertTransactions(transactions: List<TransactionEntity>)
  @Delete suspend fun deleteTransaction(transaction: TransactionEntity)

  @Upsert suspend fun upsertTransfer(transfer: TransferEntity)
  @Upsert suspend fun upsertTransfers(transfers: List<TransferEntity>)
  @Delete suspend fun deleteTransfer(transfer: TransferEntity)

  @Upsert suspend fun upsertDpsPlan(plan: DpsPlanEntity)
  @Upsert suspend fun upsertDpsPlans(plans: List<DpsPlanEntity>)
  @Delete suspend fun deleteDpsPlan(plan: DpsPlanEntity)

  @Query("DELETE FROM dps_installments WHERE planUuid = :planUuid")
  suspend fun deleteInstallmentsByPlan(planUuid: String)

  @Transaction
  suspend fun deleteDpsPlanWithInstallments(plan: DpsPlanEntity) {
    deleteInstallmentsByPlan(plan.uuid)
    deleteDpsPlan(plan)
  }

  @Upsert suspend fun upsertDpsInstallment(installment: DpsInstallmentEntity)
  @Upsert suspend fun upsertDpsInstallments(installments: List<DpsInstallmentEntity>)
  @Delete suspend fun deleteDpsInstallment(installment: DpsInstallmentEntity)

  @Upsert suspend fun upsertRecurring(item: RecurringEntity)
  @Upsert suspend fun upsertRecurringList(items: List<RecurringEntity>)
  @Delete suspend fun deleteRecurring(item: RecurringEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMeta(meta: KvMetaEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertMetaList(metas: List<KvMetaEntity>)

  @Query("DELETE FROM wallets") suspend fun clearWallets()
  @Query("DELETE FROM accounts") suspend fun clearAccounts()
  @Query("DELETE FROM categories") suspend fun clearCategories()
  @Query("DELETE FROM contacts") suspend fun clearContacts()
  @Query("DELETE FROM transactions") suspend fun clearTransactions()
  @Query("DELETE FROM transfers") suspend fun clearTransfers()
  @Query("DELETE FROM dps_plans") suspend fun clearDpsPlans()
  @Query("DELETE FROM dps_installments") suspend fun clearDpsInstallments()
  @Query("DELETE FROM recurring_items") suspend fun clearRecurring()
  @Query("DELETE FROM kv_meta") suspend fun clearMeta()

  @Transaction
  suspend fun replaceAllData(
    wallets: List<WalletEntity>,
    accounts: List<AccountEntity>,
    categories: List<CategoryEntity>,
    contacts: List<ContactEntity>,
    transactions: List<TransactionEntity>,
    transfers: List<TransferEntity>,
    dpsPlans: List<DpsPlanEntity>,
    dpsInstallments: List<DpsInstallmentEntity>,
    recurring: List<RecurringEntity>,
    metas: List<KvMetaEntity>,
  ) {
    clearDpsInstallments()
    clearDpsPlans()
    clearTransfers()
    clearTransactions()
    clearAccounts()
    clearCategories()
    clearContacts()
    clearRecurring()
    clearWallets()
    clearMeta()

    upsertWallets(wallets)
    upsertAccounts(accounts)
    upsertCategories(categories)
    upsertContacts(contacts)
    upsertTransactions(transactions)
    upsertTransfers(transfers)
    upsertDpsPlans(dpsPlans)
    upsertDpsInstallments(dpsInstallments)
    upsertRecurringList(recurring)
    upsertMetaList(metas)
  }
}
