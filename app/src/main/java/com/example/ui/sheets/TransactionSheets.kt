package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.WalletEntity
import com.example.ui.components.FullScreenReceiptDialog
import com.example.ui.components.rememberFileBitmap
import com.example.ui.theme.AmountDisplayStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionDetailSheet(
  tx: TransactionEntity,
  currencyCode: String,
  accountLabel: String?,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val isIncome = tx.type == "income"
  val tint = if (isIncome) semantic.income else semantic.expense
  val receiptBitmap = rememberFileBitmap(tx.receiptPath)
  var showFullReceipt by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = if (isIncome) semantic.incomeContainer else semantic.expenseContainer,
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = "${if (isIncome) "Income" else "Expense"} · ${tx.category}",
            style = MaterialTheme.typography.labelLarge,
            color = tint,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
        Text(
          text = KhataFormatters.formatDateDisplay(tx.date),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = KhataFormatters.formatExactMoney(if (isIncome) tx.amount else -tx.amount, currencyCode),
        style = AmountDisplayStyle,
        color = tint,
      )

      HorizontalDivider(color = semantic.cardBorder)

      DetailKeyValue("Wallet", currencyCode)
      DetailKeyValue("Account", accountLabel ?: "Cash / Unassigned")
      if (tx.note.isNotBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "Note",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = tx.note,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.padding(12.dp),
            )
          }
        }
      }

      if (receiptBitmap != null && tx.receiptPath != null) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = stringResource(R.string.receipt_photo),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(210.dp)
              .clip(RoundedCornerShape(14.dp))
              .clickable { showFullReceipt = true },
          ) {
            Image(
              bitmap = receiptBitmap,
              contentDescription = stringResource(R.string.receipt_photo),
              contentScale = ContentScale.Crop,
              modifier = Modifier.matchParentSize(),
            )
            Surface(
              color = Color.Black.copy(alpha = 0.55f),
              shape = RoundedCornerShape(10.dp),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  Icons.Rounded.ZoomIn,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
                Text("Zoom", style = MaterialTheme.typography.labelSmall, color = Color.White)
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDelete,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.expense),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.delete))
        }
        Button(
          onClick = onEdit,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.edit))
        }
      }
    }
  }

  if (showFullReceipt && tx.receiptPath != null) {
    FullScreenReceiptDialog(
      path = tx.receiptPath,
      onDismiss = { showFullReceipt = false },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditTransactionSheet(
  existing: TransactionEntity?,
  wallets: List<WalletEntity>,
  defaultWalletUuid: String,
  accounts: List<AccountEntity>,
  incomeCategories: List<String>,
  expenseCategories: List<String>,
  onSave: (
    walletUuid: String,
    accountUuid: String?,
    type: String,
    amount: Double,
    category: String,
    note: String,
    date: String,
    newReceiptUri: Uri?,
    removeReceipt: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var type by remember { mutableStateOf(existing?.type ?: "expense") }
  var walletUuid by remember { mutableStateOf(existing?.walletUuid ?: defaultWalletUuid) }
  var accountUuid by remember { mutableStateOf(existing?.accountUuid) }
  var amountText by remember {
    mutableStateOf(
      existing?.amount?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.2f", it)
      } ?: "",
    )
  }
  val activeCategories = if (type == "income") incomeCategories else expenseCategories
  var category by remember { mutableStateOf(existing?.category ?: activeCategories.firstOrNull() ?: "Other") }
  var note by remember { mutableStateOf(existing?.note ?: "") }
  var date by remember { mutableStateOf(existing?.date ?: KhataFormatters.todayIso()) }
  var newReceiptUri by remember { mutableStateOf<Uri?>(null) }
  var removeReceipt by remember { mutableStateOf(false) }

  val photoPicker = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
  ) { uri ->
    if (uri != null) {
      newReceiptUri = uri
      removeReceipt = false
    }
  }

  val walletAccounts = accounts.filter { it.walletUuid == walletUuid }
  val parsedAmount = amountText.trim().replace(",", "").toDoubleOrNull()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (existing == null) "Add Ledger Entry" else "Edit Entry",
        style = MaterialTheme.typography.titleLarge,
      )

      // Type toggle
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        val expSelected = type == "expense"
        Surface(
          onClick = {
            type = "expense"
            if (category !in expenseCategories) category = expenseCategories.firstOrNull() ?: "Food"
          },
          shape = RoundedCornerShape(12.dp),
          color = if (expSelected) semantic.expenseContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.weight(1f).testTag("entry_type_expense"),
        ) {
          Text(
            text = "Expense",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (expSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (expSelected) semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
          )
        }
        Surface(
          onClick = {
            type = "income"
            if (category !in incomeCategories) category = incomeCategories.firstOrNull() ?: "Salary"
          },
          shape = RoundedCornerShape(12.dp),
          color = if (!expSelected) semantic.incomeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.weight(1f).testTag("entry_type_income"),
        ) {
          Text(
            text = "Income",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (!expSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (!expSelected) semantic.income else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 12.dp),
          )
        }
      }

      // Wallet selector
      if (wallets.size > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          wallets.forEach { w ->
            FilterChip(
              selected = walletUuid == w.uuid,
              onClick = {
                walletUuid = w.uuid
                if (accountUuid != null && accounts.none { it.uuid == accountUuid && it.walletUuid == w.uuid }) {
                  accountUuid = null
                }
              },
              label = { Text("${KhataFormatters.countryFlag(w.countryCode)} ${w.currencyCode}") },
            )
          }
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it },
        label = { Text("Amount") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("entry_amount_input"),
      )

      Text("Category", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        activeCategories.forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat) },
          )
        }
      }

      if (walletAccounts.isNotEmpty()) {
        Text("Account", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          FilterChip(
            selected = accountUuid == null,
            onClick = { accountUuid = null },
            label = { Text("Cash / None") },
          )
          walletAccounts.forEach { acc ->
            FilterChip(
              selected = accountUuid == acc.uuid,
              onClick = { accountUuid = acc.uuid },
              label = { Text(acc.bankName) },
            )
          }
        }
      }

      OutlinedTextField(
        value = date,
        onValueChange = { date = it },
        label = { Text("Date (YYYY-MM-DD)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = note,
        onValueChange = { note = it },
        label = { Text("Note") },
        maxLines = 4,
        modifier = Modifier.fillMaxWidth().testTag("entry_note_input"),
      )

      // Zero-permission Photo Picker for receipt attachment
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        TextButton(
          onClick = {
            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
          },
        ) {
          Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = when {
              newReceiptUri != null -> "Receipt Selected"
              !removeReceipt && !existing?.receiptPath.isNullOrBlank() -> "Change Receipt"
              else -> stringResource(R.string.attach_receipt)
            },
          )
        }
        if (newReceiptUri != null || (!removeReceipt && !existing?.receiptPath.isNullOrBlank())) {
          TextButton(
            onClick = {
              newReceiptUri = null
              removeReceipt = true
            },
          ) {
            Text(stringResource(R.string.remove_receipt), color = semantic.expense)
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
          Text(stringResource(R.string.cancel))
        }
        Button(
          onClick = {
            val amt = parsedAmount ?: return@Button
            if (amt > 0.0) {
              onSave(walletUuid, accountUuid, type, amt, category, note, date, newReceiptUri, removeReceipt)
            }
          },
          enabled = parsedAmount != null && parsedAmount > 0.0,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("entry_save_btn"),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferDetailSheet(
  transfer: TransferEntity,
  fromCurrency: String,
  toCurrency: String,
  fromLabel: String,
  toLabel: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val isCross = fromCurrency != toCurrency
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          color = if (isCross) semantic.amberContainer else semantic.transferContainer,
          shape = RoundedCornerShape(10.dp),
        ) {
          Text(
            text = if (isCross) "$fromCurrency → $toCurrency Remittance" else "Internal Transfer",
            style = MaterialTheme.typography.labelLarge,
            color = if (isCross) semantic.amber else semantic.transfer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
        Text(
          text = KhataFormatters.formatDateDisplay(transfer.date),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Text(
        text = KhataFormatters.formatExactMoney(transfer.fromAmount, fromCurrency),
        style = AmountDisplayStyle,
        color = if (isCross) semantic.amber else semantic.transfer,
      )
      if (isCross) {
        Text(
          text = "Received: ${KhataFormatters.formatExactMoney(transfer.toAmount, toCurrency)} (Rate 1:${String.format(Locale.US, "%.3f", transfer.rate)})",
          style = AmountRowStyle,
          color = semantic.income,
        )
      }

      HorizontalDivider(color = semantic.cardBorder)
      DetailKeyValue("From", fromLabel)
      DetailKeyValue("To", toLabel)
      if (transfer.fee > 0) DetailKeyValue("Fee", KhataFormatters.formatExactMoney(transfer.fee, fromCurrency))
      transfer.method?.let { DetailKeyValue("Method", it) }
      transfer.reference?.let { DetailKeyValue("Reference", it) }
      transfer.note?.let { DetailKeyValue("Note", it) }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 8.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = onDelete,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.expense),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.delete))
        }
        Button(
          onClick = onEdit,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.edit))
        }
      }
    }
  }
}

@Composable
internal fun DetailKeyValue(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.Top,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
