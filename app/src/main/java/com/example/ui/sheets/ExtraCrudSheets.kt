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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CategoryEntity
import com.example.data.model.DpsPlanEntity
import com.example.data.model.RecurringEntity
import com.example.data.model.UserProfile
import com.example.data.model.WalletEntity
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditDpsPlanSheet(
  existing: DpsPlanEntity?,
  wallets: List<WalletEntity>,
  defaultWalletUuid: String,
  onSave: (
    walletUuid: String,
    name: String,
    monthlyAmount: Double,
    months: Int,
    rate: Double,
    startDate: String,
    closed: Boolean,
    receivedOn: String?,
    receivedAmount: Double?,
    payoutInterest: Double?,
    payoutDeduction: Double?,
  ) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var walletUuid by remember { mutableStateOf(existing?.walletUuid ?: defaultWalletUuid) }
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var monthlyText by remember {
    mutableStateOf(existing?.monthlyAmount?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: "")
  }
  var monthsText by remember { mutableStateOf(existing?.months?.toString() ?: "10") }
  var rateText by remember { mutableStateOf(existing?.rate?.toString() ?: "0") }
  var startDate by remember { mutableStateOf(existing?.startDate ?: KhataFormatters.todayIso()) }
  var closed by remember { mutableStateOf(existing?.closed ?: false) }
  var receivedOn by remember { mutableStateOf(existing?.receivedOn ?: "") }
  var receivedAmountText by remember { mutableStateOf(existing?.receivedAmount?.toString() ?: "") }
  var payoutInterestText by remember { mutableStateOf(existing?.payoutInterest?.toString() ?: "") }
  var payoutDeductionText by remember { mutableStateOf(existing?.payoutDeduction?.toString() ?: "") }

  val monthlyVal = monthlyText.trim().toDoubleOrNull()
  val monthsVal = monthsText.trim().toIntOrNull()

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
      Text(if (existing == null) "New DPS / Committee Plan" else "Edit DPS Plan", style = MaterialTheme.typography.titleLarge)

      if (wallets.size > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          wallets.forEach { w ->
            FilterChip(
              selected = walletUuid == w.uuid,
              onClick = { walletUuid = w.uuid },
              label = { Text("${KhataFormatters.countryFlag(w.countryCode)} ${w.currencyCode}") },
            )
          }
        }
      }

      OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Plan Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = monthlyText,
          onValueChange = { monthlyText = it },
          label = { Text("Monthly Amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = monthsText,
          onValueChange = { monthsText = it },
          label = { Text("Months") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = rateText,
          onValueChange = { rateText = it },
          label = { Text("Interest %") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
        OutlinedTextField(
          value = startDate,
          onValueChange = { startDate = it },
          label = { Text("Start Date") },
          singleLine = true,
          modifier = Modifier.weight(1f),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("Closed / Payout Received", style = MaterialTheme.typography.titleSmall)
          Text(
            "Closed plans are not deducted from available balance",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = closed, onCheckedChange = { closed = it })
      }
      if (closed) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = receivedOn,
            onValueChange = { receivedOn = it },
            label = { Text("Received Date") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = receivedAmountText,
            onValueChange = { receivedAmountText = it },
            label = { Text("Received Amount") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = payoutInterestText,
            onValueChange = { payoutInterestText = it },
            label = { Text("Payout Interest") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = payoutDeductionText,
            onValueChange = { payoutDeductionText = it },
            label = { Text("Deduction / Fee") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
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
            if (name.isNotBlank() && monthlyVal != null && monthlyVal > 0 && monthsVal != null && monthsVal > 0) {
              onSave(
                walletUuid,
                name,
                monthlyVal,
                monthsVal,
                rateText.trim().toDoubleOrNull() ?: 0.0,
                startDate,
                closed,
                receivedOn.ifBlank { null },
                receivedAmountText.trim().toDoubleOrNull(),
                payoutInterestText.trim().toDoubleOrNull(),
                payoutDeductionText.trim().toDoubleOrNull(),
              )
            }
          },
          enabled = name.isNotBlank() && monthlyVal != null && monthlyVal > 0 && monthsVal != null && monthsVal > 0,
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
fun AddEditRecurringSheet(
  existing: RecurringEntity?,
  wallets: List<WalletEntity>,
  defaultWalletUuid: String,
  incomeCategories: List<String>,
  expenseCategories: List<String>,
  onSave: (
    walletUuid: String,
    type: String,
    amount: Double,
    category: String,
    note: String,
    frequency: String,
    nextDate: String,
    isActive: Boolean,
  ) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var walletUuid by remember { mutableStateOf(existing?.walletUuid ?: defaultWalletUuid) }
  var type by remember { mutableStateOf(existing?.type ?: "income") }
  var amountText by remember {
    mutableStateOf(existing?.amount?.let { String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.') } ?: "")
  }
  val categories = if (type == "income") incomeCategories else expenseCategories
  var category by remember { mutableStateOf(existing?.category ?: categories.firstOrNull() ?: "Salary") }
  var frequency by remember { mutableStateOf(existing?.frequency ?: "monthly") }
  var nextDate by remember { mutableStateOf(existing?.nextDate ?: KhataFormatters.todayIso()) }
  var note by remember { mutableStateOf(existing?.note ?: "") }
  var isActive by remember { mutableStateOf(existing?.isActive ?: true) }
  val amountVal = amountText.trim().toDoubleOrNull()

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
      Text(if (existing == null) "Add Recurring Reminder" else "Edit Recurring Reminder", style = MaterialTheme.typography.titleLarge)

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        val incSelected = type == "income"
        Surface(
          onClick = {
            type = "income"
            if (category !in incomeCategories) category = incomeCategories.firstOrNull() ?: "Salary"
          },
          shape = RoundedCornerShape(10.dp),
          color = if (incSelected) semantic.incomeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            "Income",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (incSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (incSelected) semantic.income else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
        Surface(
          onClick = {
            type = "expense"
            if (category !in expenseCategories) category = expenseCategories.firstOrNull() ?: "Bills"
          },
          shape = RoundedCornerShape(10.dp),
          color = if (!incSelected) semantic.expenseContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            "Expense",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (!incSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (!incSelected) semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
      }

      if (wallets.size > 1) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          wallets.forEach { w ->
            FilterChip(
              selected = walletUuid == w.uuid,
              onClick = { walletUuid = w.uuid },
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
        modifier = Modifier.fillMaxWidth(),
      )

      Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        categories.forEach { cat ->
          FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat) })
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("weekly", "monthly", "yearly").forEach { freq ->
          FilterChip(
            selected = frequency == freq,
            onClick = { frequency = freq },
            label = { Text(freq.replaceFirstChar { it.uppercase() }) },
          )
        }
      }

      OutlinedTextField(value = nextDate, onValueChange = { nextDate = it }, label = { Text("Next Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note") }, maxLines = 3, modifier = Modifier.fillMaxWidth())

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Active Reminder", style = MaterialTheme.typography.titleSmall)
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
            if (amountVal != null && amountVal > 0) {
              onSave(walletUuid, type, amountVal, category, note, frequency, nextDate, isActive)
            }
          },
          enabled = amountVal != null && amountVal > 0,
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
fun AddEditWalletSheet(
  existing: WalletEntity?,
  onSave: (currencyCode: String, countryCode: String, countryRole: String, openingBalance: Double, closed: Boolean) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var currency by remember { mutableStateOf(existing?.currencyCode ?: "BDT") }
  var country by remember { mutableStateOf(existing?.countryCode ?: "BD") }
  var role by remember { mutableStateOf(existing?.countryRole ?: "home") }
  var opening by remember { mutableStateOf(existing?.openingBalance?.toString() ?: "0") }
  var closed by remember { mutableStateOf(existing?.closed ?: false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(if (existing == null) "Add Wallet" else "Edit Wallet", style = MaterialTheme.typography.titleLarge)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(value = currency, onValueChange = { currency = it }, label = { Text("Currency (BDT, SAR)") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country (BD, SA)") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("home" to "Home Wallet", "migrant" to "Work Wallet").forEach { (r, label) ->
          FilterChip(selected = role == r, onClick = { role = r }, label = { Text(label) })
        }
      }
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
        Text("Closed", style = MaterialTheme.typography.titleSmall)
        Switch(checked = closed, onCheckedChange = { closed = it })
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
            if (currency.isNotBlank() && country.isNotBlank()) {
              onSave(currency, country, role, opening.trim().toDoubleOrNull() ?: 0.0, closed)
            }
          },
          enabled = currency.isNotBlank() && country.isNotBlank(),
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
fun EditProfileSheet(
  profile: UserProfile,
  onSave: (name: String, email: String, timezone: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(profile.name) }
  var email by remember { mutableStateOf(profile.email) }
  var timezone by remember { mutableStateOf(profile.timezone) }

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
      Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
      OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = timezone, onValueChange = { timezone = it }, label = { Text("Timezone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
          Text(stringResource(R.string.cancel))
        }
        Button(
          onClick = { if (name.isNotBlank()) onSave(name, email, timezone) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCategorySheet(
  existing: CategoryEntity?,
  onSave: (name: String, type: String) -> Unit,
  onDelete: (() -> Unit)?,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var type by remember { mutableStateOf(existing?.type ?: "expense") }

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
      Text(if (existing == null) "Add Category" else "Edit Category", style = MaterialTheme.typography.titleLarge)
      OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Category Name") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          onClick = { type = "expense" },
          shape = RoundedCornerShape(10.dp),
          color = if (type == "expense") semantic.expenseContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "Expense",
            style = MaterialTheme.typography.labelLarge,
            color = if (type == "expense") semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
          )
        }
        Surface(
          onClick = { type = "income" },
          shape = RoundedCornerShape(10.dp),
          color = if (type == "income") semantic.incomeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "Income",
            style = MaterialTheme.typography.labelLarge,
            color = if (type == "income") semantic.income else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 12.dp),
          )
        }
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
          onClick = { if (name.isNotBlank()) onSave(name, type) },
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
