package com.example.util

import com.example.data.model.AccountEntity
import com.example.data.model.WalletEntity
import java.util.Locale

data class ParsedSmsResult(
  val rawText: String,
  val type: String, // "income" or "expense"
  val isTransferHint: Boolean,
  val amount: Double?,
  val currencyCode: String, // "SAR" or "BDT"
  val matchedWalletUuid: String?,
  val matchedAccountUuid: String?,
  val category: String,
  val merchantOrParty: String?,
  val date: String, // YYYY-MM-DD
  val reference: String?,
  val fee: Double,
  val confidenceLabel: String, // "High", "Medium", "Low"
  val detectedBankFormat: String,
)

object BankSmsParser {
  private val monthMap = mapOf(
    "jan" to "01", "feb" to "02", "mar" to "03", "apr" to "04",
    "may" to "05", "jun" to "06", "jul" to "07", "aug" to "08",
    "sep" to "09", "oct" to "10", "nov" to "11", "dec" to "12",
  )

  fun parse(
    rawInput: String,
    wallets: List<WalletEntity>,
    accounts: List<AccountEntity>,
    defaultWalletUuid: String?,
    incomeCategories: List<String>,
    expenseCategories: List<String>,
  ): ParsedSmsResult {
    val text = rawInput.trim()
    val lower = text.lowercase(Locale.US)

    // 1. Detect bank/SMS style
    val bankFormat = when {
      "tk." in lower || "bdt" in lower || "৳" in text || "a/c:" in lower || "bkash" in lower || "nagad" in lower || "city bank" in lower || "ibbl" in lower || "ucb" in lower -> "Bangladesh Bank"
      "حوالة واردة راتب" in text || "حوالة داخلية" in text || "شراء نقاط بيع" in text || "شراء إنترنت" in text || "مدى" in text -> "Saudi Bank (Arabic)"
      "pos purchase" in lower || "online purchase" in lower || "mada" in lower || "apple pay" in lower || "riyad" in lower || "alrajhi" in lower || "barq" in lower || "urpay" in lower -> "Saudi Bank (English)"
      else -> "Generic Bank SMS"
    }

    // 2. Detect currency
    val currencyCode = when {
      "sar" in lower || "ر.س" in text || "ريال" in text || "مدى" in text || "حوالة" in text || "شراء" in text -> "SAR"
      "tk." in lower || Regex("""\btk\b""").containsMatchIn(lower) || "bdt" in lower || "৳" in text || "taka" in lower || "bkash" in lower || "nagad" in lower -> "BDT"
      else -> wallets.firstOrNull { it.uuid == defaultWalletUuid }?.currencyCode ?: "SAR"
    }

    // 3. Detect transaction type (income vs expense vs transfer hint)
    val isSalary = "راتب" in text || "salary" in lower
    val isIncoming = isSalary ||
      "حوالة واردة" in text ||
      ("حوالة داخلية" in text && "من:" in text) ||
      "deposit" in lower ||
      "credited" in lower ||
      "received" in lower ||
      "cash in" in lower ||
      "refund" in lower ||
      "incoming" in lower ||
      "reversal" in lower
    val isOutgoingTransfer = ("حوالة داخلية" in text && "لـ" in text) ||
      "outgoing transfer" in lower ||
      "transfer to" in lower ||
      "remittance" in lower
    val isExpense = !isIncoming && (
      "شراء" in text ||
        "purchase" in lower ||
        "debit" in lower ||
        "debited" in lower ||
        "withdraw" in lower ||
        "payment" in lower ||
        "paid" in lower ||
        "cash out" in lower ||
        "send money" in lower ||
        "fee" in lower ||
        isOutgoingTransfer
      )
    val type = if (isIncoming && !isExpense) "income" else "expense"

    // 4. Extract primary amount (handles USD 25.00 (SAR 93.87), Amount: SAR 64.00, 26.53SAR, Tk. 1,160 Deposit, SAR 500 glued to date)
    val amount = extractAmount(text, currencyCode)

    // 5. Extract fee if mentioned
    val fee = extractFee(text)

    // 6. Extract date
    val date = extractDate(text) ?: KhataFormatters.todayIso()

    // 7. Extract merchant / sender / recipient
    val merchant = extractMerchantOrParty(text)

    // 8. Extract reference number if present
    val reference = Regex("""(?:REF|ID#?|Ref\.?\s*No\.?|TrxID)[:\s#]*([A-Za-z0-9]{6,})""", RegexOption.IGNORE_CASE)
      .find(text)
      ?.groupValues
      ?.getOrNull(1)

    // 9. Match wallet & bank account
    val matchedWallet = wallets.firstOrNull { it.currencyCode.equals(currencyCode, ignoreCase = true) }
      ?: wallets.firstOrNull { it.uuid == defaultWalletUuid }
    val matchedAccount = matchAccount(text, accounts, matchedWallet?.uuid)

    // 10. Smart category suggestion
    val category = suggestCategory(
      text = text,
      merchant = merchant,
      type = type,
      isSalary = isSalary,
      incomeCategories = incomeCategories,
      expenseCategories = expenseCategories,
    )

    val confidenceLabel = when {
      amount != null && amount > 0 && bankFormat != "Generic Bank SMS" -> "High"
      amount != null && amount > 0 -> "Medium"
      else -> "Low"
    }

    return ParsedSmsResult(
      rawText = text,
      type = type,
      isTransferHint = isOutgoingTransfer,
      amount = amount,
      currencyCode = currencyCode,
      matchedWalletUuid = matchedWallet?.uuid,
      matchedAccountUuid = matchedAccount?.uuid,
      category = category,
      merchantOrParty = merchant,
      date = date,
      reference = reference,
      fee = fee,
      confidenceLabel = confidenceLabel,
      detectedBankFormat = bankFormat,
    )
  }

  private fun extractAmount(text: String, currencyCode: String): Double? {
    // Priority 1: Parenthesized converted SAR amount e.g. "(SAR 93.87)"
    Regex("""\(\s*SAR\s*([\d,]+(?:\.\d{1,2})?)\s*\)""", RegexOption.IGNORE_CASE)
      .find(text)?.groupValues?.getOrNull(1)?.toCleanDouble()?.let { return it }

    // Priority 2: Explicit labeled amount "مبلغ: 2,000.00 SAR" or "مبلغ:SAR 363.34" or "Amount: SAR 64.00"
    val labeledPatterns = listOf(
      Regex("""(?:مبلغ|Amount|Amt)[:\s]*(?:SAR|BDT|Tk\.?|৳)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
      Regex("""(?:SAR|BDT|Tk\.?|৳)\s*([\d,]+(?:\.\d{1,2})?)(?=\s*(?:Deposit|Debit|Credit|Paid|في|من|لـ|لدى|رصيد|Card|Account|At|On|$|\n))""", RegexOption.IGNORE_CASE),
      Regex("""(?:SAR|BDT|Tk\.?|৳)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
      Regex("""([\d,]+(?:\.\d{1,2})?)\s*(?:SAR|BDT|Tk\.?|৳)""", RegexOption.IGNORE_CASE),
    )

    for (regex in labeledPatterns) {
      val match = regex.find(text)
      if (match != null) {
        val rawNum = match.groupValues[1]
        // Handle glued SMS like "SAR 5001-11-26" -> detect if followed immediately by "-MM-YY"
        val endIdx = match.range.last + 1
        val after = if (endIdx < text.length) text.substring(endIdx) else ""
        if (Regex("""^-\d{1,2}-\d{2,4}""").containsMatchIn(after) && rawNum.length >= 4 && !rawNum.contains(".") && !rawNum.contains(",")) {
          val trimmed = rawNum.dropLast(1).toCleanDouble()
          if (trimmed != null && trimmed > 0) return trimmed
        }
        val num = rawNum.toCleanDouble()
        if (num != null && num > 0) return num
      }
    }

    // Fallback: any standalone decimal number near top (avoiding years/balances)
    if (currencyCode == "BDT" || currencyCode == "SAR") {
      Regex("""(?<![*\d])(\d{1,3}(?:,\d{3})*(?:\.\d{2})|\d+\.\d{1,2})(?!\d)""")
        .find(text)?.groupValues?.getOrNull(1)?.toCleanDouble()?.let { return it }
    }
    return null
  }

  private fun extractFee(text: String): Double {
    val m = Regex("""(?:Fee|رسوم)[:\s]*(?:SAR|BDT|Tk\.?)?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
      .find(text)
    return m?.groupValues?.getOrNull(1)?.toCleanDouble() ?: 0.0
  }

  private fun extractDate(text: String): String? {
    // 1. YYYY-MM-DD
    Regex("""(20\d{2})-(\d{1,2})-(\d{1,2})""").find(text)?.let { m ->
      val y = m.groupValues[1]
      val mo = m.groupValues[2].padStart(2, '0')
      val d = m.groupValues[3].padStart(2, '0')
      return "$y-$mo-$d"
    }
    // 2. DD-MMM-YYYY (e.g. 10-Nov-2026)
    Regex("""(\d{1,2})-([A-Za-z]{3})-(20\d{2})""").find(text)?.let { m ->
      val d = m.groupValues[1].padStart(2, '0')
      val mo = monthMap[m.groupValues[2].lowercase(Locale.US)] ?: return@let
      val y = m.groupValues[3]
      return "$y-$mo-$d"
    }
    // 3. DD/MM/YY or DD-MM-YY (e.g. 09/11/26 or 7-12-26)
    Regex("""(\d{1,2})[/-](\d{1,2})[/-](\d{2,4})""").find(text)?.let { m ->
      val d = m.groupValues[1].padStart(2, '0')
      val mo = m.groupValues[2].padStart(2, '0')
      val yRaw = m.groupValues[3]
      val y = if (yRaw.length == 2) "20$yRaw" else yRaw
      val moInt = mo.toIntOrNull() ?: 0
      val dInt = d.toIntOrNull() ?: 0
      if (moInt in 1..12 && dInt in 1..31) return "$y-$mo-$d"
    }
    return null
  }

  private fun extractMerchantOrParty(text: String): String? {
    val patterns = listOf(
      Regex("""At:\s*(.+?)(?=\s*(?:Account|Country|On:|on\s+\d|$|\n))""", RegexOption.IGNORE_CASE),
      Regex("""لدى:\s*([^\n]+?)(?=\s*(?:في:|بتاريخ|$))"""),
      Regex("""من:\s*([^\n،]+?)(?=\s*(?:مبلغ|،|\*|$))"""),
      Regex("""لـ\s*([^\n*]+?)(?=\s*(?:\*|SAR|مبلغ|$))"""),
      Regex("""\d{6}\*([A-Za-z][A-Za-z0-9 &'.-]{2,26})(?=\s*20\d{2})"""),
      Regex("""SAR\s*([A-Za-z][A-Za-z0-9 &'.-]{2,26})(?=\s*20\d{2})""", RegexOption.IGNORE_CASE),
    )
    for (p in patterns) {
      val candidate = p.find(text)?.groupValues?.getOrNull(1)?.trim()
      if (!candidate.isNullOrBlank() && candidate.length >= 2) {
        return candidate.take(40)
      }
    }
    return null
  }

  private fun matchAccount(text: String, accounts: List<AccountEntity>, walletUuid: String?): AccountEntity? {
    val candidates = if (walletUuid != null) accounts.filter { it.walletUuid == walletUuid } else accounts
    val lower = text.lowercase(Locale.US)
    // Try matching last 4 digits of account number
    for (acc in candidates) {
      val digits = acc.accountNo.filter { it.isDigit() }
      if (digits.length >= 4 && text.contains(digits.takeLast(4))) return acc
      if (digits.length >= 4 && text.contains(digits.take(4))) return acc
    }
    // Try bank name keyword
    for (acc in candidates) {
      val bankWords = acc.bankName.lowercase(Locale.US).split(" ").filter { it.length >= 3 }
      if (bankWords.any { it in lower && it != "bank" && it != "the" }) return acc
    }
    return null
  }

  private fun suggestCategory(
    text: String,
    merchant: String?,
    type: String,
    isSalary: Boolean,
    incomeCategories: List<String>,
    expenseCategories: List<String>,
  ): String {
    val combined = "${text.lowercase(Locale.US)} ${(merchant ?: "").lowercase(Locale.US)}"
    if (type == "income") {
      return when {
        isSalary || "salary" in combined || "راتب" in text -> pick(incomeCategories, "Salary")
        "كميت" in text || "komate" in combined || "mobile" in combined || "all bill" in combined ->
          incomeCategories.firstOrNull { "mobile" in it.lowercase(Locale.US) } ?: pick(incomeCategories, "Salary")
        "freelance" in combined -> pick(incomeCategories, "Freelance")
        "interest" in combined || "profit" in combined -> pick(incomeCategories, "Interest")
        else -> pick(incomeCategories, "Other")
      }
    }

    return when {
      anyIn(combined, "keemart", "lulu", "day n day", "panda", "othaim", "keeta", "hunger", "jahez", "restaurant", "cafe", "coffee", "food", "grocery", "super", "khabus", "bakala", "আলু", "ডাল", "চাল") ->
        pick(expenseCategories, "Food")
      anyIn(combined, "clinic", "medical", "hospital", "pharmacy", "mumtaz", "momtaz", "nahdi", "dawa", "doctor") ->
        pick(expenseCategories, "Health")
      anyIn(combined, "metro", "uber", "careem", "fuel", "petrol", "sasco", "aldrees", "taxi", "bus", "train") ->
        pick(expenseCategories, "Transport")
      anyIn(combined, "cigarette", "smoke", "tobacco") ->
        expenseCategories.firstOrNull { "cigarette" in it.lowercase(Locale.US) } ?: pick(expenseCategories, "Other")
      anyIn(combined, "google play", "netflix", "spotify", "youtube", "cinema", "game") ->
        pick(expenseCategories, "Fun")
      anyIn(combined, "stc", "mobily", "zain", "electric", "water", "internet", "bill") ->
        pick(expenseCategories, "Bills")
      anyIn(combined, "tamara", "tabby", "amazon", "noon", "shein", "jarir", "extra", "ikea", "shopping", "mall") ->
        pick(expenseCategories, "Shopping")
      else -> pick(expenseCategories, "Other")
    }
  }

  private fun anyIn(text: String, vararg keywords: String): Boolean =
    keywords.any { it in text }

  private fun pick(list: List<String>, target: String): String =
    list.firstOrNull { it.equals(target, ignoreCase = true) } ?: target

  private fun String.toCleanDouble(): Double? =
    this.replace(",", "").trim().toDoubleOrNull()
}
