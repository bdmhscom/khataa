package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.RecurringEntity
import com.example.ui.KhataUiState
import com.example.ui.components.CrossWalletComparisonChart
import com.example.ui.components.InteractiveExpenseDonut
import com.example.ui.components.InteractiveMonthlySummaryChart
import com.example.ui.components.SectionHeader
import com.example.ui.components.WalletSwitcherRow
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters

@Composable
fun AnalyticsScreen(
  state: KhataUiState.Ready,
  onSelectWallet: (String) -> Unit,
  onToggleRecurring: (RecurringEntity) -> Unit,
  onLogRecurring: (RecurringEntity) -> Unit,
  onAddRecurring: () -> Unit,
  onEditRecurring: (RecurringEntity) -> Unit,
  onExportPdf: () -> Unit,
  onOpenCategoryInLedger: (category: String, allWallets: Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val currency = state.selectedWallet?.currencyCode ?: "BDT"
  val short = state.profile.shortAmounts
  val walletMap = state.wallets.associateBy { it.uuid }
  var combinedDonut by remember { mutableStateOf(false) }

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
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.nav_analytics),
              style = MaterialTheme.typography.headlineSmall,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Tap any month or slice for details",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            IconButton(
              onClick = onExportPdf,
              modifier = Modifier.testTag("analytics_export_pdf_btn"),
            ) {
              Icon(
                imageVector = Icons.Rounded.PictureAsPdf,
                contentDescription = stringResource(R.string.cd_export_pdf),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
            if (state.wallets.size > 1) {
              WalletSwitcherRow(
                wallets = state.wallets,
                selectedWallet = state.selectedWallet,
                onSelectWallet = onSelectWallet,
              )
            }
          }
        }
      }

      // Interactive Monthly Summary Chart (Bar / Line Toggle + Tooltip)
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            SectionHeader(title = "${stringResource(R.string.analytics_trends)} ($currency)")
            Spacer(Modifier.height(10.dp))
            InteractiveMonthlySummaryChart(
              points = state.monthlyTrends,
              currencyCode = currency,
              shortAmounts = short,
            )
          }
        }
      }

      // Cross-Wallet BDT vs SAR Spending Comparison
      if (state.dualWalletTrends.isNotEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, semantic.cardBorder),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(16.dp)) {
              SectionHeader(title = "BDT vs SAR Trends (Combined)")
              Spacer(Modifier.height(6.dp))
              CrossWalletComparisonChart(
                points = state.dualWalletTrends,
                avgRate = state.remittanceStats.weightedAvgRate.takeIf { it > 0 } ?: 32.0,
                shortAmounts = short,
              )
            }
          }
        }
      }

      // Interactive Expense Breakdown Donut + Drill-Down
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            SectionHeader(title = stringResource(R.string.analytics_categories))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = !combinedDonut,
                onClick = { combinedDonut = false },
                label = { Text("$currency Only") },
              )
              FilterChip(
                selected = combinedDonut,
                onClick = { combinedDonut = true },
                label = { Text("BDT + SAR (৳ equiv.)") },
              )
            }
            InteractiveExpenseDonut(
              items = if (combinedDonut) state.combinedExpenseBreakdown else state.expenseBreakdown,
              currencyCode = if (combinedDonut) "BDT" else currency,
              shortAmounts = short,
              onOpenCategoryInLedger = { cat -> onOpenCategoryInLedger(cat, combinedDonut) },
            )
          }
        }
      }

      // Recurring reminders (full CRUD)
      item {
        Spacer(Modifier.height(4.dp))
        SectionHeader(
          title = stringResource(R.string.analytics_recurring),
          actionLabel = "+ Add",
          onAction = onAddRecurring,
        )
      }
      if (state.recurring.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, semantic.cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "No recurring reminders yet. Tap + Add to create one.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      } else {
        itemsIndexed(state.recurring, key = { _, r -> r.id }) { _, item ->
          val rCurr = walletMap[item.walletUuid]?.currencyCode ?: "SAR"
          Card(
            onClick = { onEditRecurring(item) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, semantic.cardBorder),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = if (item.isActive) semantic.amber else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${item.category} · ${item.frequency.replaceFirstChar { it.uppercase() }}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "Next: ${KhataFormatters.formatDateDisplay(item.nextDate)} · ${KhataFormatters.formatMoney(item.amount, rCurr, false)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Switch(
                  checked = item.isActive,
                  onCheckedChange = { onToggleRecurring(item) },
                )
              }
              if (item.note.isNotBlank()) {
                Text(
                  text = item.note.replace("\n", " "),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = { onLogRecurring(item) },
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Text(stringResource(R.string.mark_received))
                }
                OutlinedButton(
                  onClick = { onEditRecurring(item) },
                  shape = RoundedCornerShape(12.dp),
                ) {
                  Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.padding(end = 4.dp).size(16.dp))
                  Text(stringResource(R.string.edit))
                }
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(80.dp)) }
    }
  }
}
