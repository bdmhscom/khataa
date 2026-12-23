package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.data.model.AccountEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.UserProfile
import com.example.data.model.WalletEntity
import com.example.ui.DpsPlanSummary
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

data class PdfStatementConfig(
  val yearMonth: String, // "YYYY-MM" or "ALL"
  val walletUuid: String?, // null = all wallets
  val includeTransfers: Boolean = true,
  val includeCategorySummary: Boolean = true,
  val includeDpsSummary: Boolean = true,
)

data class PdfStatementData(
  val profile: UserProfile,
  val config: PdfStatementConfig,
  val wallets: List<WalletEntity>,
  val accounts: List<AccountEntity>,
  val transactions: List<TransactionEntity>,
  val transfers: List<TransferEntity>,
  val dpsSummaries: List<DpsPlanSummary>,
) {
  val periodLabel: String
    get() = PdfStatementGenerator.formatPeriodLabel(config.yearMonth)

  val suggestedFileName: String
    get() {
      val walletTag = config.walletUuid?.let { uid ->
        wallets.firstOrNull { it.uuid == uid }?.currencyCode
      } ?: "AllWallets"
      val periodTag = if (config.yearMonth == "ALL") "AllTime" else config.yearMonth
      return "Khata-Statement-$walletTag-$periodTag.pdf"
    }
}

private data class StatementRow(
  val date: String,
  val sortKey: String,
  val typeLabel: String,
  val categoryOrMethod: String,
  val accountLabel: String,
  val note: String,
  val amountText: String,
  val amountColor: Int,
  val currencyCode: String,
)

private data class WalletPeriodSummary(
  val wallet: WalletEntity,
  val openingBalance: Double,
  val income: Double,
  val expense: Double,
  val transfersIn: Double,
  val transfersOut: Double,
  val fees: Double,
  val closingBalance: Double,
  val activeDps: Double,
)

object PdfStatementGenerator {

  private const val PAGE_WIDTH = 595 // A4 width in pt
  private const val PAGE_HEIGHT = 842 // A4 height in pt
  private const val MARGIN_X = 36f
  private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2f
  private const val FOOTER_Y = PAGE_HEIGHT - 26f
  private const val MAX_Y = PAGE_HEIGHT - 44f

  // Print-safe Khata brand palette
  private val COLOR_PRIMARY = Color.rgb(11, 111, 85) // #0B6F55 Emerald
  private val COLOR_PRIMARY_SOFT = Color.rgb(232, 246, 241)
  private val COLOR_INCOME = Color.rgb(13, 122, 87)
  private val COLOR_EXPENSE = Color.rgb(185, 48, 60)
  private val COLOR_TRANSFER = Color.rgb(29, 92, 168)
  private val COLOR_AMBER = Color.rgb(176, 108, 12)
  private val COLOR_TEXT_DARK = Color.rgb(24, 30, 34)
  private val COLOR_TEXT_MUTED = Color.rgb(96, 109, 118)
  private val COLOR_BORDER = Color.rgb(218, 226, 230)
  private val COLOR_ROW_ALT = Color.rgb(247, 250, 250)
  private val COLOR_HEADER_BG = Color.rgb(237, 242, 244)

  private val fullMonths = listOf(
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December",
  )

  fun formatPeriodLabel(yearMonth: String): String {
    if (yearMonth == "ALL") return "All Time"
    val parts = yearMonth.split("-")
    if (parts.size != 2) return yearMonth
    val year = parts[0]
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val month = fullMonths.getOrNull(monthIdx) ?: parts[1]
    return "$month $year"
  }

  fun availableMonths(
    transactions: List<TransactionEntity>,
    transfers: List<TransferEntity>,
  ): List<String> {
    return (transactions.map { it.date.take(7) } + transfers.map { it.date.take(7) })
      .filter { it.length == 7 && it[4] == '-' }
      .distinct()
      .sortedDescending()
  }

  fun filterForReport(data: PdfStatementData): Pair<List<TransactionEntity>, List<TransferEntity>> {
    val ym = data.config.yearMonth
    val wUid = data.config.walletUuid
    val txs = data.transactions
      .filter { ym == "ALL" || it.date.startsWith(ym) }
      .filter { wUid == null || it.walletUuid == wUid }
    val trs = if (data.config.includeTransfers) {
      data.transfers
        .filter { ym == "ALL" || it.date.startsWith(ym) }
        .filter { wUid == null || it.fromWalletUuid == wUid || it.toWalletUuid == wUid }
    } else {
      emptyList()
    }
    return txs to trs
  }

  fun generatePdfBytes(data: PdfStatementData): ByteArray {
    val doc = PdfDocument()
    try {
      renderDocument(doc, data)
      val out = ByteArrayOutputStream()
      doc.writeTo(out)
      return out.toByteArray()
    } finally {
      doc.close()
    }
  }

  fun saveToUri(context: Context, uri: Uri, data: PdfStatementData): Int {
    val bytes = generatePdfBytes(data)
    context.contentResolver.openOutputStream(uri)?.use { stream ->
      stream.write(bytes)
      stream.flush()
    } ?: error("Unable to open destination file")
    return bytes.size
  }

  fun sharePdf(context: Context, data: PdfStatementData): File {
    val bytes = generatePdfBytes(data)
    val dir = File(context.cacheDir, "statements").apply { mkdirs() }
    // Clean older temp statements slightly to keep cache tidy
    dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(5)?.forEach { it.delete() }
    val file = File(dir, data.suggestedFileName)
    FileOutputStream(file).use { it.write(bytes) }

    val uri = FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, "Khata Statement - ${data.periodLabel}")
      putExtra(
        Intent.EXTRA_TEXT,
        "Attached is my Khata financial statement for ${data.periodLabel}.",
      )
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(shareIntent, "Share PDF Statement").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
    return file
  }

  fun printPdf(context: Context, data: PdfStatementData) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
      ?: error("Printing service unavailable")
    val jobName = "Khata Statement - ${data.periodLabel}"
    val adapter = object : PrintDocumentAdapter() {
      private var cachedBytes: ByteArray? = null

      override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
      ) {
        if (cancellationSignal?.isCanceled == true) {
          callback.onLayoutCancelled()
          return
        }
        val info = PrintDocumentInfo.Builder(data.suggestedFileName)
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
          .build()
        callback.onLayoutFinished(info, true)
      }

      override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
      ) {
        if (cancellationSignal?.isCanceled == true) {
          callback.onWriteCancelled()
          return
        }
        runCatching {
          val bytes = cachedBytes ?: generatePdfBytes(data).also { cachedBytes = it }
          FileOutputStream(destination.fileDescriptor).use { it.write(bytes) }
        }.onSuccess {
          callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        }.onFailure { err ->
          callback.onWriteFailed(err.message ?: "Failed to generate PDF")
        }
      }
    }
    val attrs = PrintAttributes.Builder()
      .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
      .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
      .build()
    printManager.print(jobName, adapter, attrs)
  }

  private fun renderDocument(doc: PdfDocument, data: PdfStatementData) {
    val walletMap = data.wallets.associateBy { it.uuid }
    val accountMap = data.accounts.associateBy { it.uuid }
    val targetWallets = data.config.walletUuid?.let { uid ->
      data.wallets.filter { it.uuid == uid }
    } ?: data.wallets

    val (periodTxs, periodTrs) = filterForReport(data)

    // Compute per-wallet period summary (opening balance prior to period start)
    val walletSummaries = targetWallets.map { w ->
      val ym = data.config.yearMonth
      val priorTxs = if (ym == "ALL") emptyList() else {
        data.transactions.filter { it.walletUuid == w.uuid && it.date.take(7) < ym }
      }
      val priorTrs = if (ym == "ALL") emptyList() else {
        data.transfers.filter { it.date.take(7) < ym }
      }
      val opening = w.openingBalance +
        priorTxs.filter { it.type == "income" }.sumOf { it.amount } -
        priorTxs.filter { it.type == "expense" }.sumOf { it.amount } +
        priorTrs.filter { it.toWalletUuid == w.uuid }.sumOf { it.toAmount } -
        priorTrs.filter { it.fromWalletUuid == w.uuid }.sumOf { it.fromAmount } -
        priorTrs.filter { it.fromWalletUuid == w.uuid }.sumOf { it.fee }

      val wTxs = data.transactions.filter {
        it.walletUuid == w.uuid && (ym == "ALL" || it.date.startsWith(ym))
      }
      val wTrs = data.transfers.filter { ym == "ALL" || it.date.startsWith(ym) }
      val inc = wTxs.filter { it.type == "income" }.sumOf { it.amount }
      val exp = wTxs.filter { it.type == "expense" }.sumOf { it.amount }
      val trIn = wTrs.filter { it.toWalletUuid == w.uuid }.sumOf { it.toAmount }
      val trOut = wTrs.filter { it.fromWalletUuid == w.uuid }.sumOf { it.fromAmount }
      val fees = wTrs.filter { it.fromWalletUuid == w.uuid }.sumOf { it.fee }
      val activeDps = data.dpsSummaries
        .filter { it.plan.walletUuid == w.uuid && !it.plan.closed }
        .sumOf { it.paidTotal }

      WalletPeriodSummary(
        wallet = w,
        openingBalance = opening,
        income = inc,
        expense = exp,
        transfersIn = trIn,
        transfersOut = trOut,
        fees = fees,
        closingBalance = opening + inc - exp + trIn - trOut - fees,
        activeDps = activeDps,
      )
    }

    // Build chronological rows
    val rows = buildStatementRows(periodTxs, periodTrs, walletMap, accountMap, data.config.walletUuid)

    // Paints
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      textSize = 18f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val headerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(225, 255, 255, 255)
      textSize = 9.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_PRIMARY
      textSize = 11f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_MUTED
      textSize = 7.8f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_DARK
      textSize = 10.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_DARK
      textSize = 8f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val bodyBoldPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_DARK
      textSize = 8f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_DARK
      textSize = 7.5f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_MUTED
      textSize = 7.5f
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 0.7f
      color = COLOR_BORDER
    }

    val generatedAt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US).format(Date())
    var pageNum = 1
    var page: PdfDocument.Page = doc.startPage(
      PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create(),
    )
    var canvas: Canvas = page.canvas

    // Branded emerald header band on first page
    fillPaint.color = COLOR_PRIMARY
    canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 86f, fillPaint)
    canvas.drawText("KHATA FINANCIAL STATEMENT", MARGIN_X, 34f, titlePaint)
    val walletDesc = data.config.walletUuid?.let { uid ->
      walletMap[uid]?.let { "${it.currencyCode} Wallet (${it.countryCode})" }
    } ?: "All Wallets (${targetWallets.joinToString(", ") { it.currencyCode }})"
    canvas.drawText("Period: ${data.periodLabel}   |   $walletDesc", MARGIN_X, 52f, headerSubPaint)
    val ownerLine = buildString {
      append(data.profile.name)
      if (data.profile.email.isNotBlank()) append("  •  ${data.profile.email}")
    }
    canvas.drawText(ownerLine, MARGIN_X, 68f, headerSubPaint)
    headerSubPaint.textAlign = Paint.Align.RIGHT
    canvas.drawText("Generated", PAGE_WIDTH - MARGIN_X, 42f, headerSubPaint)
    canvas.drawText(generatedAt, PAGE_WIDTH - MARGIN_X, 55f, headerSubPaint)
    headerSubPaint.textAlign = Paint.Align.LEFT
    var y = 104f

    fun startContinuationPage() {
      pageNum++
      page = doc.startPage(
        PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create(),
      )
      canvas = page.canvas
      fillPaint.color = COLOR_PRIMARY
      canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 6f, fillPaint)
      canvas.drawText("KHATA STATEMENT  •  ${data.periodLabel}", MARGIN_X, 26f, sectionPaint)
      canvas.drawLine(MARGIN_X, 33f, PAGE_WIDTH - MARGIN_X, 33f, strokePaint)
      y = 48f
    }

    fun finishCurrentPage() {
      canvas.drawLine(MARGIN_X, FOOTER_Y - 12f, PAGE_WIDTH - MARGIN_X, FOOTER_Y - 12f, strokePaint)
      canvas.drawText("Khata Offline Personal Ledger  •  $generatedAt", MARGIN_X, FOOTER_Y, footerPaint)
      footerPaint.textAlign = Paint.Align.RIGHT
      canvas.drawText("Page $pageNum", PAGE_WIDTH - MARGIN_X, FOOTER_Y, footerPaint)
      footerPaint.textAlign = Paint.Align.LEFT
      doc.finishPage(page)
    }

    fun ensureSpace(neededHeight: Float, repeatTableHeader: Boolean = false) {
      if (y + neededHeight > MAX_Y) {
        finishCurrentPage()
        startContinuationPage()
        if (repeatTableHeader) {
          y = drawLedgerTableHeader(canvas, y, fillPaint, strokePaint, tableHeaderPaint)
        }
      }
    }

    // 1. Executive Summary per Wallet
    canvas.drawText("ACCOUNT SUMMARY", MARGIN_X, y, sectionPaint)
    y += 10f

    walletSummaries.forEach { ws ->
      val curr = ws.wallet.currencyCode
      val cardHeight = 64f
      ensureSpace(cardHeight + 10f)
      val rect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + cardHeight)
      fillPaint.color = COLOR_PRIMARY_SOFT
      canvas.drawRoundRect(rect, 8f, 8f, fillPaint)
      canvas.drawRoundRect(rect, 8f, 8f, strokePaint)

      // Wallet badge title
      valuePaint.color = COLOR_PRIMARY
      valuePaint.textSize = 9.5f
      canvas.drawText("$curr Wallet (${ws.wallet.countryCode})", MARGIN_X + 12f, y + 16f, valuePaint)

      val availNote = if (data.profile.deductDpsFromBalance && ws.activeDps > 0.0) {
        "Cash: ${fmtMoney(ws.closingBalance, curr)}  |  DPS Locked: ${fmtMoney(ws.activeDps, curr)}  |  Available: ${fmtMoney(ws.closingBalance - ws.activeDps, curr)}"
      } else {
        "Net Flow: ${fmtMoney(ws.income - ws.expense + ws.transfersIn - ws.transfersOut - ws.fees, curr, showSign = true)}"
      }
      labelPaint.textAlign = Paint.Align.RIGHT
      canvas.drawText(availNote, PAGE_WIDTH - MARGIN_X - 12f, y + 16f, labelPaint)
      labelPaint.textAlign = Paint.Align.LEFT

      // 5 columns inside summary card
      val cols = listOf(
        Triple("Opening", fmtMoney(ws.openingBalance, curr), COLOR_TEXT_DARK),
        Triple("Income", fmtMoney(ws.income, curr, showSign = ws.income > 0), COLOR_INCOME),
        Triple("Expense", fmtMoney(-ws.expense, curr), COLOR_EXPENSE),
        Triple(
          "Transfers Net",
          fmtMoney(ws.transfersIn - ws.transfersOut - ws.fees, curr, showSign = true),
          COLOR_TRANSFER,
        ),
        Triple("Closing", fmtMoney(ws.closingBalance, curr), COLOR_PRIMARY),
      )
      val colW = (CONTENT_WIDTH - 24f) / cols.size
      cols.forEachIndexed { idx, (lbl, amtText, colColor) ->
        val cx = MARGIN_X + 12f + idx * colW
        canvas.drawText(lbl, cx, y + 34f, labelPaint)
        valuePaint.color = colColor
        valuePaint.textSize = 9.2f
        val clipped = TextUtils.ellipsize(amtText, TextPaint(valuePaint), colW - 4f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(clipped, cx, y + 49f, valuePaint)
      }
      valuePaint.color = COLOR_TEXT_DARK
      valuePaint.textSize = 10.5f
      y += cardHeight + 10f
    }

    // 2. Category Breakdown (optional)
    if (data.config.includeCategorySummary) {
      val expensesByCurr = periodTxs
        .filter { it.type == "expense" }
        .groupBy { walletMap[it.walletUuid]?.currencyCode ?: "BDT" }

      if (expensesByCurr.isNotEmpty()) {
        y += 6f
        ensureSpace(48f)
        canvas.drawText("EXPENSE BREAKDOWN BY CATEGORY", MARGIN_X, y, sectionPaint)
        y += 10f

        expensesByCurr.forEach { (curr, txList) ->
          val total = txList.sumOf { it.amount }.coerceAtLeast(0.01)
          val topCats = txList
            .groupBy { it.category.ifBlank { "Other" } }
            .map { (cat, list) -> Triple(cat, list.sumOf { it.amount }, list.size) }
            .sortedByDescending { it.second }
            .take(8)

          ensureSpace(22f + topCats.size * 15f)
          if (expensesByCurr.size > 1) {
            bodyBoldPaint.color = COLOR_PRIMARY
            canvas.drawText("$curr Expenses (${fmtMoney(total, curr)})", MARGIN_X, y + 8f, bodyBoldPaint)
            bodyBoldPaint.color = COLOR_TEXT_DARK
            y += 14f
          }

          val barStartX = MARGIN_X + 120f
          val barMaxW = 240f
          topCats.forEach { (cat, amt, cnt) ->
            val pct = (amt / total).toFloat().coerceIn(0f, 1f)
            canvas.drawText("$cat ($cnt)", MARGIN_X + 4f, y + 9f, bodyPaint)
            // Track
            fillPaint.color = COLOR_HEADER_BG
            canvas.drawRoundRect(RectF(barStartX, y + 2f, barStartX + barMaxW, y + 10f), 3f, 3f, fillPaint)
            // Bar fill
            fillPaint.color = COLOR_PRIMARY
            val barW = (barMaxW * pct).coerceAtLeast(3f)
            canvas.drawRoundRect(RectF(barStartX, y + 2f, barStartX + barW, y + 10f), 3f, 3f, fillPaint)
            // Value + %
            bodyPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(
              "${fmtMoney(amt, curr)}  (${String.format(Locale.US, "%.1f", pct * 100f)}%)",
              PAGE_WIDTH - MARGIN_X - 4f,
              y + 9f,
              bodyPaint,
            )
            bodyPaint.textAlign = Paint.Align.LEFT
            y += 15f
          }
          y += 6f
        }
      }
    }

    // 3. Active DPS / Committee Summary (optional)
    if (data.config.includeDpsSummary) {
      val relevantDps = data.dpsSummaries.filter {
        data.config.walletUuid == null || it.plan.walletUuid == data.config.walletUuid
      }
      if (relevantDps.isNotEmpty()) {
        y += 4f
        ensureSpace(28f + relevantDps.size * 18f)
        canvas.drawText("DPS & COMMITTEE PLANS", MARGIN_X, y, sectionPaint)
        y += 10f

        relevantDps.forEach { dps ->
          val rowRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 18f)
          fillPaint.color = COLOR_ROW_ALT
          canvas.drawRect(rowRect, fillPaint)
          canvas.drawRect(rowRect, strokePaint)
          val status = if (dps.plan.closed) "Closed" else "Active"
          val nameTxt = TextUtils.ellipsize(
            "${dps.plan.name} [$status]",
            bodyBoldPaint,
            210f,
            TextUtils.TruncateAt.END,
          ).toString()
          canvas.drawText(nameTxt, MARGIN_X + 6f, y + 12f, bodyBoldPaint)
          canvas.drawText(
            "${dps.installments.size}/${dps.plan.months} mo · ${fmtMoney(dps.plan.monthlyAmount, dps.currencyCode)}/mo",
            MARGIN_X + 225f,
            y + 12f,
            bodyPaint,
          )
          bodyBoldPaint.textAlign = Paint.Align.RIGHT
          bodyBoldPaint.color = COLOR_INCOME
          canvas.drawText(
            "${fmtMoney(dps.paidTotal, dps.currencyCode)} / ${fmtMoney(dps.targetTotal, dps.currencyCode)}",
            PAGE_WIDTH - MARGIN_X - 6f,
            y + 12f,
            bodyBoldPaint,
          )
          bodyBoldPaint.textAlign = Paint.Align.LEFT
          bodyBoldPaint.color = COLOR_TEXT_DARK
          y += 18f
        }
        y += 10f
      }
    }

    // 4. Itemized Ledger Table
    y += 4f
    ensureSpace(46f)
    canvas.drawText("LEDGER & TRANSACTIONS (${rows.size} RECORDS)", MARGIN_X, y, sectionPaint)
    y += 10f

    if (rows.isEmpty()) {
      val emptyRect = RectF(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + 36f)
      fillPaint.color = COLOR_ROW_ALT
      canvas.drawRoundRect(emptyRect, 6f, 6f, fillPaint)
      canvas.drawRoundRect(emptyRect, 6f, 6f, strokePaint)
      bodyPaint.color = COLOR_TEXT_MUTED
      canvas.drawText("No transactions or transfers recorded for this period.", MARGIN_X + 12f, y + 21f, bodyPaint)
      bodyPaint.color = COLOR_TEXT_DARK
      y += 42f
    } else {
      y = drawLedgerTableHeader(canvas, y, fillPaint, strokePaint, tableHeaderPaint)

      rows.forEachIndexed { idx, row ->
        val rowHeight = 20f
        ensureSpace(rowHeight, repeatTableHeader = true)

        if (idx % 2 == 1) {
          fillPaint.color = COLOR_ROW_ALT
          canvas.drawRect(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y + rowHeight, fillPaint)
        }
        canvas.drawLine(MARGIN_X, y + rowHeight, PAGE_WIDTH - MARGIN_X, y + rowHeight, strokePaint)

        val baseline = y + 13f
        // Column positions inside 523pt content width
        canvas.drawText(row.date, MARGIN_X + 4f, baseline, bodyPaint)
        val typeColor = row.amountColor
        bodyBoldPaint.color = typeColor
        canvas.drawText(row.typeLabel, MARGIN_X + 62f, baseline, bodyBoldPaint)
        bodyBoldPaint.color = COLOR_TEXT_DARK

        val catClip = TextUtils.ellipsize(row.categoryOrMethod, bodyPaint, 78f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(catClip, MARGIN_X + 106f, baseline, bodyPaint)

        val accClip = TextUtils.ellipsize(row.accountLabel, bodyPaint, 70f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(accClip, MARGIN_X + 188f, baseline, bodyPaint)

        val noteClip = TextUtils.ellipsize(row.note.replace("\n", " ").trim(), bodyPaint, 162f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(noteClip, MARGIN_X + 262f, baseline, bodyPaint)

        bodyBoldPaint.textAlign = Paint.Align.RIGHT
        bodyBoldPaint.color = row.amountColor
        val amtClip = TextUtils.ellipsize(row.amountText, bodyBoldPaint, 90f, TextUtils.TruncateAt.END).toString()
        canvas.drawText(amtClip, PAGE_WIDTH - MARGIN_X - 4f, baseline, bodyBoldPaint)
        bodyBoldPaint.textAlign = Paint.Align.LEFT
        bodyBoldPaint.color = COLOR_TEXT_DARK

        y += rowHeight
      }
    }

    finishCurrentPage()
  }

  private fun drawLedgerTableHeader(
    canvas: Canvas,
    startY: Float,
    fillPaint: Paint,
    strokePaint: Paint,
    headerPaint: Paint,
  ): Float {
    val h = 19f
    fillPaint.color = COLOR_HEADER_BG
    canvas.drawRect(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + h, fillPaint)
    canvas.drawRect(MARGIN_X, startY, PAGE_WIDTH - MARGIN_X, startY + h, strokePaint)
    val base = startY + 12.5f
    canvas.drawText("DATE", MARGIN_X + 4f, base, headerPaint)
    canvas.drawText("TYPE", MARGIN_X + 62f, base, headerPaint)
    canvas.drawText("CATEGORY", MARGIN_X + 106f, base, headerPaint)
    canvas.drawText("ACCOUNT", MARGIN_X + 188f, base, headerPaint)
    canvas.drawText("NOTE / DETAILS", MARGIN_X + 262f, base, headerPaint)
    headerPaint.textAlign = Paint.Align.RIGHT
    canvas.drawText("AMOUNT", PAGE_WIDTH - MARGIN_X - 4f, base, headerPaint)
    headerPaint.textAlign = Paint.Align.LEFT
    return startY + h
  }

  private fun buildStatementRows(
    transactions: List<TransactionEntity>,
    transfers: List<TransferEntity>,
    walletMap: Map<String, WalletEntity>,
    accountMap: Map<String, AccountEntity>,
    selectedWalletUuid: String?,
  ): List<StatementRow> {
    val txRows = transactions.map { tx ->
      val curr = walletMap[tx.walletUuid]?.currencyCode ?: "BDT"
      val isInc = tx.type == "income"
      val acc = tx.accountUuid?.let { accountMap[it]?.bankName } ?: "$curr Cash"
      StatementRow(
        date = tx.date.take(10),
        sortKey = "${tx.date}_${tx.createdAt}",
        typeLabel = if (isInc) "INC" else "EXP",
        categoryOrMethod = tx.category.ifBlank { "Other" },
        accountLabel = acc,
        note = tx.note,
        amountText = fmtMoney(if (isInc) tx.amount else -tx.amount, curr, showSign = true),
        amountColor = if (isInc) COLOR_INCOME else COLOR_EXPENSE,
        currencyCode = curr,
      )
    }

    val trRows = transfers.map { tr ->
      val fromCurr = walletMap[tr.fromWalletUuid]?.currencyCode ?: "SAR"
      val toCurr = walletMap[tr.toWalletUuid]?.currencyCode ?: "BDT"
      val fromAcc = tr.fromAccountUuid?.let { accountMap[it]?.bankName } ?: "$fromCurr Cash"
      val toAcc = tr.toAccountUuid?.let { accountMap[it]?.bankName } ?: "$toCurr Cash"
      val isCross = fromCurr != toCurr
      val amountDisplay = when {
        selectedWalletUuid == tr.toWalletUuid && selectedWalletUuid != tr.fromWalletUuid ->
          fmtMoney(tr.toAmount, toCurr, showSign = true)
        selectedWalletUuid == tr.fromWalletUuid && selectedWalletUuid != tr.toWalletUuid ->
          fmtMoney(-tr.fromAmount, fromCurr, showSign = true)
        else -> "$fromCurr ${fmtNum(tr.fromAmount)}"
      }
      val details = buildString {
        append("$fromAcc -> $toAcc")
        if (isCross) append(" (${fmtMoney(tr.toAmount, toCurr)})")
        if (tr.fee > 0) append(" | Fee ${fmtMoney(tr.fee, fromCurr)}")
        if (!tr.note.isNullOrBlank()) append(" | ${tr.note}")
      }
      StatementRow(
        date = tr.date.take(10),
        sortKey = "${tr.date}_0000_${tr.uuid}",
        typeLabel = if (isCross) "REMIT" else "XFER",
        categoryOrMethod = tr.method ?: "Transfer",
        accountLabel = fromAcc,
        note = details,
        amountText = amountDisplay,
        amountColor = if (isCross) COLOR_AMBER else COLOR_TRANSFER,
        currencyCode = fromCurr,
      )
    }

    return (txRows + trRows).sortedByDescending { it.sortKey }
  }

  private fun fmtNum(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
      minimumFractionDigits = if (abs(amount) % 1.0 == 0.0) 0 else 2
      maximumFractionDigits = 2
    }
    return nf.format(abs(amount))
  }

  private fun fmtMoney(amount: Double, currencyCode: String, showSign: Boolean = false): String {
    val prefix = when {
      amount < 0 -> "-"
      showSign && amount > 0 -> "+"
      else -> ""
    }
    return "$prefix$currencyCode ${fmtNum(amount)}"
  }
}
