package com.example.ui.sheets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.KhataUiState
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import com.example.util.PdfStatementConfig
import com.example.util.PdfStatementData
import com.example.util.PdfStatementGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfExportSheet(
  state: KhataUiState.Ready,
  isBusy: Boolean = false,
  onSavePdf: (PdfStatementData) -> Unit,
  onSharePdf: (PdfStatementData) -> Unit,
  onPrintPdf: (PdfStatementData) -> Unit,
  onDismiss: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val months = remember(state.transactions, state.transfers) {
    PdfStatementGenerator.availableMonths(state.transactions, state.transfers)
  }
  var selectedMonth by remember(months) {
    mutableStateOf(months.firstOrNull() ?: "ALL")
  }
  var selectedWalletUuid by remember(state.selectedWallet) {
    mutableStateOf<String?>(state.selectedWallet?.uuid)
  }
  var includeTransfers by remember { mutableStateOf(true) }
  var includeCategories by remember { mutableStateOf(true) }
  var includeDps by remember { mutableStateOf(true) }

  val reportData = remember(
    state,
    selectedMonth,
    selectedWalletUuid,
    includeTransfers,
    includeCategories,
    includeDps,
  ) {
    PdfStatementData(
      profile = state.profile,
      config = PdfStatementConfig(
        yearMonth = selectedMonth,
        walletUuid = selectedWalletUuid,
        includeTransfers = includeTransfers,
        includeCategorySummary = includeCategories,
        includeDpsSummary = includeDps,
      ),
      wallets = state.wallets,
      accounts = state.accounts,
      transactions = state.transactions,
      transfers = state.transfers,
      dpsSummaries = state.dpsSummaries,
    )
  }

  val (previewTxs, previewTrs) = remember(reportData) {
    PdfStatementGenerator.filterForReport(reportData)
  }
  val walletMap = remember(state.wallets) { state.wallets.associateBy { it.uuid } }
  val previewByCurrency = remember(previewTxs, walletMap) {
    previewTxs.groupBy { walletMap[it.walletUuid]?.currencyCode ?: "BDT" }
  }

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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
          Icon(
            imageVector = Icons.Rounded.PictureAsPdf,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        Column {
          Text(
            text = "Export PDF Statement",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "A4 print-ready report for sharing & archiving",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Period picker
      Text(
        text = "Statement Period",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        months.forEach { ym ->
          FilterChip(
            selected = selectedMonth == ym,
            onClick = { selectedMonth = ym },
            label = { Text(PdfStatementGenerator.formatPeriodLabel(ym)) },
            modifier = Modifier.testTag("pdf_month_$ym"),
          )
        }
        FilterChip(
          selected = selectedMonth == "ALL",
          onClick = { selectedMonth = "ALL" },
          label = { Text("All Time") },
          modifier = Modifier.testTag("pdf_month_all"),
        )
      }

      // Wallet picker
      Text(
        text = "Wallet Scope",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        state.wallets.forEach { w ->
          FilterChip(
            selected = selectedWalletUuid == w.uuid,
            onClick = { selectedWalletUuid = w.uuid },
            label = { Text("${KhataFormatters.countryFlag(w.countryCode)} ${w.currencyCode}") },
            modifier = Modifier.testTag("pdf_wallet_${w.currencyCode}"),
          )
        }
        if (state.wallets.size > 1) {
          FilterChip(
            selected = selectedWalletUuid == null,
            onClick = { selectedWalletUuid = null },
            label = { Text("All Wallets") },
            modifier = Modifier.testTag("pdf_wallet_all"),
          )
        }
      }

      // Live preview card
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, semantic.cardBorder),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = reportData.periodLabel,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "${previewTxs.size} entries · ${previewTrs.size} transfers",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (previewByCurrency.isEmpty() && previewTrs.isEmpty()) {
            Text(
              text = "No transactions recorded for this period yet.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            previewByCurrency.forEach { (curr, txs) ->
              val inc = txs.filter { it.type == "income" }.sumOf { it.amount }
              val exp = txs.filter { it.type == "expense" }.sumOf { it.amount }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "$curr Income: ${KhataFormatters.formatMoney(inc, curr, false)}",
                  style = AmountChipStyle,
                  color = semantic.income,
                )
                Text(
                  text = "Expense: ${KhataFormatters.formatMoney(exp, curr, false)}",
                  style = AmountChipStyle,
                  color = semantic.expense,
                )
              }
            }
          }
        }
      }

      // Include options
      PdfOptionSwitch(
        title = "Include Transfers & Remittances",
        checked = includeTransfers,
        onCheckedChange = { includeTransfers = it },
      )
      PdfOptionSwitch(
        title = "Include Expense Category Chart",
        checked = includeCategories,
        onCheckedChange = { includeCategories = it },
      )
      PdfOptionSwitch(
        title = "Include DPS & Committee Summary",
        checked = includeDps,
        onCheckedChange = { includeDps = it },
      )

      if (isBusy) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(10.dp))
          Text(
            text = "Generating formatted PDF…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Actions: Save PDF, Print, Share
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 4.dp, bottom = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = { onSavePdf(reportData) },
          enabled = !isBusy,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("pdf_save_btn"),
        ) {
          Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Save")
        }
        FilledTonalButton(
          onClick = { onPrintPdf(reportData) },
          enabled = !isBusy,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("pdf_print_btn"),
        ) {
          Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Print")
        }
        Button(
          onClick = { onSharePdf(reportData) },
          enabled = !isBusy,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("pdf_share_btn"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("Share")
        }
      }
      Spacer(Modifier.height(2.dp))
    }
  }
}

@Composable
private fun PdfOptionSwitch(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}
