package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.ui.KhataUiState
import com.example.ui.LedgerEntry
import com.example.ui.LedgerFilter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.TransferRowCard
import com.example.ui.components.WalletSwitcherRow
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters

@Composable
fun LedgerScreen(
  state: KhataUiState.Ready,
  onSelectWallet: (String) -> Unit,
  onFilterChange: (LedgerFilter) -> Unit,
  onSearchChange: (String) -> Unit,
  onToggleAllWallets: (Boolean) -> Unit,
  onParseSms: () -> Unit,
  onExportPdf: () -> Unit,
  onSelectTx: (TransactionEntity) -> Unit,
  onSelectTransfer: (TransferEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val walletMap = state.wallets.associateBy { it.uuid }
  val accountMap = state.accounts.associateBy { it.uuid }
  val selectedCurrency = state.selectedWallet?.currencyCode ?: "BDT"
  val short = state.profile.shortAmounts

  val grouped = state.ledgerEntries.groupBy { it.date }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
    ) {
      // Header + Search + Filters
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.nav_ledger),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "${state.ledgerEntries.size} records",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            IconButton(
              onClick = onExportPdf,
              modifier = Modifier.testTag("ledger_export_pdf_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = stringResource(R.string.cd_export_pdf),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            IconButton(
              onClick = onParseSms,
              modifier = Modifier.testTag("ledger_sms_parse_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Sms,
                contentDescription = stringResource(R.string.cd_parse_sms),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            if (state.wallets.size > 1) {
              WalletSwitcherRow(
                wallets = state.wallets,
                selectedWallet = state.selectedWallet,
                onSelectWallet = {
                  onToggleAllWallets(false)
                  onSelectWallet(it)
                },
              )
            }
          }
        }

        OutlinedTextField(
          value = state.searchQuery,
          onValueChange = onSearchChange,
          placeholder = {
            Text(
              text = stringResource(R.string.search_ledger_hint),
              style = MaterialTheme.typography.bodyMedium,
            )
          },
          leadingIcon = {
            Icon(Icons.Rounded.Search, contentDescription = null)
          },
          trailingIcon = {
            if (state.searchQuery.isNotEmpty()) {
              IconButton(onClick = { onSearchChange("") }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = semantic.cardBorder,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_search_input"),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val filters = listOf(
            LedgerFilter.ALL to stringResource(R.string.filter_all),
            LedgerFilter.INCOME to stringResource(R.string.filter_income),
            LedgerFilter.EXPENSE to stringResource(R.string.filter_expense),
            LedgerFilter.TRANSFERS to stringResource(R.string.filter_transfers),
          )
          filters.forEach { (f, label) ->
            FilterChip(
              selected = state.filter == f,
              onClick = { onFilterChange(f) },
              label = { Text(label) },
              modifier = Modifier.testTag("ledger_filter_${f.name.lowercase()}"),
            )
          }
          if (state.wallets.size > 1) {
            FilterChip(
              selected = state.allWalletsInLedger,
              onClick = { onToggleAllWallets(!state.allWalletsInLedger) },
              label = { Text("Both Wallets") },
              modifier = Modifier.testTag("ledger_filter_all_wallets"),
            )
          }
        }
      }

      if (state.ledgerEntries.isEmpty()) {
        Box(modifier = Modifier.padding(16.dp)) {
          EmptyStateCard(
            icon = Icons.Rounded.SearchOff,
            title = stringResource(R.string.empty_ledger_title),
            subtitle = stringResource(R.string.empty_ledger_subtitle),
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          grouped.forEach { (date, entries) ->
            val dayTx = entries.filterIsInstance<LedgerEntry.TxItem>().map { it.tx }
            val dayNet = dayTx
              .filter { it.walletUuid == state.selectedWallet?.uuid }
              .sumOf { if (it.type == "income") it.amount else -it.amount }

            item(key = "hdr_$date") {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 6.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = KhataFormatters.formatDateDisplay(date),
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!state.allWalletsInLedger && dayTx.any { it.walletUuid == state.selectedWallet?.uuid }) {
                  Text(
                    text = KhataFormatters.formatMoney(dayNet, selectedCurrency, short, showSign = true),
                    style = AmountChipStyle,
                    color = if (dayNet >= 0) semantic.income else semantic.expense,
                  )
                }
              }
            }

            items(entries, key = { it.id }) { entry ->
              when (entry) {
                is LedgerEntry.TxItem -> {
                  val tx = entry.tx
                  TransactionRowCard(
                    tx = tx,
                    currencyCode = walletMap[tx.walletUuid]?.currencyCode ?: selectedCurrency,
                    accountLabel = tx.accountUuid?.let { accountMap[it]?.bankName },
                    shortAmounts = short,
                    onClick = { onSelectTx(tx) },
                  )
                }
                is LedgerEntry.TransferItem -> {
                  val tr = entry.transfer
                  val fromCurr = walletMap[tr.fromWalletUuid]?.currencyCode ?: "SAR"
                  val toCurr = walletMap[tr.toWalletUuid]?.currencyCode ?: "BDT"
                  val fromLabel = tr.fromAccountUuid?.let { accountMap[it]?.bankName } ?: "$fromCurr Cash"
                  val toLabel = tr.toAccountUuid?.let { accountMap[it]?.bankName } ?: "$toCurr Cash"
                  TransferRowCard(
                    transfer = tr,
                    fromCurrency = fromCurr,
                    toCurrency = toCurr,
                    fromLabel = fromLabel,
                    toLabel = toLabel,
                    shortAmounts = short,
                    onClick = { onSelectTransfer(tr) },
                  )
                }
              }
            }
          }
          item { Spacer(Modifier.height(16.dp)) }
        }
      }
    }
  }
}
