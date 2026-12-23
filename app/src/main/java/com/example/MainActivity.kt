package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ContactEntity
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.data.model.RecurringEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.WalletEntity
import com.example.ui.KhataUiState
import com.example.ui.KhataViewModel
import com.example.ui.screens.AccountsDpsScreen
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.DpsPlanDetailScreen
import com.example.ui.screens.DpsPlansScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.sheets.AddDpsInstallmentSheet
import com.example.ui.sheets.AddEditAccountSheet
import com.example.ui.sheets.AddEditCategorySheet
import com.example.ui.sheets.AddEditContactSheet
import com.example.ui.sheets.AddEditDpsPlanSheet
import com.example.ui.sheets.AddEditRecurringSheet
import com.example.ui.sheets.AddEditTransactionSheet
import com.example.ui.sheets.AddEditWalletSheet
import com.example.ui.sheets.AddTransferSheet
import com.example.ui.sheets.BankSmsParserSheet
import com.example.ui.sheets.EditProfileSheet
import com.example.ui.sheets.PdfExportSheet
import com.example.ui.sheets.TransactionDetailSheet
import com.example.ui.sheets.TransferDetailSheet
import com.example.ui.theme.KhataTheme
import com.example.util.KhataFormatters
import com.example.util.PdfStatementData
import com.example.util.PdfStatementGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class KhataTab(
  val labelRes: Int,
  val icon: ImageVector,
  val selectedIcon: ImageVector,
) {
  HOME(R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
  LEDGER(R.string.nav_ledger, Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Filled.ReceiptLong),
  ACCOUNTS(R.string.nav_accounts, Icons.Outlined.AccountBalanceWallet, Icons.Filled.AccountBalanceWallet),
  ANALYTICS(R.string.nav_analytics, Icons.Outlined.BarChart, Icons.Filled.BarChart),
  MORE(R.string.nav_more, Icons.Outlined.MoreHoriz, Icons.Filled.MoreHoriz),
}

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      KhataTheme {
        KhataApp()
      }
    }
  }
}

@Composable
private fun KhataApp(vm: KhataViewModel = viewModel()) {
  val uiState by vm.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val context = LocalContext.current
  var currentTab by remember { mutableStateOf(KhataTab.HOME) }

  // Modal sheet state
  var selectedTx by remember { mutableStateOf<TransactionEntity?>(null) }
  var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
  var showAddTxSheet by remember { mutableStateOf(false) }

  var selectedTransfer by remember { mutableStateOf<TransferEntity?>(null) }
  var editingTransfer by remember { mutableStateOf<TransferEntity?>(null) }
  var showAddTransferSheet by remember { mutableStateOf(false) }

  var editingAccount by remember { mutableStateOf<AccountEntity?>(null) }
  var showAccountSheet by remember { mutableStateOf(false) }

  var editingDpsPlan by remember { mutableStateOf<DpsPlanEntity?>(null) }
  var showDpsPlanSheet by remember { mutableStateOf(false) }

  var dpsPlanForInstallment by remember { mutableStateOf<DpsPlanEntity?>(null) }
  var editingDpsInstallment by remember { mutableStateOf<DpsInstallmentEntity?>(null) }
  var dpsPrefillDate by remember { mutableStateOf<String?>(null) }
  var dpsPrefillNote by remember { mutableStateOf<String?>(null) }

  var showDpsPage by remember { mutableStateOf(false) }
  var selectedDpsPlanUuid by remember { mutableStateOf<String?>(null) }

  var editingRecurring by remember { mutableStateOf<RecurringEntity?>(null) }
  var showRecurringSheet by remember { mutableStateOf(false) }

  var editingWallet by remember { mutableStateOf<WalletEntity?>(null) }
  var showWalletSheet by remember { mutableStateOf(false) }

  var showEditProfileSheet by remember { mutableStateOf(false) }

  var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
  var showCategorySheet by remember { mutableStateOf(false) }

  var editingContact by remember { mutableStateOf<ContactEntity?>(null) }
  var showContactSheet by remember { mutableStateOf(false) }

  var showSmsParserSheet by remember { mutableStateOf(false) }

  var showPdfExportSheet by remember { mutableStateOf(false) }
  var pendingPdfData by remember { mutableStateOf<PdfStatementData?>(null) }
  var isGeneratingPdf by remember { mutableStateOf(false) }

  val exportLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/json"),
  ) { uri ->
    if (uri != null) vm.exportBackup(uri)
  }

  val pdfSaveLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.CreateDocument("application/pdf"),
  ) { uri ->
    val payload = pendingPdfData
    if (uri != null && payload != null) {
      vm.exportPdfStatement(uri, payload)
      showPdfExportSheet = false
    }
    pendingPdfData = null
  }

  val importLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
  ) { uri ->
    if (uri != null) vm.importBackup(uri)
  }

  LaunchedEffect(vm) {
    vm.messages.collectLatest { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  // Return to Home tab on back press from secondary tabs (only when not on DPS overlay)
  BackHandler(enabled = !showDpsPage && selectedDpsPlanUuid == null && currentTab != KhataTab.HOME) {
    currentTab = KhataTab.HOME
  }

  val triggerExport = {
    exportLauncher.launch("Khata-backup-${KhataFormatters.todayIso()}.json")
  }
  val triggerImport = {
    importLauncher.launch(arrayOf("application/json", "*/*"))
  }

  when (val state = uiState) {
    is KhataUiState.Loading -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          Text(
            text = "Loading your Khata ledger…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    is KhataUiState.Error -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = state.message,
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }

    is KhataUiState.Ready -> {
      val walletMap = state.wallets.associateBy { it.uuid }
      val accountMap = state.accounts.associateBy { it.uuid }

      val selectedDpsSummary = selectedDpsPlanUuid?.let { uid ->
        state.dpsSummaries.firstOrNull { it.plan.uuid == uid }
      }

      if (selectedDpsSummary != null) {
        Box(modifier = Modifier.fillMaxSize()) {
          DpsPlanDetailScreen(
            summary = selectedDpsSummary,
            shortAmounts = state.profile.shortAmounts,
            onBack = { selectedDpsPlanUuid = null },
            onEditPlan = {
              editingDpsPlan = it
              showDpsPlanSheet = true
            },
            onDeletePlan = {
              vm.deleteDpsPlan(it)
              selectedDpsPlanUuid = null
            },
            onAddInstallment = { plan, defaultDate, defaultNote ->
              editingDpsInstallment = null
              dpsPrefillDate = defaultDate
              dpsPrefillNote = defaultNote
              dpsPlanForInstallment = plan
            },
            onEditInstallment = { plan, inst ->
              editingDpsInstallment = inst
              dpsPrefillDate = null
              dpsPrefillNote = null
              dpsPlanForInstallment = plan
            },
            onDeleteInstallment = vm::deleteDpsInstallment,
          )
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 16.dp),
          ) {
            SnackbarHost(snackbarHostState)
          }
        }
      } else if (showDpsPage) {
        Box(modifier = Modifier.fillMaxSize()) {
          DpsPlansScreen(
            state = state,
            onBack = { showDpsPage = false },
            onOpenPlan = { selectedDpsPlanUuid = it.uuid },
            onAddPlan = {
              editingDpsPlan = null
              showDpsPlanSheet = true
            },
            onEditPlan = {
              editingDpsPlan = it
              showDpsPlanSheet = true
            },
            onPayNext = { plan, defaultDate, defaultNote ->
              editingDpsInstallment = null
              dpsPrefillDate = defaultDate
              dpsPrefillNote = defaultNote
              dpsPlanForInstallment = plan
            },
            onToggleDeductDps = vm::toggleDeductDps,
          )
          Box(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .padding(bottom = 16.dp),
          ) {
            SnackbarHost(snackbarHostState)
          }
        }
      } else {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val useRail = maxWidth >= 600.dp

          Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
              if (!useRail) {
                NavigationBar(
                  containerColor = MaterialTheme.colorScheme.surface,
                  tonalElevation = 2.dp,
                ) {
                  KhataTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationBarItem(
                      selected = selected,
                      onClick = { currentTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.icon,
                          contentDescription = stringResource(tab.labelRes),
                        )
                      },
                      label = { Text(stringResource(tab.labelRes)) },
                      modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    )
                  }
                }
              }
            },
            floatingActionButton = {
              if (currentTab == KhataTab.HOME || currentTab == KhataTab.LEDGER) {
                FloatingActionButton(
                  onClick = {
                    editingTx = null
                    showAddTxSheet = true
                  },
                  shape = RoundedCornerShape(16.dp),
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.testTag("fab_add_entry"),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_entry),
                  )
                }
              }
            },
          ) { innerPadding ->
            Row(
              modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            ) {
              if (useRail) {
                NavigationRail(
                  containerColor = MaterialTheme.colorScheme.surface,
                  modifier = Modifier.fillMaxHeight(),
                ) {
                  Spacer(Modifier.height(12.dp))
                  KhataTab.entries.forEach { tab ->
                    val selected = currentTab == tab
                    NavigationRailItem(
                      selected = selected,
                      onClick = { currentTab = tab },
                      icon = {
                        Icon(
                          imageVector = if (selected) tab.selectedIcon else tab.icon,
                          contentDescription = stringResource(tab.labelRes),
                        )
                      },
                      label = { Text(stringResource(tab.labelRes)) },
                      modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                    )
                  }
                }
              }

              Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                when (currentTab) {
                  KhataTab.HOME -> HomeScreen(
                    state = state,
                    onSelectWallet = vm::selectWallet,
                    onToggleShortAmounts = vm::toggleShortAmounts,
                    onAddEntry = {
                      editingTx = null
                      showAddTxSheet = true
                    },
                    onAddTransfer = {
                      editingTransfer = null
                      showAddTransferSheet = true
                    },
                    onParseSms = { showSmsParserSheet = true },
                    onExportBackup = triggerExport,
                    onSeeAllLedger = { currentTab = KhataTab.LEDGER },
                    onOpenAccounts = { currentTab = KhataTab.ACCOUNTS },
                    onOpenDps = { planUuid ->
                      showDpsPage = true
                      selectedDpsPlanUuid = planUuid
                    },
                    onSelectTx = { selectedTx = it },
                    onSelectTransfer = { selectedTransfer = it },
                    onLogRecurring = vm::logRecurringNow,
                  )

                  KhataTab.LEDGER -> LedgerScreen(
                    state = state,
                    onSelectWallet = vm::selectWallet,
                    onFilterChange = vm::setLedgerFilter,
                    onSearchChange = vm::setSearchQuery,
                    onToggleAllWallets = vm::setAllWalletsInLedger,
                    onParseSms = { showSmsParserSheet = true },
                    onExportPdf = { showPdfExportSheet = true },
                    onSelectTx = { selectedTx = it },
                    onSelectTransfer = { selectedTransfer = it },
                  )

                  KhataTab.ACCOUNTS -> AccountsDpsScreen(
                    state = state,
                    onSelectWallet = vm::selectWallet,
                    onAddAccount = {
                      editingAccount = null
                      showAccountSheet = true
                    },
                    onEditAccount = {
                      editingAccount = it
                      showAccountSheet = true
                    },
                    onAddDpsPlan = {
                      editingDpsPlan = null
                      showDpsPlanSheet = true
                    },
                    onEditDpsPlan = {
                      editingDpsPlan = it
                      showDpsPlanSheet = true
                    },
                    onOpenDpsPage = {
                      selectedDpsPlanUuid = null
                      showDpsPage = true
                    },
                    onOpenDpsPlan = { plan ->
                      showDpsPage = true
                      selectedDpsPlanUuid = plan.uuid
                    },
                    onAddDpsInstallment = { plan ->
                      editingDpsInstallment = null
                      dpsPrefillDate = null
                      dpsPrefillNote = null
                      dpsPlanForInstallment = plan
                    },
                    onCopiedMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                  )

                  KhataTab.ANALYTICS -> AnalyticsScreen(
                    state = state,
                    onSelectWallet = vm::selectWallet,
                    onToggleRecurring = vm::toggleRecurringActive,
                    onLogRecurring = vm::logRecurringNow,
                    onAddRecurring = {
                      editingRecurring = null
                      showRecurringSheet = true
                    },
                    onEditRecurring = {
                      editingRecurring = it
                      showRecurringSheet = true
                    },
                    onExportPdf = { showPdfExportSheet = true },
                    onOpenCategoryInLedger = { category, allWallets ->
                      vm.setLedgerFilter(com.example.ui.LedgerFilter.EXPENSE)
                      vm.setAllWalletsInLedger(allWallets)
                      vm.setSearchQuery(category)
                      currentTab = KhataTab.LEDGER
                    },
                  )

                  KhataTab.MORE -> MoreScreen(
                    state = state,
                    onToggleShortAmounts = vm::toggleShortAmounts,
                    onToggleDeductDps = vm::toggleDeductDps,
                    onOpenDpsPage = {
                      selectedDpsPlanUuid = null
                      showDpsPage = true
                    },
                    onEditProfile = { showEditProfileSheet = true },
                    onAddWallet = {
                      editingWallet = null
                      showWalletSheet = true
                    },
                    onEditWallet = {
                      editingWallet = it
                      showWalletSheet = true
                    },
                    onAddContact = {
                      editingContact = null
                      showContactSheet = true
                    },
                    onEditContact = {
                      editingContact = it
                      showContactSheet = true
                    },
                    onAddCategory = {
                      editingCategory = null
                      showCategorySheet = true
                    },
                    onEditCategory = {
                      editingCategory = it
                      showCategorySheet = true
                    },
                    onDeleteCategory = vm::deleteCategory,
                    onExportPdf = { showPdfExportSheet = true },
                    onExportBackup = triggerExport,
                    onImportBackup = triggerImport,
                    onRestoreBundled = vm::restoreBundledBackup,
                  )
                }
              }
            }
          }
        }
      }

      // Transaction Detail Sheet
      selectedTx?.let { tx ->
        TransactionDetailSheet(
          tx = tx,
          currencyCode = walletMap[tx.walletUuid]?.currencyCode ?: "BDT",
          accountLabel = tx.accountUuid?.let { accountMap[it]?.let { a -> "${a.bankName} (${a.name})" } },
          onEdit = {
            editingTx = tx
            selectedTx = null
            showAddTxSheet = true
          },
          onDelete = {
            vm.deleteTransaction(tx)
            selectedTx = null
          },
          onDismiss = { selectedTx = null },
        )
      }

      // Add / Edit Transaction Sheet
      if (showAddTxSheet) {
        val defaultWallet = state.selectedWallet?.uuid ?: state.wallets.firstOrNull()?.uuid.orEmpty()
        AddEditTransactionSheet(
          existing = editingTx,
          wallets = state.wallets,
          defaultWalletUuid = defaultWallet,
          accounts = state.accounts,
          incomeCategories = state.allCategoryNamesIncome,
          expenseCategories = state.allCategoryNamesExpense,
          onSave = { wUuid, aUuid, type, amt, cat, note, date, newUri, remove ->
            vm.saveTransaction(
              existingUuid = editingTx?.uuid,
              walletUuid = wUuid,
              accountUuid = aUuid,
              type = type,
              amount = amt,
              category = cat,
              note = note,
              date = date,
              existingReceiptPath = editingTx?.receiptPath,
              newReceiptUri = newUri,
              removeReceipt = remove,
            )
            showAddTxSheet = false
            editingTx = null
          },
          onDismiss = {
            showAddTxSheet = false
            editingTx = null
          },
        )
      }

      // Transfer Detail Sheet
      selectedTransfer?.let { tr ->
        val fromCurr = walletMap[tr.fromWalletUuid]?.currencyCode ?: "SAR"
        val toCurr = walletMap[tr.toWalletUuid]?.currencyCode ?: "BDT"
        TransferDetailSheet(
          transfer = tr,
          fromCurrency = fromCurr,
          toCurrency = toCurr,
          fromLabel = tr.fromAccountUuid?.let { accountMap[it]?.bankName } ?: "$fromCurr Cash",
          toLabel = tr.toAccountUuid?.let { accountMap[it]?.bankName } ?: "$toCurr Cash",
          onEdit = {
            editingTransfer = tr
            selectedTransfer = null
            showAddTransferSheet = true
          },
          onDelete = {
            vm.deleteTransfer(tr)
            selectedTransfer = null
          },
          onDismiss = { selectedTransfer = null },
        )
      }

      // Add / Edit Transfer Sheet
      if (showAddTransferSheet) {
        val defaultFrom = state.selectedWallet?.uuid ?: state.wallets.firstOrNull()?.uuid.orEmpty()
        AddTransferSheet(
          existing = editingTransfer,
          wallets = state.wallets,
          defaultFromWalletUuid = defaultFrom,
          accounts = state.accounts,
          defaultRate = state.remittanceStats.weightedAvgRate.takeIf { it > 0 } ?: 32.0,
          onSave = { fromW, toW, fromA, toA, fromAmt, toAmt, fee, method, ref, date, note ->
            vm.saveTransfer(
              existingUuid = editingTransfer?.uuid?.ifEmpty { null },
              fromWalletUuid = fromW,
              toWalletUuid = toW,
              fromAccountUuid = fromA,
              toAccountUuid = toA,
              fromAmount = fromAmt,
              toAmount = toAmt,
              fee = fee,
              method = method,
              reference = ref,
              date = date,
              note = note,
            )
            showAddTransferSheet = false
            editingTransfer = null
          },
          onDismiss = {
            showAddTransferSheet = false
            editingTransfer = null
          },
        )
      }

      // Add / Edit Account Sheet
      if (showAccountSheet) {
        val walletUuid = editingAccount?.walletUuid ?: state.selectedWallet?.uuid.orEmpty()
        AddEditAccountSheet(
          existing = editingAccount,
          walletUuid = walletUuid,
          onSave = { name, bank, no, opening, active ->
            vm.saveAccount(editingAccount?.uuid, walletUuid, name, bank, no, opening, active)
            showAccountSheet = false
            editingAccount = null
          },
          onDelete = editingAccount?.let { acc ->
            {
              vm.deleteAccount(acc)
              showAccountSheet = false
              editingAccount = null
            }
          },
          onDismiss = {
            showAccountSheet = false
            editingAccount = null
          },
        )
      }

      // Add / Edit DPS Plan Sheet
      if (showDpsPlanSheet) {
        val defaultWallet = editingDpsPlan?.walletUuid ?: state.selectedWallet?.uuid ?: state.wallets.firstOrNull()?.uuid.orEmpty()
        AddEditDpsPlanSheet(
          existing = editingDpsPlan,
          wallets = state.wallets,
          defaultWalletUuid = defaultWallet,
          onSave = { wUuid, name, monthly, months, rate, startDate, closed, receivedOn, receivedAmt, payoutInterest, payoutDeduction ->
            vm.saveDpsPlan(
              existingUuid = editingDpsPlan?.uuid,
              walletUuid = wUuid,
              name = name,
              monthlyAmount = monthly,
              months = months,
              rate = rate,
              startDate = startDate,
              closed = closed,
              receivedOn = receivedOn,
              receivedAmount = receivedAmt,
              payoutInterest = payoutInterest,
              payoutDeduction = payoutDeduction,
            )
            showDpsPlanSheet = false
            editingDpsPlan = null
          },
          onDelete = editingDpsPlan?.let { plan ->
            {
              vm.deleteDpsPlan(plan)
              if (selectedDpsPlanUuid == plan.uuid) selectedDpsPlanUuid = null
              showDpsPlanSheet = false
              editingDpsPlan = null
            }
          },
          onDismiss = {
            showDpsPlanSheet = false
            editingDpsPlan = null
          },
        )
      }

      // Add / Edit DPS Installment Sheet
      dpsPlanForInstallment?.let { plan ->
        AddDpsInstallmentSheet(
          plan = plan,
          existing = editingDpsInstallment,
          defaultDate = dpsPrefillDate,
          defaultNote = dpsPrefillNote,
          onSave = { amt, date, note ->
            vm.saveDpsInstallment(editingDpsInstallment?.uuid, plan.uuid, amt, date, note)
            dpsPlanForInstallment = null
            editingDpsInstallment = null
            dpsPrefillDate = null
            dpsPrefillNote = null
          },
          onDelete = editingDpsInstallment?.let { inst ->
            {
              vm.deleteDpsInstallment(inst)
              dpsPlanForInstallment = null
              editingDpsInstallment = null
              dpsPrefillDate = null
              dpsPrefillNote = null
            }
          },
          onDismiss = {
            dpsPlanForInstallment = null
            editingDpsInstallment = null
            dpsPrefillDate = null
            dpsPrefillNote = null
          },
        )
      }

      // Add / Edit Recurring Reminder Sheet
      if (showRecurringSheet) {
        val defaultWallet = editingRecurring?.walletUuid ?: state.selectedWallet?.uuid ?: state.wallets.firstOrNull()?.uuid.orEmpty()
        AddEditRecurringSheet(
          existing = editingRecurring,
          wallets = state.wallets,
          defaultWalletUuid = defaultWallet,
          incomeCategories = state.allCategoryNamesIncome,
          expenseCategories = state.allCategoryNamesExpense,
          onSave = { wUuid, type, amt, cat, note, freq, nextDate, active ->
            vm.saveRecurring(editingRecurring?.id, wUuid, type, amt, cat, note, freq, nextDate, active)
            showRecurringSheet = false
            editingRecurring = null
          },
          onDelete = editingRecurring?.let { r ->
            {
              vm.deleteRecurring(r)
              showRecurringSheet = false
              editingRecurring = null
            }
          },
          onDismiss = {
            showRecurringSheet = false
            editingRecurring = null
          },
        )
      }

      // Add / Edit Wallet Sheet
      if (showWalletSheet) {
        AddEditWalletSheet(
          existing = editingWallet,
          onSave = { curr, country, role, opening, closed ->
            vm.saveWallet(editingWallet?.uuid, curr, country, role, opening, closed)
            showWalletSheet = false
            editingWallet = null
          },
          onDelete = editingWallet?.let { w ->
            if (state.wallets.size > 1) {
              {
                vm.deleteWallet(w)
                showWalletSheet = false
                editingWallet = null
              }
            } else {
              null
            }
          },
          onDismiss = {
            showWalletSheet = false
            editingWallet = null
          },
        )
      }

      // Edit Profile Sheet
      if (showEditProfileSheet) {
        EditProfileSheet(
          profile = state.profile,
          onSave = { name, email, tz ->
            vm.updateProfile(name, email, tz)
            showEditProfileSheet = false
          },
          onDismiss = { showEditProfileSheet = false },
        )
      }

      // Add / Edit Category Sheet
      if (showCategorySheet) {
        AddEditCategorySheet(
          existing = editingCategory,
          onSave = { name, type ->
            vm.saveCategory(editingCategory?.uuid, name, type)
            showCategorySheet = false
            editingCategory = null
          },
          onDelete = editingCategory?.let { c ->
            {
              vm.deleteCategory(c)
              showCategorySheet = false
              editingCategory = null
            }
          },
          onDismiss = {
            showCategorySheet = false
            editingCategory = null
          },
        )
      }

      // Add / Edit Contact Sheet
      if (showContactSheet) {
        AddEditContactSheet(
          existing = editingContact,
          onSave = { name, company, phone, email, address, note ->
            vm.saveContact(editingContact?.uuid, name, company, phone, email, address, note)
            showContactSheet = false
            editingContact = null
          },
          onDelete = editingContact?.let { c ->
            {
              vm.deleteContact(c)
              showContactSheet = false
              editingContact = null
            }
          },
          onDismiss = {
            showContactSheet = false
            editingContact = null
          },
        )
      }

      // Smart Bank SMS Auto-Parser Sheet (zero-permission offline paste)
      if (showSmsParserSheet) {
        val defaultWallet = state.selectedWallet?.uuid ?: state.wallets.firstOrNull()?.uuid.orEmpty()
        BankSmsParserSheet(
          wallets = state.wallets,
          defaultWalletUuid = defaultWallet,
          accounts = state.accounts,
          incomeCategories = state.allCategoryNamesIncome,
          expenseCategories = state.allCategoryNamesExpense,
          onSaveParsedTransaction = { wUuid, aUuid, type, amt, cat, note, date ->
            vm.saveTransaction(
              existingUuid = null,
              walletUuid = wUuid,
              accountUuid = aUuid,
              type = type,
              amount = amt,
              category = cat,
              note = note,
              date = date,
              existingReceiptPath = null,
              newReceiptUri = null,
              removeReceipt = false,
            )
            showSmsParserSheet = false
          },
          onSaveAsTransfer = { fromWalletUuid, amount, date, note ->
            val targetWalletUuid = state.wallets.firstOrNull { it.uuid != fromWalletUuid }?.uuid ?: fromWalletUuid
            val isSameWallet = fromWalletUuid == targetWalletUuid
            val defaultRate = state.remittanceStats.weightedAvgRate.takeIf { it > 0 } ?: 32.0
            editingTransfer = TransferEntity(
              uuid = "",
              fromWalletUuid = fromWalletUuid,
              toWalletUuid = targetWalletUuid,
              fromAccountUuid = null,
              toAccountUuid = null,
              fromAmount = amount,
              toAmount = if (isSameWallet) amount else amount * defaultRate,
              fee = 0.0,
              rate = if (isSameWallet) 1.0 else defaultRate,
              method = null,
              reference = null,
              date = date,
              note = note,
            )
            showSmsParserSheet = false
            showAddTransferSheet = true
          },
          onDismiss = { showSmsParserSheet = false },
        )
      }

      // Formatted PDF Statement Export Sheet (Save / Print / Share)
      if (showPdfExportSheet) {
        PdfExportSheet(
          state = state,
          isBusy = isGeneratingPdf,
          onSavePdf = { data ->
            pendingPdfData = data
            pdfSaveLauncher.launch(data.suggestedFileName)
          },
          onSharePdf = { data ->
            scope.launch {
              isGeneratingPdf = true
              runCatching {
                withContext(Dispatchers.IO) {
                  PdfStatementGenerator.sharePdf(context, data)
                }
              }.onSuccess {
                showPdfExportSheet = false
              }.onFailure { err ->
                snackbarHostState.showSnackbar("Share failed: ${err.message}")
              }
              isGeneratingPdf = false
            }
          },
          onPrintPdf = { data ->
            runCatching {
              PdfStatementGenerator.printPdf(context, data)
              showPdfExportSheet = false
            }.onFailure { err ->
              scope.launch {
                snackbarHostState.showSnackbar("Print failed: ${err.message}")
              }
            }
          },
          onDismiss = {
            if (!isGeneratingPdf) showPdfExportSheet = false
          },
        )
      }
    }
  }
}
