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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AccountEntity
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.ui.AccountSummary
import com.example.ui.DpsPlanSummary
import com.example.ui.KhataUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.WalletSwitcherRow
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale

@Composable
fun AccountsDpsScreen(
  state: KhataUiState.Ready,
  onSelectWallet: (String) -> Unit,
  onAddAccount: () -> Unit,
  onEditAccount: (AccountEntity) -> Unit,
  onAddDpsPlan: () -> Unit,
  onEditDpsPlan: (DpsPlanEntity) -> Unit,
  onOpenDpsPage: () -> Unit,
  onOpenDpsPlan: (DpsPlanEntity) -> Unit,
  onAddDpsInstallment: (DpsPlanEntity) -> Unit,
  onCopiedMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val currency = state.selectedWallet?.currencyCode ?: "BDT"
  val short = state.profile.shortAmounts
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.nav_accounts),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          if (state.wallets.size > 1) {
            WalletSwitcherRow(
              wallets = state.wallets,
              selectedWallet = state.selectedWallet,
              onSelectWallet = onSelectWallet,
            )
          }
        }
      }

      // Cash / Unassigned balance card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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
                  .background(semantic.incomeContainer),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Payments,
                  contentDescription = null,
                  tint = semantic.income,
                )
              }
              Column {
                Text(
                  text = stringResource(R.string.unassigned_cash),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Entries without a linked bank",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Text(
              text = KhataFormatters.formatMoney(state.unassignedBalance, currency, short),
              style = AmountRowStyle,
              color = if (state.unassignedBalance >= 0) semantic.income else semantic.expense,
            )
          }
        }
      }

      // Bank accounts header
      item {
        SectionHeader(
          title = "${stringResource(R.string.bank_accounts)} ($currency)",
          actionLabel = "+ Add",
          onAction = onAddAccount,
        )
      }

      items(state.accountSummaries, key = { it.account.uuid }) { accSum ->
        AccountCard(
          summary = accSum,
          shortAmounts = short,
          onEdit = { onEditAccount(accSum.account) },
          onCopy = {
            clipboard.setText(AnnotatedString(accSum.account.accountNo))
            onCopiedMessage("Copied ${accSum.account.bankName} account no.")
          },
        )
      }

      // Remittance Corridor Summary
      if (state.remittanceStats.count > 0) {
        item {
          Spacer(Modifier.height(4.dp))
          Card(
            colors = CardDefaults.cardColors(containerColor = semantic.amberContainer),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.SwapHoriz,
                  contentDescription = null,
                  tint = semantic.amber,
                )
                Text(
                  text = stringResource(R.string.remittance_corridor),
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.weight(1f))
                Text(
                  text = "${state.remittanceStats.count} transfers",
                  style = MaterialTheme.typography.labelSmall,
                  color = semantic.amber,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                RemitStatBox(
                  label = "Sent (SAR)",
                  value = KhataFormatters.formatMoney(state.remittanceStats.totalSarSent, "SAR", short),
                  modifier = Modifier.weight(1f),
                )
                RemitStatBox(
                  label = "Received (BDT)",
                  value = KhataFormatters.formatMoney(state.remittanceStats.totalBdtReceived, "BDT", short),
                  modifier = Modifier.weight(1f),
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "${stringResource(R.string.avg_rate)}: 1 SAR = ৳${String.format(Locale.US, "%.2f", state.remittanceStats.weightedAvgRate)}",
                  style = AmountChipStyle,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Fees: ${KhataFormatters.formatMoney(state.remittanceStats.totalFees, "SAR", false)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // DPS Plans Hub Section (opens dedicated DPS & Committee Plans page)
      item {
        Spacer(Modifier.height(4.dp))
        SectionHeader(
          title = stringResource(R.string.dps_plans),
          actionLabel = "Open All",
          onAction = onOpenDpsPage,
        )
      }
      if (state.dpsSummaries.isEmpty()) {
        item {
          Card(
            onClick = onOpenDpsPage,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, semantic.cardBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("accounts_open_dps_empty"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "No DPS or Committee plans yet",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Open the dedicated page to create and schedule plans.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = "Open DPS page",
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      } else {
        items(state.dpsSummaries, key = { it.plan.uuid }) { dps ->
          DpsPlanCard(
            summary = dps,
            shortAmounts = short,
            onOpenDetail = { onOpenDpsPlan(dps.plan) },
            onEditPlan = { onEditDpsPlan(dps.plan) },
            onAddInstallment = { onAddDpsInstallment(dps.plan) },
          )
        }
        item {
          FilledTonalButton(
            onClick = onOpenDpsPage,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("accounts_open_dps_page_btn"),
          ) {
            Icon(Icons.Rounded.Savings, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Open Dedicated DPS & Committee Page")
            Spacer(Modifier.width(6.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }

      item { Spacer(Modifier.height(80.dp)) }
    }
  }
}

@Composable
private fun AccountCard(
  summary: AccountSummary,
  shortAmounts: Boolean,
  onEdit: () -> Unit,
  onCopy: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val acc = summary.account
  Card(
    onClick = onEdit,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.cardBorder),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("account_card_${acc.uuid.take(8)}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (acc.isActive) semantic.transferContainer else MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
          Icon(
            imageVector = Icons.Rounded.AccountBalance,
            contentDescription = null,
            tint = if (acc.isActive) semantic.transfer else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = acc.bankName,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              color = if (acc.isActive) semantic.incomeContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = if (acc.isActive) stringResource(R.string.active_badge) else stringResource(R.string.inactive_badge),
                style = MaterialTheme.typography.labelSmall,
                color = if (acc.isActive) semantic.income else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
          Text(
            text = acc.name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Text(
          text = KhataFormatters.formatMoney(summary.balance, summary.currencyCode, shortAmounts),
          style = AmountRowStyle,
          color = if (summary.balance >= 0) semantic.income else semantic.expense,
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = acc.accountNo.ifBlank { "No account number" },
          style = AmountChipStyle,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (acc.accountNo.isNotBlank()) {
          IconButton(onClick = onCopy) {
            Icon(
              imageVector = Icons.Rounded.ContentCopy,
              contentDescription = stringResource(R.string.cd_copy_account),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun RemitStatBox(label: String, value: String, modifier: Modifier = Modifier) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
      .padding(horizontal = 12.dp, vertical = 10.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = AmountRowStyle,
      fontWeight = FontWeight.Bold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun DpsPlanCard(
  summary: DpsPlanSummary,
  shortAmounts: Boolean,
  onOpenDetail: () -> Unit,
  onEditPlan: () -> Unit,
  onAddInstallment: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val plan = summary.plan
  Card(
    onClick = onOpenDetail,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.cardBorder),
    shape = RoundedCornerShape(20.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("accounts_dps_card_${plan.uuid.take(8)}"),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DpsProgressRing(
          progress = summary.progress,
          size = 52.dp,
          strokeWidth = 5.dp,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          progressColor = if (plan.closed) MaterialTheme.colorScheme.outline else semantic.income,
          centerText = "${(summary.progress * 100).toInt()}%",
        )
        Column(modifier = Modifier.weight(1f)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = plan.name,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (plan.closed) {
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(6.dp),
              ) {
                Text(
                  text = "Closed",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = "${KhataFormatters.formatMoney(plan.monthlyAmount, summary.currencyCode, false)}/mo · ${summary.installments.size}/${plan.months} paid",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onEditPlan) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = stringResource(R.string.cd_edit_item),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Saved ${KhataFormatters.formatMoney(summary.paidTotal, summary.currencyCode, shortAmounts)} / ${KhataFormatters.formatMoney(summary.targetTotal, summary.currencyCode, shortAmounts)}",
          style = AmountChipStyle,
          color = semantic.income,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
          if (!plan.closed && summary.installments.size < plan.months) {
            TextButton(
              onClick = onAddInstallment,
              modifier = Modifier.testTag("add_dps_installment_btn"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Log")
            }
          }
          TextButton(onClick = onOpenDetail) {
            Text("Installments")
            Spacer(Modifier.width(2.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}
