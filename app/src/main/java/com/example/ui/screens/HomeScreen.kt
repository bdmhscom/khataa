package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RecurringEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.ui.KhataUiState
import com.example.ui.LedgerEntry
import com.example.ui.components.MonthlyBarChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.TransferRowCard
import com.example.ui.components.UserAvatar
import com.example.ui.components.WalletSwitcherRow
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.AmountDisplayStyle
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters

@Composable
fun HomeScreen(
  state: KhataUiState.Ready,
  onSelectWallet: (String) -> Unit,
  onToggleShortAmounts: (Boolean) -> Unit,
  onAddEntry: () -> Unit,
  onAddTransfer: () -> Unit,
  onParseSms: () -> Unit,
  onExportBackup: () -> Unit,
  onSeeAllLedger: () -> Unit,
  onOpenAccounts: () -> Unit,
  onOpenDps: (String?) -> Unit,
  onSelectTx: (TransactionEntity) -> Unit,
  onSelectTransfer: (TransferEntity) -> Unit,
  onLogRecurring: (RecurringEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val wallet = state.selectedWallet
  val summary = wallet?.let { state.walletSummaries[it.uuid] }
  val currency = wallet?.currencyCode ?: "BDT"
  val short = state.profile.shortAmounts
  val accountMap = state.accounts.associateBy { it.uuid }
  val walletMap = state.wallets.associateBy { it.uuid }

  val recentEntries = state.ledgerEntries
    .filter { entry ->
      when (entry) {
        is LedgerEntry.TxItem -> wallet == null || entry.tx.walletUuid == wallet.uuid
        is LedgerEntry.TransferItem -> wallet == null ||
          entry.transfer.fromWalletUuid == wallet.uuid ||
          entry.transfer.toWalletUuid == wallet.uuid
      }
    }
    .take(6)

  val activeReminder = state.recurring.firstOrNull { it.isActive }
  val walletDps = state.dpsSummaries.firstOrNull { it.plan.walletUuid == wallet?.uuid && !it.plan.closed }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top Greeting + Avatar + Wallet Switcher
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
          ) {
            UserAvatar(
              avatarPath = state.profile.avatarPath,
              name = state.profile.name,
              size = 46.dp,
            )
            Column {
              Text(
                text = state.profile.name.substringBefore(" ("),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = stringResource(R.string.greeting_subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          if (state.wallets.size > 1) {
            WalletSwitcherRow(
              wallets = state.wallets,
              selectedWallet = wallet,
              onSelectWallet = onSelectWallet,
            )
          }
        }
      }

      // Hero Balance Card
      item {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
              Brush.linearGradient(listOf(semantic.heroStart, semantic.heroEnd)),
            )
            .padding(20.dp),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                val roleLabel = if (wallet?.countryRole == "home") "Home Wallet" else "Work Wallet"
                val balLabel = if (summary?.deductsDps == true) "Available Balance" else "Balance"
                Text(
                  text = "${KhataFormatters.countryFlag(wallet?.countryCode ?: "BD")} $roleLabel · $balLabel ($currency)",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.82f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = KhataFormatters.formatMoney(
                    amount = summary?.balance ?: 0.0,
                    currencyCode = currency,
                    shortAmounts = short,
                  ),
                  style = AmountDisplayStyle,
                  color = Color.White,
                )
              }
              Surface(
                onClick = { onToggleShortAmounts(!short) },
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("toggle_short_amounts_pill"),
              ) {
                Text(
                  text = if (short) "Short" else "Full",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                )
              }
            }

            if (summary != null && summary.dpsSaved > 0.0) {
              Surface(
                onClick = onOpenAccounts,
                color = Color.Black.copy(alpha = 0.18f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = if (summary.deductsDps) {
                      "DPS Locked (deducted)"
                    } else {
                      "DPS Saved (separate)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.84f),
                  )
                  Text(
                    text = "${KhataFormatters.formatMoney(summary.dpsSaved, currency, short)} · Total ${KhataFormatters.formatMoney(summary.cashBalance, currency, short)}",
                    style = AmountChipStyle,
                    color = Color(0xFFFDE68A),
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HeroStatPill(
                label = stringResource(R.string.income_label),
                value = KhataFormatters.formatMoney(summary?.income ?: 0.0, currency, short),
                icon = Icons.Rounded.ArrowDownward,
                iconTint = Color(0xFF7BF2C6),
                modifier = Modifier.weight(1f),
              )
              HeroStatPill(
                label = stringResource(R.string.expense_label),
                value = KhataFormatters.formatMoney(summary?.expense ?: 0.0, currency, short),
                icon = Icons.Rounded.ArrowUpward,
                iconTint = Color(0xFFFFB4B4),
                modifier = Modifier.weight(1f),
              )
            }

            if (summary != null && (summary.transfersIn > 0 || summary.transfersOut > 0)) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(Color.Black.copy(alpha = 0.16f))
                  .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (summary.transfersIn >= summary.transfersOut) {
                    "Remitted in"
                  } else {
                    "Remitted out"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.8f),
                )
                val net = summary.transfersIn - summary.transfersOut - summary.fees
                Text(
                  text = KhataFormatters.formatMoney(net, currency, short, showSign = true),
                  style = AmountChipStyle,
                  color = Color(0xFFFDE68A),
                )
              }
            }
          }
        }
      }

      // Quick Actions
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          QuickActionCard(
            icon = Icons.Rounded.Add,
            label = stringResource(R.string.add),
            tint = semantic.income,
            container = semantic.incomeContainer,
            testTag = "quick_add_entry_btn",
            onClick = onAddEntry,
            modifier = Modifier.weight(1f),
          )
          QuickActionCard(
            icon = Icons.Rounded.SwapHoriz,
            label = stringResource(R.string.quick_transfer),
            tint = semantic.amber,
            container = semantic.amberContainer,
            testTag = "quick_transfer_btn",
            onClick = onAddTransfer,
            modifier = Modifier.weight(1f),
          )
          QuickActionCard(
            icon = Icons.Rounded.Sms,
            label = stringResource(R.string.quick_sms),
            tint = MaterialTheme.colorScheme.primary,
            container = MaterialTheme.colorScheme.primaryContainer,
            testTag = "quick_sms_parse_btn",
            onClick = onParseSms,
            modifier = Modifier.weight(1f),
          )
          QuickActionCard(
            icon = Icons.Rounded.FileDownload,
            label = stringResource(R.string.quick_export),
            tint = semantic.transfer,
            container = semantic.transferContainer,
            testTag = "quick_export_btn",
            onClick = onExportBackup,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Upcoming Recurring Reminder Banner
      if (activeReminder != null) {
        val remCurrency = walletMap[activeReminder.walletUuid]?.currencyCode ?: "SAR"
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = semantic.amberContainer),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                  .size(42.dp)
                  .clip(CircleShape)
                  .background(semantic.amber.copy(alpha = 0.16f)),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = semantic.amber,
                  modifier = Modifier.size(22.dp),
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${activeReminder.category} Reminder · ${KhataFormatters.formatDateDisplay(activeReminder.nextDate)}",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${KhataFormatters.formatMoney(activeReminder.amount, remCurrency, false)} (${activeReminder.frequency})",
                  style = AmountChipStyle,
                  color = semantic.amber,
                )
              }
              Button(
                onClick = { onLogRecurring(activeReminder) },
                colors = ButtonDefaults.buttonColors(containerColor = semantic.amber),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("log_recurring_btn"),
              ) {
                Text(
                  text = stringResource(R.string.mark_received),
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White,
                )
              }
            }
          }
        }
      }

      // Active DPS Quick Highlight (visible on SAR wallet)
      if (walletDps != null) {
        item {
          Card(
            onClick = { onOpenDps(walletDps.plan.uuid) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, semantic.cardBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth().testTag("home_dps_highlight_card"),
          ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Savings,
                    contentDescription = null,
                    tint = semantic.income,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = walletDps.plan.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
                Text(
                  text = "${walletDps.installments.size}/${walletDps.plan.months} mo",
                  style = MaterialTheme.typography.labelMedium,
                  color = semantic.income,
                )
              }
              LinearProgressIndicator(
                progress = { walletDps.progress },
                color = semantic.income,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(8.dp)
                  .clip(RoundedCornerShape(4.dp)),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Saved ${KhataFormatters.formatMoney(walletDps.paidTotal, walletDps.currencyCode, short)}",
                  style = AmountChipStyle,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Goal ${KhataFormatters.formatMoney(walletDps.targetTotal, walletDps.currencyCode, short)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Monthly Cashflow Chart Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            SectionHeader(title = stringResource(R.string.monthly_cashflow))
            Spacer(Modifier.height(10.dp))
            MonthlyBarChart(points = state.monthlyTrends)
          }
        }
      }

      // Top Categories Preview
      if (state.expenseBreakdown.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, semantic.cardBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              SectionHeader(title = stringResource(R.string.top_categories))
              state.expenseBreakdown.take(4).forEachIndexed { idx, cat ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "${cat.category} (${cat.count})",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = KhataFormatters.formatMoney(cat.amount, currency, short),
                      style = AmountChipStyle,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { cat.percentage },
                    color = ChartPalette[idx % ChartPalette.size],
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                      .fillMaxWidth()
                      .height(6.dp)
                      .clip(RoundedCornerShape(3.dp)),
                  )
                }
              }
            }
          }
        }
      }

      // Recent Activity
      item {
        SectionHeader(
          title = stringResource(R.string.recent_activity),
          actionLabel = stringResource(R.string.see_all),
          onAction = onSeeAllLedger,
        )
      }

      items(recentEntries, key = { it.id }) { entry ->
        when (entry) {
          is LedgerEntry.TxItem -> {
            val tx = entry.tx
            TransactionRowCard(
              tx = tx,
              currencyCode = walletMap[tx.walletUuid]?.currencyCode ?: currency,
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

      item { Spacer(Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun HeroStatPill(
  label: String,
  value: String,
  icon: ImageVector,
  iconTint: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(Color.White.copy(alpha = 0.14f))
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(28.dp)
        .clip(CircleShape)
        .background(iconTint.copy(alpha = 0.22f)),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = iconTint,
        modifier = Modifier.size(16.dp),
      )
    }
    Column {
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.78f),
      )
      Text(
        text = value,
        style = AmountChipStyle,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun QuickActionCard(
  icon: ImageVector,
  label: String,
  tint: Color,
  container: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, KhataThemeTokens.colors.cardBorder),
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(container),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
