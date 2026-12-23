package com.example.ui.sheets

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.ContactEntity
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.data.model.TransferEntity
import com.example.data.model.WalletEntity
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransferSheet(
  existing: TransferEntity? = null,
  wallets: List<WalletEntity>,
  defaultFromWalletUuid: String,
  accounts: List<AccountEntity>,
  defaultRate: Double,
  onSave: (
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
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var fromWalletUuid by remember { mutableStateOf(existing?.fromWalletUuid ?: defaultFromWalletUuid) }
  var toWalletUuid by remember {
    mutableStateOf(
      existing?.toWalletUuid
        ?: wallets.firstOrNull { it.uuid != defaultFromWalletUuid }?.uuid
        ?: defaultFromWalletUuid,
    )
  }
  var fromAccountUuid by remember { mutableStateOf(existing?.fromAccountUuid) }
  var toAccountUuid by remember { mutableStateOf(existing?.toAccountUuid) }
  var fromAmountText by remember {
    mutableStateOf(existing?.fromAmount?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: "")
  }
  var toAmountText by remember {
    mutableStateOf(existing?.toAmount?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: "")
  }
  var feeText by remember {
    mutableStateOf(existing?.fee?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: "0")
  }
  var method by remember { mutableStateOf(existing?.method ?: "") }
  var reference by remember { mutableStateOf(existing?.reference ?: "") }
  var date by remember { mutableStateOf(existing?.date ?: KhataFormatters.todayIso()) }
  var note by remember { mutableStateOf(existing?.note ?: "") }

  val fromCurr = wallets.firstOrNull { it.uuid == fromWalletUuid }?.currencyCode ?: "SAR"
  val toCurr = wallets.firstOrNull { it.uuid == toWalletUuid }?.currencyCode ?: "BDT"
  val fromAccounts = accounts.filter { it.walletUuid == fromWalletUuid }
  val toAccounts = accounts.filter { it.walletUuid == toWalletUuid }
  val fromVal = fromAmountText.trim().toDoubleOrNull()
  val toVal = toAmountText.trim().toDoubleOrNull() ?: if (fromWalletUuid == toWalletUuid) fromVal else null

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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        if (existing == null || existing.uuid.isEmpty()) "New Transfer / Remittance" else "Edit Transfer / Remittance",
        style = MaterialTheme.typography.titleLarge,
      )

      Text("From Wallet", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        wallets.forEach { w ->
          FilterChip(
            selected = fromWalletUuid == w.uuid,
            onClick = {
              fromWalletUuid = w.uuid
              fromAccountUuid = null
            },
            label = { Text("${KhataFormatters.countryFlag(w.countryCode)} ${w.currencyCode}") },
          )
        }
      }

      if (fromAccounts.isNotEmpty()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = fromAccountUuid == null, onClick = { fromAccountUuid = null }, label = { Text("Cash") })
          fromAccounts.forEach { a ->
            FilterChip(selected = fromAccountUuid == a.uuid, onClick = { fromAccountUuid = a.uuid }, label = { Text(a.bankName) })
          }
        }
      }

      Text("To Wallet", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        wallets.forEach { w ->
          FilterChip(
            selected = toWalletUuid == w.uuid,
            onClick = {
              toWalletUuid = w.uuid
              toAccountUuid = null
              if (fromWalletUuid == toWalletUuid) toAmountText = fromAmountText
            },
            label = { Text("${KhataFormatters.countryFlag(w.countryCode)} ${w.currencyCode}") },
          )
        }
      }

      if (toAccounts.isNotEmpty()) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(selected = toAccountUuid == null, onClick = { toAccountUuid = null }, label = { Text("Cash") })
          toAccounts.forEach { a ->
            FilterChip(selected = toAccountUuid == a.uuid, onClick = { toAccountUuid = a.uuid }, label = { Text(a.bankName) })
          }
        }
      }

      OutlinedTextField(
        value = fromAmountText,
        onValueChange = { input ->
          fromAmountText = input
          val v = input.trim().toDoubleOrNull()
          if (v != null && fromCurr == toCurr) {
            toAmountText = input
          } else if (v != null && fromCurr == "SAR" && toCurr == "BDT" && defaultRate > 0) {
            toAmountText = String.format(Locale.US, "%.2f", v * defaultRate)
          }
        },
        label = { Text("Send Amount ($fromCurr)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("transfer_from_amount"),
      )

      if (fromCurr != toCurr) {
        OutlinedTextField(
          value = toAmountText,
          onValueChange = { toAmountText = it },
          label = { Text("Receive Amount ($toCurr)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      OutlinedTextField(
        value = feeText,
        onValueChange = { feeText = it },
        label = { Text("Fee ($fromCurr)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = method,
        onValueChange = { method = it },
        label = { Text("Method (e.g. Barq, UrPay, Bank)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = reference,
        onValueChange = { reference = it },
        label = { Text("Reference (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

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
        label = { Text("Note (optional)") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
          Text(stringResource(R.string.cancel))
        }
        Button(
          onClick = {
            val f = fromVal ?: return@Button
            val t = toVal ?: f
            val fee = feeText.trim().toDoubleOrNull() ?: 0.0
            onSave(fromWalletUuid, toWalletUuid, fromAccountUuid, toAccountUuid, f, t, fee, method, reference, date, note)
          },
          enabled = fromVal != null && fromVal > 0 && toVal != null && toVal > 0,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("transfer_save_btn"),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditAccountSheet(
  existing: AccountEntity?,
  walletUuid: String,
  onSave: (name: String, bankName: String, accountNo: String, openingBalance: Double, isActive: Boolean) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var bankName by remember { mutableStateOf(existing?.bankName ?: "") }
  var holderName by remember { mutableStateOf(existing?.name ?: "") }
  var accountNo by remember { mutableStateOf(existing?.accountNo ?: "") }
  var opening by remember { mutableStateOf(existing?.openingBalance?.toString() ?: "0") }
  var isActive by remember { mutableStateOf(existing?.isActive ?: true) }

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
      Text(if (existing == null) "Add Bank Account" else "Edit Bank Account", style = MaterialTheme.typography.titleLarge)
      OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = holderName, onValueChange = { holderName = it }, label = { Text("Account Holder / Label") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = accountNo, onValueChange = { accountNo = it }, label = { Text("Account Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(
        value = opening,
        onValueChange = { opening = it },
        label = { Text("Opening Balance") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Active Account", style = MaterialTheme.typography.titleSmall)
        Switch(checked = isActive, onCheckedChange = { isActive = it })
      }
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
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
        } else {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.cancel))
          }
        }
        Button(
          onClick = {
            if (bankName.isNotBlank()) {
              onSave(holderName.ifBlank { bankName }, bankName, accountNo, opening.toDoubleOrNull() ?: 0.0, isActive)
            }
          },
          enabled = bankName.isNotBlank(),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDpsInstallmentSheet(
  plan: DpsPlanEntity,
  existing: DpsInstallmentEntity? = null,
  defaultDate: String? = null,
  defaultNote: String? = null,
  onSave: (amount: Double, date: String, note: String) -> Unit,
  onDelete: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var amount by remember {
    val initial = existing?.amount ?: plan.monthlyAmount
    mutableStateOf(
      if (initial % 1.0 == 0.0) initial.toInt().toString()
      else String.format(Locale.US, "%.2f", initial),
    )
  }
  var date by remember { mutableStateOf(existing?.date ?: defaultDate ?: KhataFormatters.todayIso()) }
  var note by remember { mutableStateOf(existing?.note ?: defaultNote ?: "") }
  val amtVal = amount.trim().toDoubleOrNull()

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
      Text(
        if (existing == null) "Record Installment" else "Edit Installment",
        style = MaterialTheme.typography.titleLarge,
      )
      Text(plan.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      OutlinedTextField(
        value = amount,
        onValueChange = { amount = it },
        label = { Text("Amount") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note / SMS reference") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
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
        } else {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.cancel))
          }
        }
        Button(
          onClick = { amtVal?.let { if (it > 0) onSave(it, date, note) } },
          enabled = amtVal != null && amtVal > 0,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditContactSheet(
  existing: ContactEntity?,
  onSave: (name: String, company: String, phone: String, email: String, address: String, note: String) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var company by remember { mutableStateOf(existing?.company ?: "") }
  var phone by remember { mutableStateOf(existing?.phone ?: "") }
  var email by remember { mutableStateOf(existing?.email ?: "") }
  var address by remember { mutableStateOf(existing?.address ?: "") }
  var note by remember { mutableStateOf(existing?.note ?: "") }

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
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(if (existing == null) "Add Contact" else "Edit Contact", style = MaterialTheme.typography.titleLarge)
      OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = company, onValueChange = { company = it }, label = { Text("Company") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (onDelete != null) {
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
        } else {
          OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.cancel))
          }
        }
        Button(
          onClick = { if (name.isNotBlank()) onSave(name, company, phone, email, address, note) },
          enabled = name.isNotBlank(),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(stringResource(R.string.save))
        }
      }
    }
  }
}
