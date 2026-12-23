package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.WalletEntity
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.BankSmsParser
import com.example.util.KhataFormatters
import java.util.Locale

private val SampleSmsTemplates = listOf(
  "POS (AR)" to "شراء نقاط بيع 6308*مدى26.53SARTamara2026-12-07 21:12",
  "Salary (AR)" to "حوالة واردة راتبإلى:739940*مبلغ: 2,000.00 SARفي:2026-12-01 00:39",
  "POS (EN)" to "Local POS Purchase Amount: SAR 64.00 Card: *9368 - mada (Apple Pay) At: DAY N DAY On: 2026-11-18 18:08",
  "BD Bank" to "10-Nov-2026Tk. 1,160 DepositTk. 75,491 BalanceA/C: 2803***0001",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankSmsParserSheet(
  wallets: List<WalletEntity>,
  defaultWalletUuid: String,
  accounts: List<AccountEntity>,
  incomeCategories: List<String>,
  expenseCategories: List<String>,
  onSaveParsedTransaction: (
    walletUuid: String,
    accountUuid: String?,
    type: String,
    amount: Double,
    category: String,
    note: String,
    date: String,
  ) -> Unit,
  onSaveAsTransfer: (
    fromWalletUuid: String,
    amount: Double,
    date: String,
    note: String,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current

  var rawSms by remember { mutableStateOf("") }
  val parsed = remember(rawSms, wallets, accounts, defaultWalletUuid) {
    if (rawSms.isBlank()) null
    else BankSmsParser.parse(rawSms, wallets, accounts, defaultWalletUuid, incomeCategories, expenseCategories)
  }

  // Editable preview fields updated whenever a new SMS is parsed
  var type by remember { mutableStateOf("expense") }
  var walletUuid by remember { mutableStateOf(defaultWalletUuid) }
  var accountUuid by remember { mutableStateOf<String?>(null) }
  var amountText by remember { mutableStateOf("") }
  var category by remember { mutableStateOf("Other") }
  var date by remember { mutableStateOf(KhataFormatters.todayIso()) }
  var note by remember { mutableStateOf("") }

  LaunchedEffect(parsed) {
    if (parsed != null) {
      type = parsed.type
      walletUuid = parsed.matchedWalletUuid ?: defaultWalletUuid
      accountUuid = parsed.matchedAccountUuid
      amountText = parsed.amount?.let {
        if (it % 1.0 == 0.0) it.toInt().toString() else String.format(Locale.US, "%.2f", it)
      } ?: ""
      category = parsed.category
      date = parsed.date
      note = parsed.rawText
    }
  }

  val activeCategories = if (type == "income") incomeCategories else expenseCategories
  val walletAccounts = accounts.filter { it.walletUuid == walletUuid }
  val currCode = wallets.firstOrNull { it.uuid == walletUuid }?.currencyCode ?: "SAR"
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
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Rounded.Sms, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column {
          Text("Bank SMS Auto-Parser", style = MaterialTheme.typography.titleLarge)
          Text(
            "Paste Saudi (Arabic/English) or Bangladesh bank SMS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilledTonalButton(
          onClick = {
            val clipText = clipboard.getText()?.text.orEmpty()
            if (clipText.isNotBlank()) rawSms = clipText
          },
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.testTag("sms_paste_btn"),
        ) {
          Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Paste Clipboard")
        }
        if (rawSms.isNotBlank()) {
          TextButton(onClick = { rawSms = "" }) {
            Text("Clear")
          }
        }
      }

      // Quick sample chips for testing
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        SampleSmsTemplates.forEach { (label, sample) ->
          FilterChip(
            selected = rawSms == sample,
            onClick = { rawSms = sample },
            label = { Text("Try: $label") },
          )
        }
      }

      OutlinedTextField(
        value = rawSms,
        onValueChange = { rawSms = it },
        label = { Text("Paste bank SMS text here") },
        placeholder = { Text("e.g. Local POS Purchase Amount: SAR 64.00 ...") },
        minLines = 3,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("sms_raw_input"),
      )

      if (parsed != null) {
        val confColor = when (parsed.confidenceLabel) {
          "High" -> semantic.income
          "Medium" -> semantic.amber
          else -> semantic.expense
        }
        val confBg = when (parsed.confidenceLabel) {
          "High" -> semantic.incomeContainer
          "Medium" -> semantic.amberContainer
          else -> semantic.expenseContainer
        }

        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(parsed.detectedBankFormat, style = MaterialTheme.typography.labelLarge)
              }
              Surface(color = confBg, shape = RoundedCornerShape(8.dp)) {
                Text(
                  text = "${parsed.confidenceLabel} match",
                  style = MaterialTheme.typography.labelSmall,
                  color = confColor,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
              }
            }

            if (!parsed.merchantOrParty.isNullOrBlank()) {
              Text(
                text = "Merchant / Party: ${parsed.merchantOrParty}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (parsed.reference != null) {
              Text(
                text = "Ref: ${parsed.reference}",
                style = AmountChipStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            // Type toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              val isExp = type == "expense"
              Surface(
                onClick = {
                  type = "expense"
                  if (category !in expenseCategories) category = expenseCategories.firstOrNull() ?: "Food"
                },
                shape = RoundedCornerShape(10.dp),
                color = if (isExp) semantic.expenseContainer else MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  "Expense",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (isExp) FontWeight.Bold else FontWeight.Medium,
                  color = if (isExp) semantic.expense else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                )
              }
              Surface(
                onClick = {
                  type = "income"
                  if (category !in incomeCategories) category = incomeCategories.firstOrNull() ?: "Salary"
                },
                shape = RoundedCornerShape(10.dp),
                color = if (!isExp) semantic.incomeContainer else MaterialTheme.colorScheme.surface,
                modifier = Modifier.weight(1f),
              ) {
                Text(
                  "Income",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = if (!isExp) FontWeight.Bold else FontWeight.Medium,
                  color = if (!isExp) semantic.income else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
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

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount ($currCode)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("sms_amount_input"),
              )
              OutlinedTextField(
                value = date,
                onValueChange = { date = it },
                label = { Text("Date") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }

            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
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
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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

            if (parsed.isTransferHint && parsedAmount != null && parsedAmount > 0) {
              TextButton(
                onClick = { onSaveAsTransfer(walletUuid, parsedAmount, date, note) },
              ) {
                Text("Looks like a transfer — open Transfer form instead")
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(12.dp), modifier = Modifier.weight(1f)) {
          Text(stringResource(R.string.cancel))
        }
        Button(
          onClick = {
            val amt = parsedAmount ?: return@Button
            if (amt > 0) {
              onSaveParsedTransaction(walletUuid, accountUuid, type, amt, category, note, date)
            }
          },
          enabled = parsedAmount != null && parsedAmount > 0,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f).testTag("sms_save_btn"),
        ) {
          Text("Save Entry")
        }
      }
    }
  }
}
