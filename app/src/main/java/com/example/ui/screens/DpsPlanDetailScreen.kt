package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.ui.DpsPlanSummary
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.AmountDisplayStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale
import kotlin.math.max

private enum class DpsDetailTab { INSTALLMENTS, SCHEDULE }

private data class ScheduleSlot(
  val monthNumber: Int,
  val expectedDate: String,
  val recorded: DpsInstallmentEntity?,
  val status: SlotStatus,
)

private enum class SlotStatus { PAID, NEXT_DUE, OVERDUE, UPCOMING }

private data class NumberedInstallment(
  val number: Int,
  val entity: DpsInstallmentEntity,
  val runningTotal: Double,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DpsPlanDetailScreen(
  summary: DpsPlanSummary,
  shortAmounts: Boolean,
  onBack: () -> Unit,
  onEditPlan: (DpsPlanEntity) -> Unit,
  onDeletePlan: (DpsPlanEntity) -> Unit,
  onAddInstallment: (plan: DpsPlanEntity, defaultDate: String?, defaultNote: String?) -> Unit,
  onEditInstallment: (DpsPlanEntity, DpsInstallmentEntity) -> Unit,
  onDeleteInstallment: (DpsInstallmentEntity) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val semantic = KhataThemeTokens.colors
  val plan = summary.plan
  val curr = summary.currencyCode
  val today = remember { KhataFormatters.todayIso() }

  var activeTab by remember { mutableStateOf(DpsDetailTab.INSTALLMENTS) }
  var newestFirst by remember { mutableStateOf(true) }
  var searchQuery by remember { mutableStateOf("") }
  var showDeletePlanDialog by remember { mutableStateOf(false) }
  var installmentToDelete by remember { mutableStateOf<DpsInstallmentEntity?>(null) }

  // Chronological numbering + running total
  val numberedChrono = remember(summary.installments) {
    var running = 0.0
    summary.installments
      .sortedWith(compareBy<DpsInstallmentEntity> { it.date }.thenBy { it.uuid })
      .mapIndexed { idx, inst ->
        running += inst.amount
        NumberedInstallment(
          number = idx + 1,
          entity = inst,
          runningTotal = running,
        )
      }
  }

  val displayedInstallments = remember(numberedChrono, newestFirst, searchQuery) {
    val q = searchQuery.trim().lowercase()
    val filtered = numberedChrono.filter { item ->
      q.isEmpty() ||
        item.entity.date.contains(q) ||
        (item.entity.note?.lowercase()?.contains(q) == true) ||
        item.entity.amount.toString().contains(q) ||
        "#${item.number}".contains(q)
    }
    if (newestFirst) filtered.reversed() else filtered
  }

  // Month-by-month expected schedule matched to recorded payments
  val scheduleSlots = remember(plan, numberedChrono, today) {
    val nextUnpaidIdx = numberedChrono.size
    (0 until plan.months).map { idx ->
      val expectedDate = KhataFormatters.advanceMonthsIso(plan.startDate, idx)
      val recorded = numberedChrono.getOrNull(idx)?.entity
      val status = when {
        recorded != null -> SlotStatus.PAID
        expectedDate < today && !plan.closed -> SlotStatus.OVERDUE
        idx == nextUnpaidIdx && !plan.closed -> SlotStatus.NEXT_DUE
        else -> SlotStatus.UPCOMING
      }
      ScheduleSlot(
        monthNumber = idx + 1,
        expectedDate = expectedDate,
        recorded = recorded,
        status = status,
      )
    }
  }

  val remaining = max(0.0, summary.targetTotal - summary.paidTotal)
  val paidCount = summary.installments.size
  val isComplete = paidCount >= plan.months
  val maturityDate = remember(plan.startDate, plan.months) {
    KhataFormatters.advanceMonthsIso(plan.startDate, (plan.months - 1).coerceAtLeast(0))
  }
  val estInterest = remember(plan.monthlyAmount, plan.months, plan.rate) {
    if (plan.rate > 0.0) {
      val avgMonths = (plan.months + 1) / 2.0
      plan.monthlyAmount * plan.months * (plan.rate / 100.0) * (avgMonths / 12.0)
    } else 0.0
  }
  val estPayout = summary.targetTotal + estInterest
  val nextSlotDate = KhataFormatters.advanceMonthsIso(plan.startDate, paidCount)
  val nextSlotNote = "Installment #${paidCount + 1}"

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = plan.name,
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "$curr · ${if (plan.closed) "Closed" else if (isComplete) "Completed" else "Active"} · $paidCount/${plan.months} mo",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("dps_detail_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_navigate_back),
            )
          }
        },
        actions = {
          IconButton(
            onClick = { onEditPlan(plan) },
            modifier = Modifier.testTag("dps_detail_edit_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Edit,
              contentDescription = stringResource(R.string.cd_edit_item),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = { showDeletePlanDialog = true },
            modifier = Modifier.testTag("dps_detail_delete_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = stringResource(R.string.cd_delete_item),
              tint = semantic.expense,
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = { onAddInstallment(plan, if (!isComplete) nextSlotDate else today, if (!isComplete) nextSlotNote else "") },
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text(if (!isComplete && !plan.closed) "Log #${paidCount + 1}" else "Add Payment") },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("dps_detail_fab_add_inst"),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        // Hero Progress Card
        item {
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.Transparent,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors = if (plan.closed) {
                      listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary)
                    } else {
                      listOf(MaterialTheme.colorScheme.primary, semantic.income)
                    },
                  ),
                )
                .padding(20.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                  DpsProgressRing(
                    progress = summary.progress,
                    size = 92.dp,
                    strokeWidth = 9.dp,
                    trackColor = Color.White.copy(alpha = 0.24f),
                    progressColor = Color.White,
                    centerText = "${(summary.progress * 100).toInt()}%",
                    centerSubtext = "$paidCount/${plan.months}",
                    centerTextColor = Color.White,
                  )
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "Total Paid",
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White.copy(alpha = 0.85f),
                    )
                    Text(
                      text = KhataFormatters.formatMoney(summary.paidTotal, curr, shortAmounts),
                      style = AmountDisplayStyle,
                      color = Color.White,
                    )
                    Text(
                      text = "Goal: ${KhataFormatters.formatMoney(summary.targetTotal, curr, shortAmounts)}",
                      style = AmountChipStyle,
                      color = Color.White.copy(alpha = 0.9f),
                    )
                    if (!plan.closed && remaining > 0) {
                      Text(
                        text = "Left: ${KhataFormatters.formatMoney(remaining, curr, shortAmounts)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                      )
                    }
                  }
                }

                // Detail metrics grid (2x2)
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  HeroMetricTile(
                    label = "Monthly",
                    value = KhataFormatters.formatMoney(plan.monthlyAmount, curr, false),
                    modifier = Modifier.weight(1f),
                  )
                  HeroMetricTile(
                    label = "Start Date",
                    value = KhataFormatters.formatDateDisplay(plan.startDate),
                    modifier = Modifier.weight(1f),
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  HeroMetricTile(
                    label = "Interest Rate",
                    value = if (plan.rate > 0) "${String.format(Locale.US, "%.2f", plan.rate).trimEnd('0').trimEnd('.')}%" else "0% (Committee)",
                    modifier = Modifier.weight(1f),
                  )
                  HeroMetricTile(
                    label = if (plan.closed) "Closed On" else "Est. Maturity",
                    value = KhataFormatters.formatDateDisplay(plan.receivedOn ?: maturityDate),
                    modifier = Modifier.weight(1f),
                  )
                }
              }
            }
          }
        }

        // Payout Summary or Estimated Return Banner
        if (plan.closed && plan.receivedAmount != null) {
          val gain = plan.receivedAmount - summary.paidTotal
          item {
            Card(
              colors = CardDefaults.cardColors(containerColor = semantic.incomeContainer),
              shape = RoundedCornerShape(18.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(Icons.Rounded.TaskAlt, contentDescription = null, tint = semantic.income)
                  Text(
                    text = "Payout Received",
                    style = MaterialTheme.typography.titleSmall,
                    color = semantic.income,
                  )
                  Spacer(Modifier.weight(1f))
                  Text(
                    text = KhataFormatters.formatMoney(plan.receivedAmount, curr, false),
                    style = AmountRowStyle,
                    fontWeight = FontWeight.Bold,
                    color = semantic.income,
                  )
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "Net Return: ${KhataFormatters.formatMoney(gain, curr, false, showSign = true)}",
                    style = AmountChipStyle,
                    color = if (gain >= 0) semantic.income else semantic.expense,
                  )
                  plan.payoutInterest?.takeIf { it > 0 }?.let {
                    Text(
                      text = "Interest: ${KhataFormatters.formatMoney(it, curr, false)}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                plan.payoutDeduction?.takeIf { it > 0 }?.let {
                  Text(
                    text = "Deduction / Fee: ${KhataFormatters.formatMoney(it, curr, false)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.expense,
                  )
                }
              }
            }
          }
        } else if (plan.rate > 0.0) {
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
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  contentAlignment = Alignment.Center,
                  modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(semantic.amberContainer),
                ) {
                  Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = semantic.amber)
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Estimated Maturity Payout",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = "Includes ~${KhataFormatters.formatMoney(estInterest, curr, false)} est. profit",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Text(
                  text = KhataFormatters.formatMoney(estPayout, curr, shortAmounts),
                  style = AmountRowStyle,
                  fontWeight = FontWeight.Bold,
                  color = semantic.amber,
                )
              }
            }
          }
        }

        // Quick Action Row
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onAddInstallment(plan, if (!isComplete) nextSlotDate else today, if (!isComplete) nextSlotNote else "") },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f).testTag("dps_detail_add_inst_btn"),
            ) {
              Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (!isComplete) "Pay #${paidCount + 1}" else "Log Payment")
            }
            OutlinedButton(
              onClick = { onEditPlan(plan) },
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (plan.closed) "Edit Payout" else "Edit / Close")
            }
          }
        }

        // Sub-Tab Switcher: Installments vs Month Schedule
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            FilterChip(
              selected = activeTab == DpsDetailTab.INSTALLMENTS,
              onClick = { activeTab = DpsDetailTab.INSTALLMENTS },
              leadingIcon = {
                Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text("Installments ($paidCount)") },
              modifier = Modifier.testTag("dps_tab_installments"),
            )
            FilterChip(
              selected = activeTab == DpsDetailTab.SCHEDULE,
              onClick = { activeTab = DpsDetailTab.SCHEDULE },
              leadingIcon = {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              label = { Text("Schedule (${plan.months} mo)") },
              modifier = Modifier.testTag("dps_tab_schedule"),
            )
            Spacer(Modifier.weight(1f))
            if (activeTab == DpsDetailTab.INSTALLMENTS && summary.installments.size > 1) {
              IconButton(
                onClick = { newestFirst = !newestFirst },
                modifier = Modifier.testTag("dps_sort_installments_btn"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Sort,
                  contentDescription = if (newestFirst) "Sort oldest first" else "Sort newest first",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        if (activeTab == DpsDetailTab.INSTALLMENTS) {
          if (summary.installments.size > 3) {
            item {
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search note, SMS ref, date, amount…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                  if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                      Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                    }
                  }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surface,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier.fillMaxWidth().testTag("dps_search_installments"),
              )
            }
          }

          if (displayedInstallments.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Rounded.Payments,
                title = if (summary.installments.isEmpty()) "No installments recorded yet" else "No matching payments",
                subtitle = if (summary.installments.isEmpty()) {
                  "Tap Log #1 above to record your first installment for this plan."
                } else {
                  "Try clearing your search keyword."
                },
              )
            }
          } else {
            items(displayedInstallments, key = { it.entity.uuid }) { item ->
              InstallmentCard(
                numbered = item,
                currencyCode = curr,
                onEdit = { onEditInstallment(plan, item.entity) },
                onDelete = { installmentToDelete = item.entity },
              )
            }
          }
        } else {
          // Month-by-Month Schedule Timeline
          itemsIndexed(scheduleSlots, key = { _, s -> s.monthNumber }) { _, slot ->
            ScheduleSlotCard(
              slot = slot,
              monthlyAmount = plan.monthlyAmount,
              currencyCode = curr,
              onClick = {
                if (slot.recorded != null) {
                  onEditInstallment(plan, slot.recorded)
                } else {
                  onAddInstallment(plan, slot.expectedDate, "Installment #${slot.monthNumber}")
                }
              },
            )
          }
        }
      }
    }
  }

  if (showDeletePlanDialog) {
    AlertDialog(
      onDismissRequest = { showDeletePlanDialog = false },
      title = { Text("Delete DPS Plan?") },
      text = {
        Text("This will permanently remove \"${plan.name}\" and all ${summary.installments.size} recorded installments.")
      },
      dismissButton = {
        TextButton(onClick = { showDeletePlanDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
      confirmButton = {
        Button(
          onClick = {
            showDeletePlanDialog = false
            onDeletePlan(plan)
          },
          colors = ButtonDefaults.buttonColors(containerColor = semantic.expense),
        ) {
          Text(stringResource(R.string.delete))
        }
      },
    )
  }

  installmentToDelete?.let { inst ->
    AlertDialog(
      onDismissRequest = { installmentToDelete = null },
      title = { Text("Delete Installment?") },
      text = {
        Text("Remove ${KhataFormatters.formatMoney(inst.amount, curr, false)} from ${KhataFormatters.formatDateDisplay(inst.date)}?")
      },
      dismissButton = {
        TextButton(onClick = { installmentToDelete = null }) {
          Text(stringResource(R.string.cancel))
        }
      },
      confirmButton = {
        Button(
          onClick = {
            installmentToDelete = null
            onDeleteInstallment(inst)
          },
          colors = ButtonDefaults.buttonColors(containerColor = semantic.expense),
        ) {
          Text(stringResource(R.string.delete))
        }
      },
    )
  }
}

@Composable
private fun HeroMetricTile(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(12.dp))
      .background(Color.White.copy(alpha = 0.14f))
      .padding(horizontal = 12.dp, vertical = 9.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color.White.copy(alpha = 0.78f),
    )
    Spacer(Modifier.height(2.dp))
    Text(
      text = value,
      style = AmountChipStyle,
      fontWeight = FontWeight.SemiBold,
      color = Color.White,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
private fun InstallmentCard(
  numbered: NumberedInstallment,
  currencyCode: String,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val inst = numbered.entity
  Card(
    onClick = onEdit,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.cardBorder),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dps_inst_card_${numbered.number}"),
  ) {
    Column(
      modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(semantic.incomeContainer),
        ) {
          Text(
            text = "#${numbered.number}",
            style = AmountChipStyle,
            fontWeight = FontWeight.Bold,
            color = semantic.income,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = KhataFormatters.formatDateDisplay(inst.date),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "Cumulative: ${KhataFormatters.formatMoney(numbered.runningTotal, currencyCode, false)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = KhataFormatters.formatMoney(inst.amount, currencyCode, false),
          style = AmountRowStyle,
          fontWeight = FontWeight.Bold,
          color = semantic.income,
        )
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = stringResource(R.string.cd_delete_item),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
          )
        }
      }

      if (!inst.note.isNullOrBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .padding(end = 8.dp),
        ) {
          Text(
            text = inst.note.trim(),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun ScheduleSlotCard(
  slot: ScheduleSlot,
  monthlyAmount: Double,
  currencyCode: String,
  onClick: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val (icon, tint, containerBg, badgeText, borderColor) = when (slot.status) {
    SlotStatus.PAID -> SlotVisual(
      icon = Icons.Rounded.CheckCircle,
      tint = semantic.income,
      bg = semantic.incomeContainer,
      badge = "Paid",
      border = semantic.cardBorder,
    )
    SlotStatus.OVERDUE -> SlotVisual(
      icon = Icons.Rounded.WarningAmber,
      tint = semantic.amber,
      bg = semantic.amberContainer,
      badge = "Overdue",
      border = semantic.amber.copy(alpha = 0.55f),
    )
    SlotStatus.NEXT_DUE -> SlotVisual(
      icon = Icons.Rounded.Schedule,
      tint = MaterialTheme.colorScheme.primary,
      bg = MaterialTheme.colorScheme.primaryContainer,
      badge = "Next Due",
      border = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
    )
    SlotStatus.UPCOMING -> SlotVisual(
      icon = Icons.Rounded.RadioButtonUnchecked,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      bg = MaterialTheme.colorScheme.surfaceContainerHigh,
      badge = "Upcoming",
      border = semantic.cardBorder,
    )
  }

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(if (slot.status == SlotStatus.NEXT_DUE || slot.status == SlotStatus.OVERDUE) 1.5.dp else 1.dp, borderColor),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dps_slot_${slot.monthNumber}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .background(containerBg),
      ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
      }

      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Month ${slot.monthNumber}",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Surface(color = containerBg, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = badgeText,
              style = MaterialTheme.typography.labelSmall,
              color = tint,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        Text(
          text = if (slot.recorded != null) {
            "Paid ${KhataFormatters.formatDateDisplay(slot.recorded.date)}"
          } else {
            "Expected ${KhataFormatters.formatDateDisplay(slot.expectedDate)}"
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = KhataFormatters.formatMoney(slot.recorded?.amount ?: monthlyAmount, currencyCode, false),
          style = AmountRowStyle,
          fontWeight = FontWeight.Bold,
          color = if (slot.recorded != null) semantic.income else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (slot.recorded != null) "Tap to edit" else "Tap to pay",
          style = MaterialTheme.typography.labelSmall,
          color = if (slot.recorded != null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

private data class SlotVisual(
  val icon: androidx.compose.ui.graphics.vector.ImageVector,
  val tint: Color,
  val bg: Color,
  val badge: String,
  val border: Color,
)
