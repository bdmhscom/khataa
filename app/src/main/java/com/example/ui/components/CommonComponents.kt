package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SmokingRooms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.WalletEntity
import com.example.ui.CategoryTotal
import com.example.ui.MonthlyPoint
import com.example.ui.theme.AmountRowStyle
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters
import java.io.File
import java.util.Locale
import kotlin.math.max

@Composable
fun rememberFileBitmap(path: String?): ImageBitmap? {
  return remember(path) {
    if (path.isNullOrBlank()) return@remember null
    runCatching {
      val file = File(path)
      if (!file.exists()) return@runCatching null
      val options = BitmapFactory.Options().apply { inSampleSize = 1 }
      BitmapFactory.decodeFile(file.absolutePath, options)?.asImageBitmap()
    }.getOrNull()
  }
}

@Composable
fun UserAvatar(
  avatarPath: String?,
  name: String,
  size: Dp = 44.dp,
  modifier: Modifier = Modifier,
) {
  val bitmap = rememberFileBitmap(avatarPath)
  if (bitmap != null) {
    Image(
      bitmap = bitmap,
      contentDescription = stringResource(R.string.cd_profile_avatar),
      contentScale = ContentScale.Crop,
      modifier = modifier
        .size(size)
        .clip(CircleShape)
        .border(2.dp, MaterialTheme.colorScheme.primaryContainer, CircleShape),
    )
  } else {
    Box(
      contentAlignment = Alignment.Center,
      modifier = modifier
        .size(size)
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.primaryContainer),
    ) {
      val initials = name.trim().split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
      if (initials.isNotEmpty()) {
        Text(
          text = initials,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.Person,
          contentDescription = stringResource(R.string.cd_profile_avatar),
          tint = MaterialTheme.colorScheme.onPrimaryContainer,
        )
      }
    }
  }
}

fun categoryIcon(category: String, type: String = "expense"): ImageVector {
  val lower = category.lowercase(Locale.US)
  return when {
    "salary" in lower -> Icons.Rounded.Work
    "freelance" in lower -> Icons.Rounded.Laptop
    "interest" in lower -> Icons.Rounded.TrendingUp
    "mobile" in lower || "phone" in lower -> Icons.Rounded.PhoneAndroid
    "food" in lower || "khabus" in lower -> Icons.Rounded.Fastfood
    "cigarette" in lower -> Icons.Rounded.SmokingRooms
    "cafe" in lower || "coffee" in lower || "tea" in lower -> Icons.Rounded.LocalCafe
    "transport" in lower || "travel" in lower -> Icons.Rounded.DirectionsCar
    "health" in lower || "medical" in lower -> Icons.Rounded.LocalHospital
    "shopping" in lower -> Icons.Rounded.ShoppingBag
    "bill" in lower || "utility" in lower -> Icons.Rounded.Receipt
    "fun" in lower || "movie" in lower -> Icons.Rounded.Movie
    "bank" in lower -> Icons.Rounded.AccountBalance
    type == "income" -> Icons.Rounded.AttachMoney
    else -> Icons.AutoMirrored.Rounded.ReceiptLong
  }
}

@Composable
fun WalletSwitcherRow(
  wallets: List<WalletEntity>,
  selectedWallet: WalletEntity?,
  onSelectWallet: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(MaterialTheme.colorScheme.surfaceContainerHigh)
      .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    wallets.forEach { wallet ->
      val selected = wallet.uuid == selectedWallet?.uuid
      Surface(
        onClick = { onSelectWallet(wallet.uuid) },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .height(40.dp)
          .testTag("wallet_switch_${wallet.currencyCode.lowercase(Locale.US)}"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = KhataFormatters.countryFlag(wallet.countryCode),
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = wallet.currencyCode,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (actionLabel != null && onAction != null) {
      Surface(
        onClick = onAction,
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
        )
      }
    }
  }
}

@Composable
fun TransactionRowCard(
  tx: TransactionEntity,
  currencyCode: String,
  accountLabel: String?,
  shortAmounts: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val isIncome = tx.type == "income"
  val tint = if (isIncome) semantic.income else semantic.expense
  val container = if (isIncome) semantic.incomeContainer else semantic.expenseContainer

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.cardBorder),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("tx_row_${tx.uuid.take(8)}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(container),
      ) {
        Icon(
          imageVector = categoryIcon(tx.category, tx.type),
          contentDescription = tx.category,
          tint = tint,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = tx.category,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (tx.hasReceipt || !tx.receiptPath.isNullOrBlank()) {
            Icon(
              imageVector = Icons.Rounded.Photo,
              contentDescription = stringResource(R.string.cd_receipt_thumbnail),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(15.dp),
            )
          }
        }
        if (tx.note.isNotBlank()) {
          Text(
            text = tx.note.replace("\n", " "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        val subtitle = buildList {
          add(KhataFormatters.formatDateDisplay(tx.date))
          if (!accountLabel.isNullOrBlank()) add(accountLabel)
        }.joinToString(" · ")
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = KhataFormatters.formatMoney(
            amount = if (isIncome) tx.amount else -tx.amount,
            currencyCode = currencyCode,
            shortAmounts = shortAmounts,
            showSign = true,
          ),
          style = AmountRowStyle,
          color = tint,
        )
        Text(
          text = if (isIncome) "Income" else "Expense",
          style = MaterialTheme.typography.labelSmall,
          color = tint.copy(alpha = 0.78f),
        )
      }
    }
  }
}

@Composable
fun TransferRowCard(
  transfer: TransferEntity,
  fromCurrency: String,
  toCurrency: String,
  fromLabel: String,
  toLabel: String,
  shortAmounts: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val isCrossCurrency = fromCurrency != toCurrency

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, semantic.cardBorder),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier
      .fillMaxWidth()
      .testTag("tr_row_${transfer.uuid.take(8)}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(44.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(if (isCrossCurrency) semantic.amberContainer else semantic.transferContainer),
      ) {
        Icon(
          imageVector = Icons.Rounded.SwapHoriz,
          contentDescription = "Transfer",
          tint = if (isCrossCurrency) semantic.amber else semantic.transfer,
          modifier = Modifier.size(22.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = if (isCrossCurrency) "$fromCurrency → $toCurrency Remittance" else "Account Transfer",
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "$fromLabel → $toLabel",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val meta = buildList {
          add(KhataFormatters.formatDateDisplay(transfer.date))
          transfer.method?.let { add(it) }
          if (isCrossCurrency && transfer.rate > 0) add("1:${String.format(Locale.US, "%.2f", transfer.rate)}")
        }.joinToString(" · ")
        Text(
          text = meta,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(Modifier.width(8.dp))
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = KhataFormatters.formatMoney(transfer.fromAmount, fromCurrency, shortAmounts),
          style = AmountRowStyle,
          color = if (isCrossCurrency) semantic.amber else semantic.transfer,
        )
        if (isCrossCurrency) {
          Text(
            text = "→ ${KhataFormatters.formatMoney(transfer.toAmount, toCurrency, shortAmounts)}",
            style = MaterialTheme.typography.labelSmall,
            color = semantic.income,
          )
        } else if (transfer.fee > 0) {
          Text(
            text = "Fee ${KhataFormatters.formatMoney(transfer.fee, fromCurrency, false)}",
            style = MaterialTheme.typography.labelSmall,
            color = semantic.expense,
          )
        }
      }
    }
  }
}

@Composable
fun MonthlyBarChart(
  points: List<MonthlyPoint>,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val gridColor = MaterialTheme.colorScheme.outlineVariant
  val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

  if (points.isEmpty()) {
    Box(modifier = modifier.height(140.dp), contentAlignment = Alignment.Center) {
      Text(
        text = "No monthly data yet",
        style = MaterialTheme.typography.bodySmall,
        color = labelColor,
      )
    }
    return
  }

  val maxVal = max(1.0, points.maxOf { max(it.income, it.expense) })
  val anim by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = 600),
    label = "bar_anim",
  )

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(bottom = 10.dp),
    ) {
      LegendDot(color = semantic.income, label = stringResource(R.string.income_label))
      LegendDot(color = semantic.expense, label = stringResource(R.string.expense_label))
    }
    Canvas(
      modifier = Modifier
        .fillMaxWidth()
        .height(150.dp),
    ) {
      val chartHeight = size.height - 8.dp.toPx()
      val groupWidth = size.width / points.size
      val barWidth = (groupWidth * 0.28f).coerceAtMost(20.dp.toPx())
      val gap = 4.dp.toPx()

      // Horizontal baseline & mid guide
      drawLine(
        color = gridColor,
        start = Offset(0f, chartHeight),
        end = Offset(size.width, chartHeight),
        strokeWidth = 1.dp.toPx(),
      )
      drawLine(
        color = gridColor.copy(alpha = 0.55f),
        start = Offset(0f, chartHeight * 0.5f),
        end = Offset(size.width, chartHeight * 0.5f),
        strokeWidth = 1.dp.toPx(),
      )

      points.forEachIndexed { idx, pt ->
        val centerX = groupWidth * idx + groupWidth / 2f
        val incH = ((pt.income / maxVal).toFloat() * chartHeight * 0.9f * anim).coerceAtLeast(if (pt.income > 0) 4.dp.toPx() else 0f)
        val expH = ((pt.expense / maxVal).toFloat() * chartHeight * 0.9f * anim).coerceAtLeast(if (pt.expense > 0) 4.dp.toPx() else 0f)

        drawRoundRect(
          color = semantic.income,
          topLeft = Offset(centerX - barWidth - gap / 2f, chartHeight - incH),
          size = Size(barWidth, incH),
          cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )
        drawRoundRect(
          color = semantic.expense,
          topLeft = Offset(centerX + gap / 2f, chartHeight - expH),
          size = Size(barWidth, expH),
          cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
        )
      }
    }
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp),
    ) {
      points.forEach { pt ->
        Text(
          text = pt.label,
          style = MaterialTheme.typography.labelSmall,
          color = labelColor,
          modifier = Modifier.weight(1f),
          textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(color),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun CategoryDonutChart(
  items: List<CategoryTotal>,
  centerLabel: String,
  centerValue: String,
  modifier: Modifier = Modifier,
) {
  val anim by animateFloatAsState(
    targetValue = 1f,
    animationSpec = tween(durationMillis = 650),
    label = "donut_anim",
  )
  val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

  Box(
    contentAlignment = Alignment.Center,
    modifier = modifier.size(188.dp),
  ) {
    Canvas(modifier = Modifier.fillMaxSize().padding(12.dp)) {
      val strokeWidth = 22.dp.toPx()
      val style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
      if (items.isEmpty()) {
        drawArc(
          color = trackColor,
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          style = style,
        )
      } else {
        var startAngle = -90f
        items.take(8).forEachIndexed { idx, item ->
          val sweep = (item.percentage * 360f * anim).coerceAtLeast(1.5f)
          drawArc(
            color = ChartPalette[idx % ChartPalette.size],
            startAngle = startAngle,
            sweepAngle = (sweep - 1.5f).coerceAtLeast(0.5f),
            useCenter = false,
            style = style,
          )
          startAngle += sweep
        }
      }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = centerLabel,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = centerValue,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun FullScreenReceiptDialog(
  path: String,
  onDismiss: () -> Unit,
) {
  val bitmap = rememberFileBitmap(path) ?: run {
    onDismiss()
    return
  }
  var scale by remember { mutableFloatStateOf(1f) }
  var offsetX by remember { mutableFloatStateOf(0f) }
  var offsetY by remember { mutableFloatStateOf(0f) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.94f)),
    ) {
      Image(
        bitmap = bitmap,
        contentDescription = stringResource(R.string.receipt_photo),
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(16.dp)
          .pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ ->
              val nextScale = (scale * zoom).coerceIn(1f, 4f)
              scale = nextScale
              if (nextScale > 1f) {
                offsetX += pan.x
                offsetY += pan.y
              } else {
                offsetX = 0f
                offsetY = 0f
              }
            }
          }
          .graphicsLayer(
            scaleX = scale,
            scaleY = scale,
            translationX = offsetX,
            translationY = offsetY,
          ),
      )
      IconButton(
        onClick = onDismiss,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(16.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.16f)),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = stringResource(R.string.cd_close_dialog),
          tint = Color.White,
        )
      }
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, KhataThemeTokens.colors.cardBorder),
    shape = RoundedCornerShape(18.dp),
    modifier = modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 32.dp, horizontal = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainerHigh),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(28.dp),
        )
      }
      Spacer(Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
