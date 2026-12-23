package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.DpsPlanEntity
import com.example.ui.DpsPlanSummary
import com.example.ui.KhataUiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.AmountDisplayStyle
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale
import kotlin.math.max

private enum class DpsFilter { ALL, ACTIVE, CLOSED }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DpsPlansScreen(
  state: KhataUiState.Ready,
  onBack: () -> Unit,
  onOpenPlan: (DpsPlanEntity) -> Unit,
  onAddPlan: () -> Unit,
  onEditPlan: (DpsPlanEntity) -> Unit,
  onPayNext: (DpsPlanEntity, String, String) -> Unit,
  onToggleDeductDps: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val semantic = KhataThemeTokens.colors
  val short = state.profile.shortAmounts
  val today = remember { KhataFormatters.todayIso() }
  var filter by remember { mutableStateOf(DpsFilter.ALL) }

  val activePlans = remember(state.dpsSummaries) { state.dpsSummaries.filter { !it.plan.closed } }
  val closedPlans = remember(state.dpsSummaries) { state.dpsSummaries.filter { it.plan.closed } }

  val filteredPlans = remember(state.dpsSummaries, filter) {
    when (filter) {
      DpsFilter.ALL -> state.dpsSummaries
      DpsFilter.ACTIVE -> activePlans
      DpsFilter.CLOSED -> closedPlans
    }.sortedWith(compareBy<DpsPlanSummary> { it.plan.closed }.thenByDescending { it.paidTotal })
  }

  // Group active savings per currency so SAR and BDT are never mixed blindly
  val activeByCurrency = remember(activePlans) {
    activePlans.groupBy { it.currencyCode }.entries.toList()
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    contentWindowInsets = WindowInsets.safeDrawing,
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = stringResource(R.string.dps_plans),
              style = MaterialTheme.typography.titleLarge,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${activePlans.size} active · ${closedPlans.size} closed",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("dps_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_navigate_back),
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
        onClick = onAddPlan,
        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
        text = { Text("New Plan") },
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.testTag("dps_fab_add_plan"),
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
        // Hero Summary Card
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
                    colors = listOf(
                      MaterialTheme.colorScheme.primary,
                      semantic.income,
                    ),
                  ),
                )
                .padding(20.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Savings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                    }
                    Text(
                      text = "Active Locked Savings",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color.White.copy(alpha = 0.9f),
                    )
                  }
                  Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp),
                  ) {
                    Text(
                      text = "${state.dpsSummaries.sumOf { it.installments.size }} payments",
                      style = MaterialTheme.typography.labelSmall,
                      color = Color.White,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                }

                if (activeByCurrency.isEmpty()) {
                  Text(
                    text = "No active plans",
                    style = AmountDisplayStyle,
                    color = Color.White,
                  )
                  Text(
                    text = "Create a DPS or Committee plan to track monthly installments & maturity payouts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.85f),
                  )
                } else {
                  activeByCurrency.forEach { (curr, plans) ->
                    val saved = plans.sumOf { it.paidTotal }
                    val target = plans.sumOf { it.targetTotal }
                    val remaining = max(0.0, target - saved)
                    val progress = if (target > 0) (saved / target).toFloat().coerceIn(0f, 1f) else 0f
                    val pct = (progress * 100).toInt()
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom,
                      ) {
                        Text(
                          text = KhataFormatters.formatMoney(saved, curr, short),
                          style = AmountDisplayStyle,
                          color = Color.White,
                        )
                        Text(
                          text = "$pct% of ${KhataFormatters.formatMoney(target, curr, short)}",
                          style = AmountChipStyle,
                          color = Color.White.copy(alpha = 0.9f),
                        )
                      }
                      LinearProgressIndicator(
                        progress = { progress },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.24f),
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
                          text = "Remaining: ${KhataFormatters.formatMoney(remaining, curr, short)}",
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.White.copy(alpha = 0.86f),
                        )
                        Text(
                          text = "${plans.sumOf { it.installments.size }}/${plans.sumOf { it.plan.months }} mo",
                          style = MaterialTheme.typography.labelSmall,
                          color = Color.White.copy(alpha = 0.86f),
                        )
                      }
                    }
                  }
                }

                // Inline balance-deduction toggle
                Surface(
                  color = Color.White.copy(alpha = 0.14f),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                      Text(
                        text = "Deduct from Available Balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                      )
                      Text(
                        text = if (state.profile.deductDpsFromBalance) {
                          "Active DPS is excluded from spendable wallet total"
                        } else {
                          "Wallet balance shows total cash before DPS deduction"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                      )
                    }
                    Switch(
                      checked = state.profile.deductDpsFromBalance,
                      onCheckedChange = onToggleDeductDps,
                      colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                        checkedTrackColor = Color.White,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.25f),
                      ),
                      modifier = Modifier.testTag("dps_deduct_balance_switch"),
                    )
                  }
                }
              }
            }
          }
        }

        // Filter Chips
        if (state.dpsSummaries.isNotEmpty()) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilterChip(
                selected = filter == DpsFilter.ALL,
                onClick = { filter = DpsFilter.ALL },
                label = { Text("All (${state.dpsSummaries.size})") },
                modifier = Modifier.testTag("dps_filter_all"),
              )
              FilterChip(
                selected = filter == DpsFilter.ACTIVE,
                onClick = { filter = DpsFilter.ACTIVE },
                label = { Text("Active (${activePlans.size})") },
                modifier = Modifier.testTag("dps_filter_active"),
              )
              FilterChip(
                selected = filter == DpsFilter.CLOSED,
                onClick = { filter = DpsFilter.CLOSED },
                label = { Text("Closed (${closedPlans.size})") },
                modifier = Modifier.testTag("dps_filter_closed"),
              )
            }
          }
        }

        // Plans List or Empty State
        if (filteredPlans.isEmpty()) {
          item {
            EmptyStateCard(
              icon = Icons.Rounded.Savings,
              title = if (state.dpsSummaries.isEmpty()) {
                "No DPS or Committee plans yet"
              } else {
                "No plans match this filter"
              },
              subtitle = if (state.dpsSummaries.isEmpty()) {
                "Track monthly installments, committee turns, due dates, and maturity payouts in one place."
              } else {
                "Try switching between All, Active, and Closed plans."
              },
            )
            if (state.dpsSummaries.isEmpty()) {
              Spacer(Modifier.height(12.dp))
              Button(
                onClick = onAddPlan,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create First Plan")
              }
            }
          }
        } else {
          items(filteredPlans, key = { it.plan.uuid }) { summary ->
            DpsOverviewCard(
              summary = summary,
              todayIso = today,
              shortAmounts = short,
              onOpenDetail = { onOpenPlan(summary.plan) },
              onEditPlan = { onEditPlan(summary.plan) },
              onPayNext = {
                val nextSlotIndex = summary.installments.size
                val dueDate = KhataFormatters.advanceMonthsIso(summary.plan.startDate, nextSlotIndex)
                val note = "Installment #${nextSlotIndex + 1}"
                onPayNext(summary.plan, dueDate, note)
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun DpsOverviewCard(
  summary: DpsPlanSummary,
  todayIso: String,
  shortAmounts: Boolean,
  onOpenDetail: () -> Unit,
  onEditPlan: () -> Unit,
  onPayNext: () -> Unit,
) {
  val semantic = KhataThemeTokens.colors
  val plan = summary.plan
  val paidCount = summary.installments.size
  val isComplete = paidCount >= plan.months
  val remaining = max(0.0, summary.targetTotal - summary.paidTotal)
  val nextDueDate = remember(plan.startDate, paidCount) {
    KhataFormatters.advanceMonthsIso(plan.startDate, paidCount)
  }
  val isOverdue = !plan.closed && !isComplete && nextDueDate < todayIso
  val estInterest = remember(summary.targetTotal, plan.rate, plan.months) {
    if (plan.rate > 0.0) {
      // Approximate simple interest on recurring monthly deposits
      val avgMonths = (plan.months + 1) / 2.0
      plan.monthlyAmount * plan.months * (plan.rate / 100.0) * (avgMonths / 12.0)
    } else 0.0
  }
  val estPayout = summary.targetTotal + estInterest

  Card(
    onClick = onOpenDetail,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.cardBorder),
    shape = RoundedCornerShape(22.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("dps_plan_card_${plan.uuid.take(8)}"),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header row with title, currency badge, status pill, edit icon
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        DpsProgressRing(
          progress = summary.progress,
          size = 60.dp,
          strokeWidth = 6.dp,
          trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          progressColor = when {
            plan.closed -> MaterialTheme.colorScheme.outline
            isOverdue -> semantic.amber
            else -> semantic.income
          },
          centerText = "${(summary.progress * 100).toInt()}%",
        )

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = plan.name,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Surface(
              color = MaterialTheme.colorScheme.secondaryContainer,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = summary.currencyCode,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            val (statusLabel, statusBg, statusFg) = when {
              plan.closed -> Triple("Closed", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
              isComplete -> Triple("Completed", semantic.incomeContainer, semantic.income)
              isOverdue -> Triple("Overdue", semantic.amberContainer, semantic.amber)
              else -> Triple("Active", semantic.incomeContainer, semantic.income)
            }
            Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
              Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = statusFg,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }

        IconButton(
          onClick = onEditPlan,
          modifier = Modifier.testTag("dps_edit_plan_${plan.uuid.take(8)}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Edit,
            contentDescription = stringResource(R.string.cd_edit_item),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
          )
        }
      }

      // Amount stats strip
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(14.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        DpsMiniStat(
          label = "Saved",
          value = KhataFormatters.formatMoney(summary.paidTotal, summary.currencyCode, shortAmounts),
          valueColor = semantic.income,
        )
        DpsMiniStat(
          label = "Remaining",
          value = KhataFormatters.formatMoney(remaining, summary.currencyCode, shortAmounts),
          valueColor = MaterialTheme.colorScheme.onSurface,
        )
        DpsMiniStat(
          label = "Monthly",
          value = KhataFormatters.formatMoney(plan.monthlyAmount, summary.currencyCode, shortAmounts),
          valueColor = MaterialTheme.colorScheme.onSurface,
          alignment = Alignment.End,
        )
      }

      // Due date & Interest info line
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Icon(
            imageVector = when {
              plan.closed || isComplete -> Icons.Rounded.CheckCircle
              isOverdue -> Icons.Rounded.WarningAmber
              else -> Icons.Rounded.Schedule
            },
            contentDescription = null,
            tint = when {
              plan.closed -> MaterialTheme.colorScheme.onSurfaceVariant
              isComplete -> semantic.income
              isOverdue -> semantic.amber
              else -> MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = when {
              plan.closed -> plan.receivedOn?.let { "Received ${KhataFormatters.formatDateDisplay(it)}" } ?: "Plan closed"
              isComplete -> "All ${plan.months} installments paid"
              isOverdue -> "Due ${KhataFormatters.formatDateDisplay(nextDueDate)}"
              else -> "Next: ${KhataFormatters.formatDateDisplay(nextDueDate)}"
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (isOverdue) semantic.amber else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = if (plan.rate > 0.0) {
            "Est. ${KhataFormatters.formatMoney(estPayout, summary.currencyCode, shortAmounts)} (${String.format(Locale.US, "%.1f", plan.rate)}%)"
          } else {
            "$paidCount/${plan.months} mo"
          },
          style = AmountChipStyle,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      HorizontalDivider(color = semantic.cardBorder)

      // Action buttons
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onOpenDetail,
          shape = RoundedCornerShape(12.dp),
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
          modifier = Modifier
            .weight(1f)
            .testTag("dps_open_schedule_${plan.uuid.take(8)}"),
        ) {
          Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("Schedule & List", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (!plan.closed && !isComplete) {
          Button(
            onClick = onPayNext,
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = if (isOverdue) semantic.amber else MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier
              .weight(1f)
              .testTag("dps_pay_next_${plan.uuid.take(8)}"),
          ) {
            Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pay #${paidCount + 1}", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }
    }
  }
}

@Composable
internal fun DpsMiniStat(
  label: String,
  value: String,
  valueColor: Color,
  alignment: Alignment.Horizontal = Alignment.Start,
) {
  Column(horizontalAlignment = alignment) {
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
      color = valueColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun DpsProgressRing(
  progress: Float,
  size: Dp,
  strokeWidth: Dp,
  trackColor: Color,
  progressColor: Color,
  centerText: String,
  centerSubtext: String? = null,
  centerTextColor: Color = MaterialTheme.colorScheme.onSurface,
  modifier: Modifier = Modifier,
) {
  val animated by animateFloatAsState(
    targetValue = progress.coerceIn(0f, 1f),
    animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
    label = "dps_ring_progress",
  )

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier.size(size),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      val inset = strokePx / 2f
      val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      if (animated > 0f) {
        drawArc(
          color = progressColor,
          startAngle = -90f,
          sweepAngle = animated * 360f,
          useCenter = false,
          topLeft = Offset(inset, inset),
          size = arcSize,
          style = Stroke(width = strokePx, cap = StrokeCap.Round),
        )
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = centerText,
        style = if (size >= 84.dp) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = centerTextColor,
      )
      if (!centerSubtext.isNullOrBlank()) {
        Text(
          text = centerSubtext,
          style = MaterialTheme.typography.labelSmall,
          color = centerTextColor.copy(alpha = 0.8f),
        )
      }
    }
  }
}
