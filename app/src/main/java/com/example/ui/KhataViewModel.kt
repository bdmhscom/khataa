package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.backup.KhataBackupManager
import com.example.data.db.KhataDatabase
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ContactEntity
import com.example.data.model.CountryInfo
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.data.model.KvMetaEntity
import com.example.data.model.RecurringEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.UserProfile
import com.example.data.model.WalletEntity
import com.example.data.repository.KhataRepository
import com.example.util.KhataFormatters
import java.util.UUID
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

enum class LedgerFilter { ALL, INCOME, EXPENSE, TRANSFERS }

sealed class LedgerEntry {
  abstract val id: String
  abstract val date: String
  abstract val sortKey: String

  data class TxItem(val tx: TransactionEntity) : LedgerEntry() {
    override val id: String = "tx_${tx.uuid}"
    override val date: String = tx.date
    override val sortKey: String = "${tx.date}_${tx.createdAt}"
  }

  data class TransferItem(val transfer: TransferEntity) : LedgerEntry() {
    override val id: String = "tr_${transfer.uuid}"
    override val date: String = transfer.date
    override val sortKey: String = "${transfer.date}_0000_${transfer.uuid}"
  }
}

data class WalletSummary(
  val wallet: WalletEntity,
  val income: Double,
  val expense: Double,
  val transfersIn: Double,
  val transfersOut: Double,
  val fees: Double,
  val cashBalance: Double,
  val balance: Double,
  val dpsSaved: Double,
  val deductsDps: Boolean,
)

data class AccountSummary(
  val account: AccountEntity,
  val currencyCode: String,
  val income: Double,
  val expense: Double,
  val transfersIn: Double,
  val transfersOut: Double,
  val fees: Double,
  val balance: Double,
  val txCount: Int,
)

data class MonthlyPoint(
  val yearMonth: String,
  val label: String,
  val income: Double,
  val expense: Double,
  val topCategory: String = "",
)

data class DualWalletMonthPoint(
  val yearMonth: String,
  val label: String,
  val bdtExpense: Double,
  val sarExpenseInBdt: Double,
  val sarExpenseRaw: Double,
  val bdtIncome: Double,
  val sarIncomeInBdt: Double,
  val sarIncomeRaw: Double,
)

data class CategoryTotal(
  val category: String,
  val amount: Double,
  val percentage: Float,
  val count: Int,
)

data class RemittanceStats(
  val count: Int,
  val totalSarSent: Double,
  val totalBdtReceived: Double,
  val totalFees: Double,
  val weightedAvgRate: Double,
)

data class DpsPlanSummary(
  val plan: DpsPlanEntity,
  val currencyCode: String,
  val installments: List<DpsInstallmentEntity>,
  val paidTotal: Double,
  val targetTotal: Double,
  val progress: Float,
)

sealed interface KhataUiState {
  data object Loading : KhataUiState
  data class Error(val message: String) : KhataUiState
  data class Ready(
    val profile: UserProfile,
    val wallets: List<WalletEntity>,
    val selectedWallet: WalletEntity?,
    val walletSummaries: Map<String, WalletSummary>,
    val accounts: List<AccountEntity>,
    val accountSummaries: List<AccountSummary>,
    val unassignedBalance: Double,
    val categories: List<CategoryEntity>,
    val allCategoryNamesIncome: List<String>,
    val allCategoryNamesExpense: List<String>,
    val contacts: List<ContactEntity>,
    val transactions: List<TransactionEntity>,
    val transfers: List<TransferEntity>,
    val ledgerEntries: List<LedgerEntry>,
    val monthlyTrends: List<MonthlyPoint>,
    val expenseBreakdown: List<CategoryTotal>,
    val dualWalletTrends: List<DualWalletMonthPoint>,
    val combinedExpenseBreakdown: List<CategoryTotal>,
    val remittanceStats: RemittanceStats,
    val dpsSummaries: List<DpsPlanSummary>,
    val recurring: List<RecurringEntity>,
    val filter: LedgerFilter,
    val searchQuery: String,
    val allWalletsInLedger: Boolean,
  ) : KhataUiState
}

private data class BaseDataBundle(
  val wallets: List<WalletEntity>,
  val accounts: List<AccountEntity>,
  val categories: List<CategoryEntity>,
  val contacts: List<ContactEntity>,
  val transactions: List<TransactionEntity>,
)

private data class SecondaryDataBundle(
  val transfers: List<TransferEntity>,
  val dpsPlans: List<DpsPlanEntity>,
  val dpsInstallments: List<DpsInstallmentEntity>,
  val recurring: List<RecurringEntity>,
  val metas: List<KvMetaEntity>,
)

private data class FilterState(
  val selectedWalletUuid: String?,
  val filter: LedgerFilter,
  val searchQuery: String,
  val allWalletsInLedger: Boolean,
)

class KhataViewModel(application: Application) : AndroidViewModel(application) {
  private val db = KhataDatabase.getInstance(application)
  private val backupManager = KhataBackupManager(application, db.khataDao())
  private val repo = KhataRepository(db.khataDao(), backupManager)

  private val selectedWalletOverride = MutableStateFlow<String?>(null)
  private val filterFlow = MutableStateFlow(LedgerFilter.ALL)
  private val searchFlow = MutableStateFlow("")
  private val allWalletsFlow = MutableStateFlow(false)
  private val initError = MutableStateFlow<String?>(null)
  private val seededFlow = MutableStateFlow(false)

  private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val messages = _messages.asSharedFlow()

  private val baseData = combine(
    repo.wallets,
    repo.accounts,
    repo.categories,
    repo.contacts,
    repo.transactions,
  ) { wallets, accounts, categories, contacts, transactions ->
    BaseDataBundle(wallets, accounts, categories, contacts, transactions)
  }

  private val secondaryData = combine(
    repo.transfers,
    repo.dpsPlans,
    repo.dpsInstallments,
    repo.recurring,
    repo.kvMeta,
  ) { transfers, dpsPlans, dpsInstallments, recurring, metas ->
    SecondaryDataBundle(transfers, dpsPlans, dpsInstallments, recurring, metas)
  }

  private val filterState = combine(
    selectedWalletOverride,
    filterFlow,
    searchFlow,
    allWalletsFlow,
  ) { walletUuid, filter, query, allWallets ->
    FilterState(walletUuid, filter, query, allWallets)
  }

  val uiState: StateFlow<KhataUiState> = combine(
    baseData,
    secondaryData,
    filterState,
    seededFlow,
    initError,
  ) { base, sec, fs, seeded, error ->
    if (error != null) return@combine KhataUiState.Error(error)
    if (!seeded && base.wallets.isEmpty()) return@combine KhataUiState.Loading
    buildReadyState(base, sec, fs)
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5000),
    initialValue = KhataUiState.Loading,
  )

  init {
    viewModelScope.launch {
      runCatching {
        repo.ensureSeeded()
        seededFlow.value = true
      }.onFailure { err ->
        initError.value = err.message ?: "Failed to load bundled Khata backup"
      }
    }
  }

  fun selectWallet(walletUuid: String) {
    selectedWalletOverride.value = walletUuid
    viewModelScope.launch { repo.setCurrentWallet(walletUuid) }
  }

  fun setLedgerFilter(filter: LedgerFilter) {
    filterFlow.value = filter
  }

  fun setSearchQuery(query: String) {
    searchFlow.value = query
  }

  fun setAllWalletsInLedger(all: Boolean) {
    allWalletsFlow.value = all
  }

  fun toggleShortAmounts(enabled: Boolean) {
    viewModelScope.launch { repo.setShortAmounts(enabled) }
  }

  fun saveTransaction(
    existingUuid: String?,
    walletUuid: String,
    accountUuid: String?,
    type: String,
    amount: Double,
    category: String,
    note: String,
    date: String,
    existingReceiptPath: String?,
    newReceiptUri: Uri?,
    removeReceipt: Boolean,
  ) {
    viewModelScope.launch {
      runCatching {
        val uuid = existingUuid ?: UUID.randomUUID().toString()
        val finalReceiptPath = when {
          removeReceipt -> null
          newReceiptUri != null -> repo.saveReceiptPhoto(uuid, newReceiptUri)
          else -> existingReceiptPath
        }
        repo.saveTransaction(
          TransactionEntity(
            uuid = uuid,
            walletUuid = walletUuid,
            accountUuid = accountUuid,
            type = type,
            amount = amount,
            category = category.ifBlank { "Other" },
            note = note.trim(),
            date = date.ifBlank { KhataFormatters.todayIso() },
            hasReceipt = finalReceiptPath != null,
            receiptPath = finalReceiptPath,
            createdAt = KhataFormatters.nowTimestamp(),
          ),
        )
        _messages.emit(if (existingUuid == null) "Entry saved" else "Entry updated")
      }.onFailure {
        _messages.emit("Could not save entry: ${it.message}")
      }
    }
  }

  fun deleteTransaction(tx: TransactionEntity) {
    viewModelScope.launch {
      runCatching {
        repo.deleteTransaction(tx)
        _messages.emit("Entry deleted")
      }.onFailure {
        _messages.emit("Delete failed: ${it.message}")
      }
    }
  }

  fun saveTransfer(
    existingUuid: String?,
    fromWalletUuid: String,
    toWalletUuid: String,
    fromAccountUuid: String?,
    toAccountUuid: String?,
    fromAmount: Double,
    toAmount: Double,
    fee: Double,
    method: String?,
    reference: String?,
    date: String,
    note: String?,
  ) {
    viewModelScope.launch {
      runCatching {
        val uuid = existingUuid ?: UUID.randomUUID().toString()
        val rate = if (fromAmount > 0.0) toAmount / fromAmount else 1.0
        repo.saveTransfer(
          TransferEntity(
            uuid = uuid,
            fromWalletUuid = fromWalletUuid,
            toWalletUuid = toWalletUuid,
            fromAccountUuid = fromAccountUuid,
            toAccountUuid = toAccountUuid,
            fromAmount = fromAmount,
            toAmount = toAmount,
            fee = fee,
            rate = rate,
            method = method?.trim()?.ifEmpty { null },
            reference = reference?.trim()?.ifEmpty { null },
            date = date.ifBlank { KhataFormatters.todayIso() },
            note = note?.trim()?.ifEmpty { null },
          ),
        )
        _messages.emit(if (existingUuid == null) "Transfer saved" else "Transfer updated")
      }.onFailure {
        _messages.emit("Could not save transfer: ${it.message}")
      }
    }
  }

  fun deleteTransfer(tr: TransferEntity) {
    viewModelScope.launch {
      runCatching {
        repo.deleteTransfer(tr)
        _messages.emit("Transfer deleted")
      }.onFailure {
        _messages.emit("Delete failed: ${it.message}")
      }
    }
  }

  fun saveAccount(
    existingUuid: String?,
    walletUuid: String,
    name: String,
    bankName: String,
    accountNo: String,
    openingBalance: Double,
    isActive: Boolean,
  ) {
    viewModelScope.launch {
      runCatching {
        repo.saveAccount(
          AccountEntity(
            uuid = existingUuid ?: UUID.randomUUID().toString(),
            walletUuid = walletUuid,
            name = name.trim(),
            bankName = bankName.trim(),
            accountNo = accountNo.trim(),
            openingBalance = openingBalance,
            isActive = isActive,
          ),
        )
        _messages.emit(if (existingUuid == null) "Account added" else "Account updated")
      }.onFailure {
        _messages.emit("Could not save account: ${it.message}")
      }
    }
  }

  fun deleteAccount(account: AccountEntity) {
    viewModelScope.launch {
      runCatching {
        repo.deleteAccount(account)
        _messages.emit("Account removed")
      }
    }
  }

  fun toggleDeductDps(enabled: Boolean) {
    viewModelScope.launch {
      repo.setDeductDpsFromBalance(enabled)
      _messages.emit(
        if (enabled) "Active DPS is now deducted from Available Balance"
        else "Showing total balance before DPS deduction",
      )
    }
  }

  fun updateProfile(name: String, email: String, timezone: String) {
    viewModelScope.launch {
      runCatching {
        repo.updateProfileMeta(name, email, timezone)
        _messages.emit("Profile updated")
      }.onFailure {
        _messages.emit("Could not update profile: ${it.message}")
      }
    }
  }

  fun saveWallet(
    existingUuid: String?,
    currencyCode: String,
    countryCode: String,
    countryRole: String,
    openingBalance: Double,
    closed: Boolean,
  ) {
    viewModelScope.launch {
      runCatching {
        val uuid = existingUuid ?: UUID.randomUUID().toString()
        repo.saveWallet(
          WalletEntity(
            uuid = uuid,
            currencyCode = currencyCode.trim().uppercase(),
            openingBalance = openingBalance,
            countryCode = countryCode.trim().uppercase(),
            countryRole = countryRole,
            closed = closed,
          ),
        )
        _messages.emit(if (existingUuid == null) "Wallet added" else "Wallet updated")
      }.onFailure {
        _messages.emit("Could not save wallet: ${it.message}")
      }
    }
  }

  fun deleteWallet(wallet: WalletEntity) {
    viewModelScope.launch {
      runCatching {
        repo.deleteWallet(wallet)
        if (selectedWalletOverride.value == wallet.uuid) selectedWalletOverride.value = null
        _messages.emit("Wallet deleted")
      }.onFailure {
        _messages.emit("Delete failed: ${it.message}")
      }
    }
  }

  fun saveDpsPlan(
    existingUuid: String?,
    walletUuid: String,
    name: String,
    monthlyAmount: Double,
    months: Int,
    rate: Double,
    startDate: String,
    closed: Boolean,
    receivedOn: String?,
    receivedAmount: Double?,
    payoutInterest: Double? = null,
    payoutDeduction: Double? = null,
  ) {
    viewModelScope.launch {
      runCatching {
        repo.saveDpsPlan(
          DpsPlanEntity(
            uuid = existingUuid ?: UUID.randomUUID().toString(),
            walletUuid = walletUuid,
            name = name.trim(),
            monthlyAmount = monthlyAmount,
            months = months.coerceAtLeast(1),
            rate = rate,
            startDate = startDate.ifBlank { KhataFormatters.todayIso() },
            receivedOn = receivedOn?.trim()?.ifEmpty { null },
            receivedAmount = receivedAmount,
            payoutInterest = payoutInterest,
            payoutDeduction = payoutDeduction,
            closed = closed,
          ),
        )
        _messages.emit(if (existingUuid == null) "DPS plan created" else "DPS plan updated")
      }.onFailure {
        _messages.emit("Could not save DPS plan: ${it.message}")
      }
    }
  }

  fun deleteDpsPlan(plan: DpsPlanEntity) {
    viewModelScope.launch {
      runCatching {
        repo.deleteDpsPlan(plan)
        _messages.emit("DPS plan & installments deleted")
      }.onFailure {
        _messages.emit("Delete failed: ${it.message}")
      }
    }
  }

  fun saveDpsInstallment(
    existingUuid: String?,
    planUuid: String,
    amount: Double,
    date: String,
    note: String,
  ) {
    viewModelScope.launch {
      runCatching {
        repo.saveDpsInstallment(
          DpsInstallmentEntity(
            uuid = existingUuid ?: UUID.randomUUID().toString(),
            planUuid = planUuid,
            amount = amount,
            date = date.ifBlank { KhataFormatters.todayIso() },
            note = note.trim().ifEmpty { null },
          ),
        )
        _messages.emit(if (existingUuid == null) "Installment recorded" else "Installment updated")
      }.onFailure {
        _messages.emit("Could not save installment: ${it.message}")
      }
    }
  }

  fun deleteDpsInstallment(inst: DpsInstallmentEntity) {
    viewModelScope.launch {
      repo.deleteDpsInstallment(inst)
      _messages.emit("Installment deleted")
    }
  }

  fun saveRecurring(
    existingId: Int?,
    walletUuid: String,
    type: String,
    amount: Double,
    category: String,
    note: String,
    frequency: String,
    nextDate: String,
    isActive: Boolean,
  ) {
    viewModelScope.launch {
      runCatching {
        val currentState = uiState.value as? KhataUiState.Ready
        val nextId = existingId ?: ((currentState?.recurring?.maxOfOrNull { it.id } ?: 0) + 1)
        repo.saveRecurring(
          RecurringEntity(
            id = nextId,
            walletUuid = walletUuid,
            type = type,
            amount = amount,
            category = category.ifBlank { "Salary" },
            note = note.trim(),
            frequency = frequency,
            mode = "remind",
            startDate = nextDate.ifBlank { KhataFormatters.todayIso() },
            nextDate = nextDate.ifBlank { KhataFormatters.todayIso() },
            isActive = isActive,
          ),
        )
        _messages.emit(if (existingId == null) "Reminder added" else "Reminder updated")
      }.onFailure {
        _messages.emit("Could not save reminder: ${it.message}")
      }
    }
  }

  fun deleteRecurring(item: RecurringEntity) {
    viewModelScope.launch {
      repo.deleteRecurring(item)
      _messages.emit("Reminder deleted")
    }
  }

  fun logRecurringNow(item: RecurringEntity) {
    viewModelScope.launch {
      runCatching {
        repo.saveTransaction(
          TransactionEntity(
            uuid = UUID.randomUUID().toString(),
            walletUuid = item.walletUuid,
            accountUuid = null,
            type = item.type,
            amount = item.amount,
            category = item.category,
            note = item.note,
            date = KhataFormatters.todayIso(),
            hasReceipt = false,
            receiptPath = null,
            createdAt = KhataFormatters.nowTimestamp(),
          ),
        )
        repo.saveRecurring(item.copy(nextDate = KhataFormatters.advanceMonthIso(item.nextDate)))
        _messages.emit("Logged ${item.category} & scheduled next reminder")
      }
    }
  }

  fun toggleRecurringActive(item: RecurringEntity) {
    viewModelScope.launch {
      repo.saveRecurring(item.copy(isActive = !item.isActive))
    }
  }

  fun saveContact(
    existingUuid: String?,
    name: String,
    company: String,
    phone: String,
    email: String,
    address: String,
    note: String,
  ) {
    viewModelScope.launch {
      repo.saveContact(
        ContactEntity(
          uuid = existingUuid ?: UUID.randomUUID().toString(),
          name = name.trim(),
          company = company.trim().ifEmpty { null },
          phone = phone.trim().ifEmpty { null },
          email = email.trim().ifEmpty { null },
          address = address.trim().ifEmpty { null },
          note = note.trim().ifEmpty { null },
          hasPhoto = false,
        ),
      )
      _messages.emit(if (existingUuid == null) "Contact added" else "Contact updated")
    }
  }

  fun deleteContact(contact: ContactEntity) {
    viewModelScope.launch {
      repo.deleteContact(contact)
      _messages.emit("Contact deleted")
    }
  }

  fun saveCategory(existingUuid: String?, name: String, type: String) {
    viewModelScope.launch {
      if (name.isBlank()) return@launch
      repo.saveCategory(
        CategoryEntity(
          uuid = existingUuid ?: UUID.randomUUID().toString(),
          type = type,
          name = name.trim(),
          icon = "tag",
        ),
      )
      _messages.emit(if (existingUuid == null) "Category added" else "Category updated")
    }
  }

  fun deleteCategory(category: CategoryEntity) {
    viewModelScope.launch {
      repo.deleteCategory(category)
      _messages.emit("Category removed")
    }
  }

  fun exportBackup(uri: Uri) {
    viewModelScope.launch {
      runCatching {
        val bytes = repo.exportBackup(uri)
        _messages.emit("Exported Khata backup (${bytes / 1024} KB)")
      }.onFailure {
        _messages.emit("Export failed: ${it.message}")
      }
    }
  }

  fun exportPdfStatement(uri: Uri, data: com.example.util.PdfStatementData) {
    viewModelScope.launch {
      runCatching {
        val bytes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
          com.example.util.PdfStatementGenerator.saveToUri(getApplication(), uri, data)
        }
        _messages.emit("Saved PDF statement (${(bytes / 1024).coerceAtLeast(1)} KB)")
      }.onFailure {
        _messages.emit("PDF export failed: ${it.message}")
      }
    }
  }

  fun importBackup(uri: Uri) {
    viewModelScope.launch {
      runCatching {
        val result = repo.importBackup(uri)
        selectedWalletOverride.value = null
        _messages.emit("Imported ${result.transactions} entries, ${result.transfers} transfers")
      }.onFailure {
        _messages.emit("Import failed: ${it.message}")
      }
    }
  }

  fun restoreBundledBackup() {
    viewModelScope.launch {
      runCatching {
        val result = repo.restoreBundled()
        selectedWalletOverride.value = null
        _messages.emit("Restored ${result.transactions} entries & ${result.photos} receipt photo")
      }.onFailure {
        _messages.emit("Restore failed: ${it.message}")
      }
    }
  }

  private fun buildReadyState(
    base: BaseDataBundle,
    sec: SecondaryDataBundle,
    fs: FilterState,
  ): KhataUiState.Ready {
    val metaMap = sec.metas.associate { it.key to it.value }
    val profile = parseProfile(metaMap)
    val savedWalletUuid = metaMap[KhataBackupManager.KEY_CURRENT_WALLET]
    val selectedWallet = base.wallets.firstOrNull { it.uuid == fs.selectedWalletUuid }
      ?: base.wallets.firstOrNull { it.uuid == savedWalletUuid }
      ?: base.wallets.firstOrNull()

    val walletMap = base.wallets.associateBy { it.uuid }
    val dpsByPlan = sec.dpsInstallments.groupBy { it.planUuid }
    val dpsSummaries = sec.dpsPlans.map { plan ->
      val insts = dpsByPlan[plan.uuid].orEmpty().sortedByDescending { it.date }
      val paid = insts.sumOf { it.amount }
      val target = plan.monthlyAmount * plan.months
      val progress = if (target > 0) (paid / target).toFloat().coerceIn(0f, 1f) else 0f
      DpsPlanSummary(
        plan = plan,
        currencyCode = walletMap[plan.walletUuid]?.currencyCode ?: "SAR",
        installments = insts,
        paidTotal = paid,
        targetTotal = target,
        progress = progress,
      )
    }

    val walletSummaries = base.wallets.associate { w ->
      val wTx = base.transactions.filter { it.walletUuid == w.uuid }
      val income = wTx.filter { it.type == "income" }.sumOf { it.amount }
      val expense = wTx.filter { it.type == "expense" }.sumOf { it.amount }
      val trIn = sec.transfers.filter { it.toWalletUuid == w.uuid }.sumOf { it.toAmount }
      val trOut = sec.transfers.filter { it.fromWalletUuid == w.uuid }.sumOf { it.fromAmount }
      val fees = sec.transfers.filter { it.fromWalletUuid == w.uuid }.sumOf { it.fee }
      val cashBalance = w.openingBalance + income - expense + trIn - trOut - fees
      val activeDpsSaved = dpsSummaries
        .filter { it.plan.walletUuid == w.uuid && !it.plan.closed }
        .sumOf { it.paidTotal }
      val availableBalance = if (profile.deductDpsFromBalance) {
        cashBalance - activeDpsSaved
      } else {
        cashBalance
      }
      w.uuid to WalletSummary(
        wallet = w,
        income = income,
        expense = expense,
        transfersIn = trIn,
        transfersOut = trOut,
        fees = fees,
        cashBalance = cashBalance,
        balance = availableBalance,
        dpsSaved = activeDpsSaved,
        deductsDps = profile.deductDpsFromBalance && activeDpsSaved > 0.0,
      )
    }

    val selectedUuid = selectedWallet?.uuid
    val walletAccounts = if (selectedUuid != null) {
      base.accounts.filter { it.walletUuid == selectedUuid }
    } else {
      base.accounts
    }

    val accountSummaries = walletAccounts.map { acc ->
      val aTx = base.transactions.filter { it.accountUuid == acc.uuid }
      val income = aTx.filter { it.type == "income" }.sumOf { it.amount }
      val expense = aTx.filter { it.type == "expense" }.sumOf { it.amount }
      val trIn = sec.transfers.filter { it.toAccountUuid == acc.uuid }.sumOf { it.toAmount }
      val trOut = sec.transfers.filter { it.fromAccountUuid == acc.uuid }.sumOf { it.fromAmount }
      val fees = sec.transfers.filter { it.fromAccountUuid == acc.uuid }.sumOf { it.fee }
      AccountSummary(
        account = acc,
        currencyCode = walletMap[acc.walletUuid]?.currencyCode ?: "BDT",
        income = income,
        expense = expense,
        transfersIn = trIn,
        transfersOut = trOut,
        fees = fees,
        balance = acc.openingBalance + income - expense + trIn - trOut - fees,
        txCount = aTx.size,
      )
    }

    val unassignedBalance = if (selectedUuid != null) {
      val uTx = base.transactions.filter { it.walletUuid == selectedUuid && it.accountUuid == null }
      val uInc = uTx.filter { it.type == "income" }.sumOf { it.amount }
      val uExp = uTx.filter { it.type == "expense" }.sumOf { it.amount }
      val uTrIn = sec.transfers.filter { it.toWalletUuid == selectedUuid && it.toAccountUuid == null }.sumOf { it.toAmount }
      val uTrOut = sec.transfers.filter { it.fromWalletUuid == selectedUuid && it.fromAccountUuid == null }.sumOf { it.fromAmount }
      val uFees = sec.transfers.filter { it.fromWalletUuid == selectedUuid && it.fromAccountUuid == null }.sumOf { it.fee }
      (selectedWallet?.openingBalance ?: 0.0) + uInc - uExp + uTrIn - uTrOut - uFees
    } else {
      0.0
    }

    // Filtered Ledger Entries
    val q = fs.searchQuery.trim().lowercase()
    val txItems = if (fs.filter != LedgerFilter.TRANSFERS) {
      base.transactions
        .filter { fs.allWalletsInLedger || selectedUuid == null || it.walletUuid == selectedUuid }
        .filter {
          when (fs.filter) {
            LedgerFilter.INCOME -> it.type == "income"
            LedgerFilter.EXPENSE -> it.type == "expense"
            else -> true
          }
        }
        .filter {
          q.isEmpty() ||
            it.note.lowercase().contains(q) ||
            it.category.lowercase().contains(q) ||
            it.date.contains(q) ||
            it.amount.toString().contains(q)
        }
        .map { LedgerEntry.TxItem(it) }
    } else {
      emptyList()
    }

    val trItems = if (fs.filter == LedgerFilter.ALL || fs.filter == LedgerFilter.TRANSFERS) {
      sec.transfers
        .filter {
          fs.allWalletsInLedger || selectedUuid == null ||
            it.fromWalletUuid == selectedUuid || it.toWalletUuid == selectedUuid
        }
        .filter {
          q.isEmpty() ||
            (it.note?.lowercase()?.contains(q) == true) ||
            (it.method?.lowercase()?.contains(q) == true) ||
            (it.reference?.lowercase()?.contains(q) == true) ||
            it.date.contains(q) ||
            it.fromAmount.toString().contains(q) ||
            it.toAmount.toString().contains(q)
        }
        .map { LedgerEntry.TransferItem(it) }
    } else {
      emptyList()
    }

    val ledgerEntries = (txItems + trItems).sortedByDescending { it.sortKey }

    // Monthly trends for selected wallet
    val walletTx = if (selectedUuid != null) {
      base.transactions.filter { it.walletUuid == selectedUuid }
    } else {
      base.transactions
    }
    val monthlyMap = linkedMapOf<String, Pair<Double, Double>>()
    walletTx.sortedBy { it.date }.forEach { tx ->
      val ym = tx.date.take(7)
      if (ym.length == 7) {
        val cur = monthlyMap[ym] ?: (0.0 to 0.0)
        monthlyMap[ym] = if (tx.type == "income") {
          (cur.first + tx.amount) to cur.second
        } else {
          cur.first to (cur.second + tx.amount)
        }
      }
    }
    val monthlyTrends = monthlyMap.entries
      .sortedBy { it.key }
      .takeLast(6)
      .map { (ym, pair) ->
        val topCat = walletTx
          .filter { it.type == "expense" && it.date.startsWith(ym) }
          .groupBy { it.category.ifBlank { "Other" } }
          .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
          ?.key
          .orEmpty()
        MonthlyPoint(
          yearMonth = ym,
          label = KhataFormatters.formatMonthShort(ym),
          income = pair.first,
          expense = pair.second,
          topCategory = topCat,
        )
      }

    // Expense breakdown for selected wallet
    val expenses = walletTx.filter { it.type == "expense" }
    val totalExp = expenses.sumOf { it.amount }
    val expenseBreakdown = expenses
      .groupBy { it.category.ifBlank { "Other" } }
      .map { (cat, list) ->
        val amt = list.sumOf { it.amount }
        CategoryTotal(
          category = cat,
          amount = amt,
          percentage = if (totalExp > 0) (amt / totalExp).toFloat() else 0f,
          count = list.size,
        )
      }
      .sortedByDescending { it.amount }

    // Cross-currency SAR -> BDT remittance stats
    val remittances = sec.transfers.filter { tr ->
      val fromCurr = walletMap[tr.fromWalletUuid]?.currencyCode
      val toCurr = walletMap[tr.toWalletUuid]?.currencyCode
      fromCurr == "SAR" && toCurr == "BDT"
    }
    val totalSar = remittances.sumOf { it.fromAmount }
    val totalBdt = remittances.sumOf { it.toAmount }
    val weightedRate = if (totalSar > 0) totalBdt / totalSar else 0.0
    val effectiveRate = if (weightedRate > 0) weightedRate else 32.0
    val remittanceStats = RemittanceStats(
      count = remittances.size,
      totalSarSent = totalSar,
      totalBdtReceived = totalBdt,
      totalFees = remittances.sumOf { it.fee },
      weightedAvgRate = weightedRate,
    )

    // Cross-wallet (BDT + SAR) monthly spending & income comparison in BDT equivalent
    val allMonths = base.transactions
      .map { it.date.take(7) }
      .filter { it.length == 7 }
      .distinct()
      .sorted()
      .takeLast(6)

    val dualWalletTrends = allMonths.map { ym ->
      val mTx = base.transactions.filter { it.date.startsWith(ym) }
      val bdtExp = mTx.filter { walletMap[it.walletUuid]?.currencyCode == "BDT" && it.type == "expense" }.sumOf { it.amount }
      val sarExpRaw = mTx.filter { walletMap[it.walletUuid]?.currencyCode == "SAR" && it.type == "expense" }.sumOf { it.amount }
      val bdtInc = mTx.filter { walletMap[it.walletUuid]?.currencyCode == "BDT" && it.type == "income" }.sumOf { it.amount }
      val sarIncRaw = mTx.filter { walletMap[it.walletUuid]?.currencyCode == "SAR" && it.type == "income" }.sumOf { it.amount }
      DualWalletMonthPoint(
        yearMonth = ym,
        label = KhataFormatters.formatMonthShort(ym),
        bdtExpense = bdtExp,
        sarExpenseInBdt = sarExpRaw * effectiveRate,
        sarExpenseRaw = sarExpRaw,
        bdtIncome = bdtInc,
        sarIncomeInBdt = sarIncRaw * effectiveRate,
        sarIncomeRaw = sarIncRaw,
      )
    }

    val allExpensesInBdt = base.transactions.filter { it.type == "expense" }
    val totalAllExpBdt = allExpensesInBdt.sumOf { tx ->
      if (walletMap[tx.walletUuid]?.currencyCode == "SAR") tx.amount * effectiveRate else tx.amount
    }
    val combinedExpenseBreakdown = allExpensesInBdt
      .groupBy { it.category.ifBlank { "Other" } }
      .map { (cat, list) ->
        val amtBdt = list.sumOf { tx ->
          if (walletMap[tx.walletUuid]?.currencyCode == "SAR") tx.amount * effectiveRate else tx.amount
        }
        CategoryTotal(
          category = cat,
          amount = amtBdt,
          percentage = if (totalAllExpBdt > 0) (amtBdt / totalAllExpBdt).toFloat() else 0f,
          count = list.size,
        )
      }
      .sortedByDescending { it.amount }

    val defaultIncomeCats = listOf("Salary", "Freelance", "Interest", "Other")
    val defaultExpenseCats = listOf("Food", "Transport", "Health", "Shopping", "Bills", "Fun", "Other")
    val customInc = base.categories.filter { it.type == "income" }.map { it.name }
    val customExp = base.categories.filter { it.type == "expense" }.map { it.name }

    return KhataUiState.Ready(
      profile = profile,
      wallets = base.wallets,
      selectedWallet = selectedWallet,
      walletSummaries = walletSummaries,
      accounts = base.accounts,
      accountSummaries = accountSummaries,
      unassignedBalance = unassignedBalance,
      categories = base.categories,
      allCategoryNamesIncome = (customInc + defaultIncomeCats + base.transactions.filter { it.type == "income" }.map { it.category }).distinct(),
      allCategoryNamesExpense = (customExp + defaultExpenseCats + base.transactions.filter { it.type == "expense" }.map { it.category }).distinct(),
      contacts = base.contacts,
      transactions = base.transactions,
      transfers = sec.transfers,
      ledgerEntries = ledgerEntries,
      monthlyTrends = monthlyTrends,
      expenseBreakdown = expenseBreakdown,
      dualWalletTrends = dualWalletTrends,
      combinedExpenseBreakdown = combinedExpenseBreakdown,
      remittanceStats = remittanceStats,
      dpsSummaries = dpsSummaries,
      recurring = sec.recurring,
      filter = fs.filter,
      searchQuery = fs.searchQuery,
      allWalletsInLedger = fs.allWalletsInLedger,
    )
  }

  private fun parseProfile(meta: Map<String, String>): UserProfile {
    val raw = meta[KhataBackupManager.KEY_PROFILE]
    val fallbackName = meta[KhataBackupManager.KEY_USER_NAME] ?: "Khata User"
    val shortAmounts = meta[KhataBackupManager.KEY_SHORT_AMOUNTS]?.toBooleanStrictOrNull() ?: true
    val deductDps = meta[KhataBackupManager.KEY_DEDUCT_DPS]?.toBooleanStrictOrNull() ?: true
    val avatarPath = meta[KhataBackupManager.KEY_AVATAR_PATH]
    val madeAt = meta[KhataBackupManager.KEY_BACKUP_MADE_AT]
    if (raw.isNullOrBlank()) {
      return UserProfile(
        name = fallbackName,
        email = "",
        homeCountry = "BD",
        workCountry = "SA",
        shortAmounts = shortAmounts,
        timezone = "UTC",
        countries = emptyList(),
        avatarPath = avatarPath,
        backupMadeAt = madeAt,
        deductDpsFromBalance = deductDps,
      )
    }
    return runCatching {
      val obj = JSONObject(raw)
      val countriesArr = obj.optJSONArray("countries")
      val countries = buildList {
        if (countriesArr != null) {
          for (i in 0 until countriesArr.length()) {
            val c = countriesArr.optJSONObject(i) ?: continue
            add(
              CountryInfo(
                code = c.optString("code"),
                name = c.optString("name"),
                role = c.optString("role"),
                currency = c.optString("currency"),
                walletUuid = c.optString("wallet_uuid"),
                closed = c.optBoolean("closed", false),
              ),
            )
          }
        }
      }
      UserProfile(
        name = obj.optString("name", fallbackName),
        email = obj.optString("email", ""),
        homeCountry = obj.optString("home_country", "BD"),
        workCountry = obj.optString("work_country", "SA"),
        shortAmounts = shortAmounts,
        timezone = obj.optString("timezone", "UTC"),
        countries = countries,
        avatarPath = avatarPath,
        backupMadeAt = madeAt,
        deductDpsFromBalance = deductDps,
      )
    }.getOrElse {
      UserProfile(
        name = fallbackName,
        email = "",
        homeCountry = "BD",
        workCountry = "SA",
        shortAmounts = shortAmounts,
        timezone = "UTC",
        countries = emptyList(),
        avatarPath = avatarPath,
        backupMadeAt = madeAt,
        deductDpsFromBalance = deductDps,
      )
    }
  }
}
