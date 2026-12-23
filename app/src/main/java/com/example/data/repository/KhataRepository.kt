package com.example.data.repository

import android.net.Uri
import com.example.data.backup.ImportResult
import com.example.data.backup.KhataBackupManager
import com.example.data.db.KhataDao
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
import java.io.File
import kotlinx.coroutines.flow.Flow

class KhataRepository(
  private val dao: KhataDao,
  private val backupManager: KhataBackupManager,
) {
  val wallets: Flow<List<WalletEntity>> = dao.observeWallets()
  val accounts: Flow<List<AccountEntity>> = dao.observeAccounts()
  val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
  val contacts: Flow<List<ContactEntity>> = dao.observeContacts()
  val transactions: Flow<List<TransactionEntity>> = dao.observeTransactions()
  val transfers: Flow<List<TransferEntity>> = dao.observeTransfers()
  val dpsPlans: Flow<List<DpsPlanEntity>> = dao.observeDpsPlans()
  val dpsInstallments: Flow<List<DpsInstallmentEntity>> = dao.observeDpsInstallments()
  val recurring: Flow<List<RecurringEntity>> = dao.observeRecurring()
  val kvMeta: Flow<List<KvMetaEntity>> = dao.observeKvMeta()

  suspend fun ensureSeeded(): Boolean = backupManager.seedFromBundledAssetIfEmpty()

  suspend fun restoreBundled(): ImportResult = backupManager.restoreFromBundledAsset()

  suspend fun importBackup(uri: Uri): ImportResult = backupManager.importFromUri(uri)

  suspend fun exportBackup(uri: Uri): Int = backupManager.exportToUri(uri)

  suspend fun saveReceiptPhoto(txUuid: String, uri: Uri): String =
    backupManager.saveReceiptPhotoFromUri(txUuid, uri)

  suspend fun setCurrentWallet(walletUuid: String) {
    dao.upsertMeta(KvMetaEntity(KhataBackupManager.KEY_CURRENT_WALLET, walletUuid))
  }

  suspend fun setShortAmounts(enabled: Boolean) {
    dao.upsertMeta(KvMetaEntity(KhataBackupManager.KEY_SHORT_AMOUNTS, enabled.toString()))
  }

  suspend fun setDeductDpsFromBalance(enabled: Boolean) {
    dao.upsertMeta(KvMetaEntity(KhataBackupManager.KEY_DEDUCT_DPS, enabled.toString()))
  }

  suspend fun updateProfileMeta(name: String, email: String, timezone: String) {
    val existingStr = dao.getMetaValue(KhataBackupManager.KEY_PROFILE)
    val obj = runCatching {
      if (!existingStr.isNullOrBlank()) org.json.JSONObject(existingStr) else org.json.JSONObject()
    }.getOrElse { org.json.JSONObject() }
    obj.put("name", name.trim())
    obj.put("email", email.trim())
    obj.put("timezone", timezone.trim().ifEmpty { "UTC" })
    dao.upsertMeta(KvMetaEntity(KhataBackupManager.KEY_PROFILE, obj.toString()))
    dao.upsertMeta(KvMetaEntity(KhataBackupManager.KEY_USER_NAME, name.trim()))
    dao.upsertMeta(KvMetaEntity(KhataBackupManager.KEY_OFFLINE_NAME, name.trim()))
  }

  suspend fun saveWallet(wallet: WalletEntity) = dao.upsertWallet(wallet)
  suspend fun deleteWallet(wallet: WalletEntity) = dao.deleteWallet(wallet)

  suspend fun saveTransaction(tx: TransactionEntity) = dao.upsertTransaction(tx)

  suspend fun deleteTransaction(tx: TransactionEntity) {
    if (!tx.receiptPath.isNullOrBlank()) {
      runCatching { File(tx.receiptPath).delete() }
    }
    dao.deleteTransaction(tx)
  }

  suspend fun saveTransfer(tr: TransferEntity) = dao.upsertTransfer(tr)
  suspend fun deleteTransfer(tr: TransferEntity) = dao.deleteTransfer(tr)

  suspend fun saveAccount(acc: AccountEntity) = dao.upsertAccount(acc)
  suspend fun deleteAccount(acc: AccountEntity) = dao.deleteAccount(acc)

  suspend fun saveCategory(cat: CategoryEntity) = dao.upsertCategory(cat)
  suspend fun deleteCategory(cat: CategoryEntity) = dao.deleteCategory(cat)

  suspend fun saveContact(contact: ContactEntity) = dao.upsertContact(contact)
  suspend fun deleteContact(contact: ContactEntity) = dao.deleteContact(contact)

  suspend fun saveDpsPlan(plan: DpsPlanEntity) = dao.upsertDpsPlan(plan)
  suspend fun deleteDpsPlan(plan: DpsPlanEntity) = dao.deleteDpsPlanWithInstallments(plan)
  suspend fun saveDpsInstallment(inst: DpsInstallmentEntity) = dao.upsertDpsInstallment(inst)
  suspend fun deleteDpsInstallment(inst: DpsInstallmentEntity) = dao.deleteDpsInstallment(inst)

  suspend fun saveRecurring(item: RecurringEntity) = dao.upsertRecurring(item)
  suspend fun deleteRecurring(item: RecurringEntity) = dao.deleteRecurring(item)
}
