package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.CategoryTotal
import com.example.ui.DualWalletMonthPoint
import com.example.ui.MonthlyPoint
import com.example.ui.theme.AmountChipStyle
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max

@Composable
fun InteractiveMonthlySummaryChart(
  points: List<MonthlyPoint>,
  currencyCode: String,
  shortAmounts: Boolean,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val gridColor = MaterialTheme.colorScheme.outlineVariant
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
  var isLineMode by remember { mutableStateOf(false) }
  var selectedIdx by remember(points) { mutableStateOf(points.lastIndex.takeIf { it >= 0 }) }

  if (points.isEmpty()) {
    Box(modifier = modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
      Text("No monthly data yet", style = MaterialTheme.typography.bodySmall, color = labelColor)
    }
    return
  }

  val maxVal = max(1.0, points.maxOf { max(it.income, it.expense) })
  val anim by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = 550),
    label = "summary_chart_anim",
  )

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Legend + Chart Type Switcher
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        ChartLegendItem(color = semantic.income, label = "Income")
        ChartLegendItem(color = semantic.expense, label = "Expense")
        if (isLineMode) ChartLegendItem(color = semantic.amber, label = "Net")
      }
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          onClick = { isLineMode = false },
          shape = RoundedCornerShape(8.dp),
          color = if (!isLineMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Icon(
            imageVector = Icons.Rounded.BarChart,
            contentDescription = "Bar chart",
            tint = if (!isLineMode) MaterialTheme.colorScheme.primary else labelColor,
            modifier = Modifier.padding(6.dp).size(18.dp),
          )
        }
        Surface(
          onClick = { isLineMode = true },
          shape = RoundedCornerShape(8.dp),
          color = if (isLineMode) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
          Icon(
            imageVector = Icons.Rounded.ShowChart,
            contentDescription = "Line trend chart",
            tint = if (isLineMode) MaterialTheme.colorScheme.primary else labelColor,
            modifier = Modifier.padding(6.dp).size(18.dp),
          )
        }
      }
    }

    // Interactive Canvas
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(180.dp)
        .pointerInput(points) {
          detectTapGestures { offset ->
            val idx = ((offset.x / size.width) * points.size).toInt().coerceIn(0, points.lastIndex)
            selectedIdx = idx
          }
        },
    ) {
      val padBottom = 10.dp.toPx()
      val chartH = size.height - padBottom
      val stepW = size.width / points.size

      // Grid lines
      listOf(0f, 0.5f, 1f).forEach { frac ->
        val y = chartH * frac
        drawLine(
          color = gridColor.copy(alpha = if (frac == 1f) 0.9f else 0.45f),
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 1.dp.toPx(),
        )
      }

      // Highlight selected column
      selectedIdx?.let { idx ->
        drawRoundRect(
          color = semantic.income.copy(alpha = 0.08f),
          topLeft = Offset(stepW * idx + 2.dp.toPx(), 0f),
          size = Size(stepW - 4.dp.toPx(), chartH),
          cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )
      }

      if (!isLineMode) {
        val barW = (stepW * 0.28f).coerceAtMost(22.dp.toPx())
        val gap = 4.dp.toPx()
        points.forEachIndexed { idx, pt ->
          val cx = stepW * idx + stepW / 2f
          val incH = ((pt.income / maxVal).toFloat() * chartH * 0.92f * anim).coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
          val expH = ((pt.expense / maxVal).toFloat() * chartH * 0.92f * anim).coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)
          drawRoundRect(
            color = semantic.income,
            topLeft = Offset(cx - barW - gap / 2f, chartH - incH),
            size = Size(barW, incH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )
          drawRoundRect(
            color = semantic.expense,
            topLeft = Offset(cx + gap / 2f, chartH - expH),
            size = Size(barW, expH),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )
        }
      } else {
        val incPts = points.mapIndexed { idx, pt ->
          val x = stepW * idx + stepW / 2f
          val y = chartH - ((pt.income / maxVal).toFloat() * chartH * 0.9f * anim)
          Offset(x, y)
        }
        val expPts = points.mapIndexed { idx, pt ->
          val x = stepW * idx + stepW / 2f
          val y = chartH - ((pt.expense / maxVal).toFloat() * chartH * 0.9f * anim)
          Offset(x, y)
        }
        val netPts = points.mapIndexed { idx, pt ->
          val net = (pt.income - pt.expense).coerceAtLeast(0.0)
          val x = stepW * idx + stepW / 2f
          val y = chartH - ((net / maxVal).toFloat() * chartH * 0.9f * anim)
          Offset(x, y)
        }

        // Income gradient area fill
        if (incPts.size > 1) {
          val fillPath = Path().apply {
            moveTo(incPts.first().x, chartH)
            incPts.forEach { lineTo(it.x, it.y) }
            lineTo(incPts.last().x, chartH)
            close()
          }
          drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
              listOf(semantic.income.copy(alpha = 0.22f), Color.Transparent),
              startY = 0f,
              endY = chartH,
            ),
          )
        }

        drawSmoothLine(incPts, semantic.income, 3.dp.toPx())
        drawSmoothLine(expPts, semantic.expense, 3.dp.toPx())
        drawSmoothLine(netPts, semantic.amber, 2.dp.toPx())

        incPts.forEachIndexed { i, p ->
          val r = if (i == selectedIdx) 5.5.dp.toPx() else 3.5.dp.toPx()
          drawCircle(color = Color.White, radius = r + 1.5.dp.toPx(), center = p)
          drawCircle(color = semantic.income, radius = r, center = p)
        }
        expPts.forEachIndexed { i, p ->
          val r = if (i == selectedIdx) 5.5.dp.toPx() else 3.5.dp.toPx()
          drawCircle(color = Color.White, radius = r + 1.5.dp.toPx(), center = p)
          drawCircle(color = semantic.expense, radius = r, center = p)
        }
      }
    }

    // Month labels (tappable too)
    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEachIndexed { idx, pt ->
        val selected = idx == selectedIdx
        Text(
          text = pt.label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = if (selected) MaterialTheme.colorScheme.primary else labelColor,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { selectedIdx = idx }
            .padding(vertical = 4.dp),
        )
      }
    }

    // Interactive Tooltip Card for tapped month
    val active = selectedIdx?.let { points.getOrNull(it) }
    AnimatedVisibility(visible = active != null) {
      if (active != null) {
        val net = active.income - active.expense
        val savingsPct = if (active.income > 0) ((net / active.income) * 100.0).toInt() else 0
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.dp, semantic.cardBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${active.label} ${active.yearMonth.take(4)}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (active.income > 0) {
                Surface(
                  color = if (net >= 0) semantic.incomeContainer else semantic.expenseContainer,
                  shape = RoundedCornerShape(6.dp),
                ) {
                  Text(
                    text = if (net >= 0) "Saved $savingsPct%" else "Deficit",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (net >= 0) semantic.income else semantic.expense,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
              }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              TooltipMetric("Income", KhataFormatters.formatMoney(active.income, currencyCode, shortAmounts), semantic.income)
              TooltipMetric("Expense", KhataFormatters.formatMoney(active.expense, currencyCode, shortAmounts), semantic.expense)
              TooltipMetric("Net", KhataFormatters.formatMoney(net, currencyCode, shortAmounts, showSign = true), if (net >= 0) semantic.income else semantic.expense)
            }
            if (active.topCategory.isNotBlank()) {
              Text(
                text = "Top spending category: ${active.topCategory}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CrossWalletComparisonChart(
  points: List<DualWalletMonthPoint>,
  avgRate: Double,
  shortAmounts: Boolean,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val gridColor = MaterialTheme.colorScheme.outlineVariant
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
  var showExpense by remember { mutableStateOf(true) }
  var selectedIdx by remember(points) { mutableStateOf(points.lastIndex.takeIf { it >= 0 }) }

  if (points.isEmpty()) return

  val maxVal = max(
    1.0,
    points.maxOf {
      if (showExpense) it.bdtExpense + it.sarExpenseInBdt
      else it.bdtIncome + it.sarIncomeInBdt
    },
  )
  val totalBdt = points.sumOf { if (showExpense) it.bdtExpense else it.bdtIncome }
  val totalSarInBdt = points.sumOf { if (showExpense) it.sarExpenseInBdt else it.sarIncomeInBdt }
  val totalSarRaw = points.sumOf { if (showExpense) it.sarExpenseRaw else it.sarIncomeRaw }
  val grandTotal = max(1.0, totalBdt + totalSarInBdt)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(
          selected = showExpense,
          onClick = { showExpense = true },
          label = { Text("Spending") },
        )
        FilterChip(
          selected = !showExpense,
          onClick = { showExpense = false },
          label = { Text("Income") },
        )
      }
      Text(
        text = "1 SAR ≈ ৳${String.format(Locale.US, "%.1f", avgRate)}",
        style = MaterialTheme.typography.labelSmall,
        color = labelColor,
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
      ChartLegendItem(color = semantic.income, label = "BDT Wallet (৳)")
      ChartLegendItem(color = semantic.amber, label = "SAR Wallet (৳ equiv.)")
    }

    // Stacked comparison bar chart
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(165.dp)
        .pointerInput(points) {
          detectTapGestures { offset ->
            val idx = ((offset.x / size.width) * points.size).toInt().coerceIn(0, points.lastIndex)
            selectedIdx = idx
          }
        },
    ) {
      val chartH = size.height - 8.dp.toPx()
      val stepW = size.width / points.size
      val barW = (stepW * 0.48f).coerceAtMost(32.dp.toPx())

      drawLine(gridColor, Offset(0f, chartH), Offset(size.width, chartH), 1.dp.toPx())
      drawLine(gridColor.copy(alpha = 0.45f), Offset(0f, chartH * 0.5f), Offset(size.width, chartH * 0.5f), 1.dp.toPx())

      points.forEachIndexed { idx, pt ->
        val cx = stepW * idx + stepW / 2f
        val bdtV = if (showExpense) pt.bdtExpense else pt.bdtIncome
        val sarV = if (showExpense) pt.sarExpenseInBdt else pt.sarIncomeInBdt
        val bdtH = ((bdtV / maxVal).toFloat() * chartH * 0.9f)
        val sarH = ((sarV / maxVal).toFloat() * chartH * 0.9f)

        if (idx == selectedIdx) {
          drawRoundRect(
            color = semantic.amber.copy(alpha = 0.08f),
            topLeft = Offset(stepW * idx + 2.dp.toPx(), 0f),
            size = Size(stepW - 4.dp.toPx(), chartH),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
          )
        }
        if (bdtH > 0) {
          drawRoundRect(
            color = semantic.income,
            topLeft = Offset(cx - barW / 2f, chartH - bdtH),
            size = Size(barW, bdtH),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
          )
        }
        if (sarH > 0) {
          drawRoundRect(
            color = semantic.amber,
            topLeft = Offset(cx - barW / 2f, chartH - bdtH - sarH),
            size = Size(barW, sarH),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
          )
        }
      }
    }

    Row(modifier = Modifier.fillMaxWidth()) {
      points.forEachIndexed { idx, pt ->
        Text(
          text = pt.label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (idx == selectedIdx) FontWeight.Bold else FontWeight.Medium,
          color = if (idx == selectedIdx) MaterialTheme.colorScheme.primary else labelColor,
          textAlign = TextAlign.Center,
          modifier = Modifier
            .weight(1f)
            .clickable { selectedIdx = idx }
            .padding(vertical = 4.dp),
        )
      }
    }

    // Selected month split summary
    selectedIdx?.let { points.getOrNull(it) }?.let { pt ->
      val bdtV = if (showExpense) pt.bdtExpense else pt.bdtIncome
      val sarRaw = if (showExpense) pt.sarExpenseRaw else pt.sarIncomeRaw
      val sarInBdt = if (showExpense) pt.sarExpenseInBdt else pt.sarIncomeInBdt
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, semantic.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          TooltipMetric("BDT (${pt.label})", KhataFormatters.formatMoney(bdtV, "BDT", shortAmounts), semantic.income)
          TooltipMetric("SAR (${pt.label})", KhataFormatters.formatMoney(sarRaw, "SAR", shortAmounts), semantic.amber)
          TooltipMetric("Combined ৳", KhataFormatters.formatMoney(bdtV + sarInBdt, "BDT", shortAmounts), MaterialTheme.colorScheme.onSurface)
        }
      }
    }

    // 6-Month Split Bar
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      val bdtPct = (totalBdt / grandTotal).toFloat()
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text = "BDT ${(bdtPct * 100).toInt()}% (${KhataFormatters.formatMoney(totalBdt, "BDT", shortAmounts)})",
          style = MaterialTheme.typography.labelSmall,
          color = semantic.income,
        )
        Text(
          text = "SAR ${((1f - bdtPct) * 100).toInt()}% (${KhataFormatters.formatMoney(totalSarRaw, "SAR", shortAmounts)})",
          style = MaterialTheme.typography.labelSmall,
          color = semantic.amber,
        )
      }
      LinearProgressIndicator(
        progress = { bdtPct },
        color = semantic.income,
        trackColor = semantic.amber,
        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
      )
    }
  }
}

@Composable
fun InteractiveExpenseDonut(
  items: List<CategoryTotal>,
  currencyCode: String,
  shortAmounts: Boolean,
  onOpenCategoryInLedger: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val total = items.sumOf { it.amount }
  val topItems = items.take(8)
  var selectedCategory by remember(items) { mutableStateOf(topItems.firstOrNull()?.category) }
  val anim by animateFloatAsState(1f, tween(600), label = "interactive_donut")
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier
        .size(210.dp)
        .pointerInput(topItems) {
          detectTapGestures { offset ->
            if (topItems.isEmpty()) return@detectTapGestures
            val cx = size.width / 2f
            val cy = size.height / 2f
            val dx = offset.x - cx
            val dy = offset.y - cy
            if (hypot(dx, dy) < size.width * 0.2f) {
              selectedCategory = null
              return@detectTapGestures
            }
            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
            if (angle < 0f) angle += 360f
            var acc = 0f
            for (item in topItems) {
              val sweep = item.percentage * 360f
              if (angle in acc..(acc + sweep)) {
                selectedCategory = item.category
                break
              }
              acc += sweep
            }
          }
        },
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        if (topItems.isEmpty()) {
          drawArc(trackColor, 0f, 360f, false, style = Stroke(24.dp.toPx()))
        } else {
          var startAngle = -90f
          topItems.forEachIndexed { idx, item ->
            val isSelected = item.category == selectedCategory
            val sweep = (item.percentage * 360f * anim).coerceAtLeast(1.5f)
            val strokeW = if (isSelected) 30.dp.toPx() else 21.dp.toPx()
            drawArc(
              color = ChartPalette[idx % ChartPalette.size],
              startAngle = startAngle,
              sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
              useCenter = false,
              style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            startAngle += sweep
          }
        }
      }
      val activeItem = topItems.firstOrNull { it.category == selectedCategory }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = activeItem?.category ?: "Total Spent",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = KhataFormatters.formatMoney(activeItem?.amount ?: total, currencyCode, shortAmounts),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (activeItem != null) {
          Text(
            text = "${String.format(Locale.US, "%.1f", activeItem.percentage * 100)}% · ${activeItem.count} tx",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    val activeItem = items.firstOrNull { it.category == selectedCategory }
    if (activeItem != null) {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, KhataThemeTokens.colors.cardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column {
            Text(activeItem.category, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "Avg ${KhataFormatters.formatMoney(activeItem.amount / activeItem.count.coerceAtLeast(1), currencyCode, false)} / entry",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          TextButton(onClick = { onOpenCategoryInLedger(activeItem.category) }) {
            Text("View entries")
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
          }
        }
      }
    }

    // Clickable category list
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      items.forEachIndexed { idx, cat ->
        val color = ChartPalette[idx % ChartPalette.size]
        val selected = cat.category == selectedCategory
        Surface(
          onClick = { selectedCategory = cat.category },
          color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f) else Color.Transparent,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Box(modifier = Modifier.size(11.dp).clip(CircleShape).background(color))
              Text(
                text = cat.category,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "${String.format(Locale.US, "%.1f", cat.percentage * 100)}%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = KhataFormatters.formatMoney(cat.amount, currencyCode, shortAmounts),
                style = AmountChipStyle,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
            LinearProgressIndicator(
              progress = { cat.percentage },
              color = color,
              trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun TooltipMetric(label: String, value: String, valueColor: Color) {
  Column {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = AmountChipStyle, fontWeight = FontWeight.Bold, color = valueColor)
  }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSmoothLine(
  pts: List<Offset>,
  color: Color,
  strokeWidth: Float,
) {
  if (pts.size < 2) return
  val path = Path().apply {
    moveTo(pts.first().x, pts.first().y)
    for (i in 1 until pts.size) {
      val prev = pts[i - 1]
      val curr = pts[i]
      val midX = (prev.x + curr.x) / 2f
      cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
    }
  }
  drawPath(
    path = path,
    color = color,
    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
}
