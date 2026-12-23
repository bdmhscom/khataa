package com.example.data.backup

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.data.db.KhataDao
import com.example.data.model.AccountEntity
import com.example.data.model.CategoryEntity
import com.example.data.model.ContactEntity
import com.example.data.model.DpsInstallmentEntity
import com.example.data.model.DpsPlanEntity
import com.example.data.model.KvMetaEntity
import com.example.data.model.RecurringEntity
import com.example.data.model.TransactionEntity
import com.example.data.model.TransferEntity
import com.example.data.model.WalletEntity
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class KhataBackupManager(
  private val context: Context,
  private val dao: KhataDao,
) {
  companion object {
    const val ASSET_BACKUP_NAME = "khata_backup.json"
    const val KEY_PROFILE = "profile"
    const val KEY_USER_NAME = "user_name"
    const val KEY_OFFLINE_NAME = "offline_name"
    const val KEY_CURRENT_WALLET = "current_wallet"
    const val KEY_OFF_RECURRING = "off_recurring"
    const val KEY_OFF_RECURRING_SEQ = "off_recurring_seq"
    const val KEY_AVATAR_PATH = "avatar_path"
    const val KEY_BACKUP_MADE_AT = "backup_made_at"
    const val KEY_SHORT_AMOUNTS = "short_amounts"
    const val KEY_DEDUCT_DPS = "deduct_dps_from_balance"
  }

  private val mediaDir: File
    get() = File(context.filesDir, "khata_media").apply { if (!exists()) mkdirs() }

  suspend fun seedFromBundledAssetIfEmpty(): Boolean = withContext(Dispatchers.IO) {
    if (dao.walletCount() > 0) return@withContext false
    restoreFromBundledAsset()
    true
  }

  suspend fun restoreFromBundledAsset(): ImportResult = withContext(Dispatchers.IO) {
    val jsonText = context.assets.open(ASSET_BACKUP_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
    importBackupJson(jsonText)
  }

  suspend fun importFromUri(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
    val jsonText = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
      ?: error("Could not open selected backup file")
    importBackupJson(jsonText)
  }

  suspend fun saveReceiptPhotoFromUri(txUuid: String, uri: Uri): String = withContext(Dispatchers.IO) {
    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
      ?: error("Could not read selected image")
    val file = File(mediaDir, "receipt_$txUuid.jpg")
    file.writeBytes(bytes)
    file.absolutePath
  }

  suspend fun exportToUri(uri: Uri): Int = withContext(Dispatchers.IO) {
    val json = buildExportJson()
    context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
      it.write(json)
    } ?: error("Could not write backup file")
    json.length
  }

  private suspend fun importBackupJson(jsonText: String): ImportResult {
    val root = JSONObject(jsonText)
    val kind = root.optString("kind", "")
    if (kind.isNotEmpty() && kind != "khata-offline-backup") {
      throw IllegalArgumentException("Unsupported backup format: $kind")
    }

    // Reset local media cache cleanly before decoding backup images
    mediaDir.listFiles()?.forEach { it.delete() }

    val receiptPaths = mutableMapOf<String, String>()
    val photosObj = root.optJSONObject("photos")
    if (photosObj != null) {
      val keys = photosObj.keys()
      while (keys.hasNext()) {
        val txUuid = keys.next()
        val entry = photosObj.optJSONObject(txUuid) ?: continue
        val ext = entry.optString("ext", "jpg").ifBlank { "jpg" }
        val base64 = entry.optString("data", "")
        if (base64.isNotBlank()) {
          val bytes = Base64.decode(base64, Base64.DEFAULT)
          val file = File(mediaDir, "receipt_${txUuid}.$ext")
          file.writeBytes(bytes)
          receiptPaths[txUuid] = file.absolutePath
        }
      }
    }

    var avatarPath: String? = null
    val avatarBase64 = root.optString("avatar", "")
    if (avatarBase64.isNotBlank() && avatarBase64 != "null") {
      runCatching {
        val cleanBase64 = avatarBase64.substringAfter("base64,", avatarBase64)
        val bytes = Base64.decode(cleanBase64, Base64.DEFAULT)
        val file = File(mediaDir, "avatar.jpg")
        file.writeBytes(bytes)
        avatarPath = file.absolutePath
      }
    }

    val wallets = mutableListOf<WalletEntity>()
    val accounts = mutableListOf<AccountEntity>()
    val categories = mutableListOf<CategoryEntity>()
    val contacts = mutableListOf<ContactEntity>()
    val transactions = mutableListOf<TransactionEntity>()
    val transfers = mutableListOf<TransferEntity>()
    val dpsPlans = mutableListOf<DpsPlanEntity>()
    val dpsInstallments = mutableListOf<DpsInstallmentEntity>()

    val records = root.optJSONArray("records") ?: JSONArray()
    for (i in 0 until records.length()) {
      val rec = records.optJSONObject(i) ?: continue
      val entity = rec.optString("entity")
      val d = rec.optJSONObject("data") ?: continue
      when (entity) {
        "wallet" -> wallets.add(
          WalletEntity(
            uuid = d.getString("uuid"),
            currencyCode = d.optString("currency_code", "BDT"),
            openingBalance = d.optDoubleCompat("opening_balance"),
            countryCode = d.optString("country_code", "BD"),
            countryRole = d.optString("country_role", "home"),
            closed = d.optBoolean("closed", false),
          ),
        )
        "account" -> accounts.add(
          AccountEntity(
            uuid = d.getString("uuid"),
            walletUuid = d.optString("wallet_uuid"),
            name = d.optString("name"),
            bankName = d.optString("bank_name"),
            accountNo = d.optString("account_no"),
            openingBalance = d.optDoubleCompat("opening_balance"),
            isActive = d.optBoolean("is_active", true),
          ),
        )
        "category" -> categories.add(
          CategoryEntity(
            uuid = d.getString("uuid"),
            type = d.optString("type", "expense"),
            name = d.optString("name"),
            icon = d.optString("icon", "tag"),
          ),
        )
        "contact" -> contacts.add(
          ContactEntity(
            uuid = d.getString("uuid"),
            name = d.optString("name"),
            company = d.optNullableString("company"),
            phone = d.optNullableString("phone"),
            email = d.optNullableString("email"),
            address = d.optNullableString("address"),
            note = d.optNullableString("note"),
            hasPhoto = d.optBoolean("has_photo", false),
          ),
        )
        "transaction" -> {
          val txUuid = d.getString("uuid")
          val path = receiptPaths[txUuid]
          transactions.add(
            TransactionEntity(
              uuid = txUuid,
              walletUuid = d.optString("wallet_uuid"),
              accountUuid = d.optNullableString("account_uuid"),
              type = d.optString("type", "expense"),
              amount = d.optDoubleCompat("amount"),
              category = d.optString("category", "Other"),
              note = d.optString("note", ""),
              date = d.optString("date", ""),
              hasReceipt = d.optBoolean("has_receipt", false) || path != null,
              receiptPath = path,
              createdAt = d.optString("created_at", d.optString("date", "")),
            ),
          )
        }
        "transfer" -> transfers.add(
          TransferEntity(
            uuid = d.getString("uuid"),
            fromWalletUuid = d.optString("from_wallet_uuid"),
            toWalletUuid = d.optString("to_wallet_uuid"),
            fromAccountUuid = d.optNullableString("from_account_uuid"),
            toAccountUuid = d.optNullableString("to_account_uuid"),
            fromAmount = d.optDoubleCompat("from_amount"),
            toAmount = d.optDoubleCompat("to_amount"),
            fee = d.optDoubleCompat("fee"),
            rate = d.optDoubleCompat("rate", 1.0),
            method = d.optNullableString("method"),
            reference = d.optNullableString("reference"),
            date = d.optString("date", ""),
            note = d.optNullableString("note"),
          ),
        )
        "dps_plan" -> dpsPlans.add(
          DpsPlanEntity(
            uuid = d.getString("uuid"),
            walletUuid = d.optString("wallet_uuid"),
            name = d.optString("name"),
            monthlyAmount = d.optDoubleCompat("monthly_amount"),
            months = d.optInt("months", 12),
            rate = d.optDoubleCompat("rate"),
            startDate = d.optString("start_date", ""),
            receivedOn = d.optNullableString("received_on"),
            receivedAmount = d.optNullableDouble("received_amount"),
            payoutInterest = d.optNullableDouble("payout_interest"),
            payoutDeduction = d.optNullableDouble("payout_deduction"),
            closed = d.optBoolean("closed", false),
          ),
        )
        "dps_installment" -> dpsInstallments.add(
          DpsInstallmentEntity(
            uuid = d.getString("uuid"),
            planUuid = d.optString("plan_uuid"),
            amount = d.optDoubleCompat("amount"),
            date = d.optString("date", ""),
            note = d.optNullableString("note"),
          ),
        )
      }
    }

    val metas = mutableListOf<KvMetaEntity>()
    val recurring = mutableListOf<RecurringEntity>()
    val kvObj = root.optJSONObject("kv")
    if (kvObj != null) {
      val keys = kvObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val v = kvObj.optString(k, "")
        metas.add(KvMetaEntity(k, v))
      }
      val recurringStr = kvObj.optString(KEY_OFF_RECURRING, "")
      if (recurringStr.isNotBlank()) {
        runCatching {
          val arr = JSONArray(recurringStr)
          for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            recurring.add(
              RecurringEntity(
                id = item.optInt("id", i + 1),
                walletUuid = item.optString("wallet_uuid"),
                type = item.optString("type", "income"),
                amount = item.optDoubleCompat("amount"),
                category = item.optString("category", "Salary"),
                note = item.optString("note", ""),
                frequency = item.optString("frequency", "monthly"),
                mode = item.optString("mode", "remind"),
                startDate = item.optString("start_date", ""),
                nextDate = item.optString("next_date", ""),
                isActive = item.optBoolean("is_active", true),
              ),
            )
          }
        }
      }
      val profileStr = kvObj.optString(KEY_PROFILE, "")
      if (profileStr.isNotBlank()) {
        runCatching {
          val p = JSONObject(profileStr)
          metas.add(KvMetaEntity(KEY_SHORT_AMOUNTS, p.optBoolean("short_amounts", true).toString()))
        }
      }
    }

    if (avatarPath != null) {
      metas.add(KvMetaEntity(KEY_AVATAR_PATH, avatarPath!!))
    }
    val madeAt = root.optString("made_at", "")
    if (madeAt.isNotBlank()) {
      metas.add(KvMetaEntity(KEY_BACKUP_MADE_AT, madeAt))
    }
    if (root.optString("name").isNotBlank() && metas.none { it.key == KEY_USER_NAME }) {
      metas.add(KvMetaEntity(KEY_USER_NAME, root.optString("name")))
    }

    dao.replaceAllData(
      wallets = wallets,
      accounts = accounts,
      categories = categories,
      contacts = contacts,
      transactions = transactions,
      transfers = transfers,
      dpsPlans = dpsPlans,
      dpsInstallments = dpsInstallments,
      recurring = recurring,
      metas = metas,
    )

    return ImportResult(
      transactions = transactions.size,
      transfers = transfers.size,
      contacts = contacts.size,
      accounts = accounts.size,
      photos = receiptPaths.size,
    )
  }

  private suspend fun buildExportJson(): String {
    val metas = dao.getKvMetaOnce().associateBy { it.key }
    val recurring = dao.getRecurringOnce()

    val recurringArr = JSONArray()
    recurring.forEach { r ->
      recurringArr.put(
        JSONObject().apply {
          put("id", r.id)
          put("wallet_uuid", r.walletUuid)
          put("type", r.type)
          put("amount", "%.2f".format(Locale.US, r.amount))
          put("category", r.category)
          put("note", r.note)
          put("frequency", r.frequency)
          put("mode", r.mode)
          put("start_date", r.startDate)
          put("next_date", r.nextDate)
          put("is_active", r.isActive)
        },
      )
    }

    val kv = JSONObject()
    metas.forEach { (k, v) ->
      if (k !in setOf(KEY_AVATAR_PATH, KEY_BACKUP_MADE_AT, KEY_SHORT_AMOUNTS, KEY_DEDUCT_DPS, KEY_OFF_RECURRING)) {
        kv.put(k, v.value)
      }
    }
    kv.put(KEY_OFF_RECURRING, recurringArr.toString())
    val maxSeq = recurring.maxOfOrNull { it.id } ?: 0
    kv.put(KEY_OFF_RECURRING_SEQ, maxSeq.toString())

    // Keep short_amounts inside profile JSON synced
    val profileStr = metas[KEY_PROFILE]?.value
    val shortAmounts = metas[KEY_SHORT_AMOUNTS]?.value?.toBooleanStrictOrNull() ?: true
    if (!profileStr.isNullOrBlank()) {
      runCatching {
        val p = JSONObject(profileStr)
        p.put("short_amounts", shortAmounts)
        kv.put(KEY_PROFILE, p.toString())
      }
    }

    val records = JSONArray()
    dao.getWalletsOnce().forEach { w ->
      records.put(
        JSONObject().put("entity", "wallet").put(
          "data",
          JSONObject().apply {
            put("uuid", w.uuid)
            put("currency_code", w.currencyCode)
            put("opening_balance", "%.2f".format(Locale.US, w.openingBalance))
            put("country_code", w.countryCode)
            put("country_role", w.countryRole)
            put("closed", w.closed)
          },
        ),
      )
    }
    dao.getAccountsOnce().forEach { a ->
      records.put(
        JSONObject().put("entity", "account").put(
          "data",
          JSONObject().apply {
            put("uuid", a.uuid)
            put("wallet_uuid", a.walletUuid)
            put("name", a.name)
            put("bank_name", a.bankName)
            put("account_no", a.accountNo)
            put("opening_balance", "%.2f".format(Locale.US, a.openingBalance))
            put("is_active", a.isActive)
          },
        ),
      )
    }
    dao.getCategoriesOnce().forEach { c ->
      records.put(
        JSONObject().put("entity", "category").put(
          "data",
          JSONObject().apply {
            put("uuid", c.uuid)
            put("type", c.type)
            put("name", c.name)
            put("icon", c.icon)
          },
        ),
      )
    }
    dao.getContactsOnce().forEach { c ->
      records.put(
        JSONObject().put("entity", "contact").put(
          "data",
          JSONObject().apply {
            put("uuid", c.uuid)
            put("name", c.name)
            put("company", c.company ?: JSONObject.NULL)
            put("phone", c.phone ?: JSONObject.NULL)
            put("email", c.email ?: JSONObject.NULL)
            put("address", c.address ?: JSONObject.NULL)
            put("note", c.note ?: JSONObject.NULL)
            put("has_photo", c.hasPhoto)
          },
        ),
      )
    }
    val photos = JSONObject()
    dao.getTransactionsOnce().forEach { t ->
      val hasFile = !t.receiptPath.isNullOrBlank() && File(t.receiptPath).exists()
      records.put(
        JSONObject().put("entity", "transaction").put(
          "data",
          JSONObject().apply {
            put("uuid", t.uuid)
            put("wallet_uuid", t.walletUuid)
            put("account_uuid", t.accountUuid ?: JSONObject.NULL)
            put("type", t.type)
            put("amount", "%.2f".format(Locale.US, t.amount))
            put("category", t.category)
            put("note", t.note)
            put("date", t.date)
            put("has_receipt", hasFile || t.hasReceipt)
            put("created_at", t.createdAt)
          },
        ),
      )
      if (hasFile) {
        val f = File(t.receiptPath!!)
        val encoded = Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
        photos.put(
          t.uuid,
          JSONObject().apply {
            put("ext", f.extension.ifBlank { "jpg" })
            put("data", encoded)
          },
        )
      }
    }
    dao.getTransfersOnce().forEach { tr ->
      records.put(
        JSONObject().put("entity", "transfer").put(
          "data",
          JSONObject().apply {
            put("uuid", tr.uuid)
            put("from_wallet_uuid", tr.fromWalletUuid)
            put("to_wallet_uuid", tr.toWalletUuid)
            put("from_account_uuid", tr.fromAccountUuid ?: JSONObject.NULL)
            put("to_account_uuid", tr.toAccountUuid ?: JSONObject.NULL)
            put("from_amount", "%.2f".format(Locale.US, tr.fromAmount))
            put("to_amount", "%.2f".format(Locale.US, tr.toAmount))
            put("fee", "%.2f".format(Locale.US, tr.fee))
            put("rate", "%.6f".format(Locale.US, tr.rate))
            put("method", tr.method ?: JSONObject.NULL)
            put("reference", tr.reference ?: JSONObject.NULL)
            put("date", tr.date)
            put("note", tr.note ?: JSONObject.NULL)
          },
        ),
      )
    }
    dao.getDpsPlansOnce().forEach { p ->
      records.put(
        JSONObject().put("entity", "dps_plan").put(
          "data",
          JSONObject().apply {
            put("uuid", p.uuid)
            put("wallet_uuid", p.walletUuid)
            put("name", p.name)
            put("monthly_amount", "%.2f".format(Locale.US, p.monthlyAmount))
            put("months", p.months)
            put("rate", "%.2f".format(Locale.US, p.rate))
            put("start_date", p.startDate)
            put("received_on", p.receivedOn ?: JSONObject.NULL)
            put("received_amount", p.receivedAmount?.let { "%.2f".format(Locale.US, it) } ?: JSONObject.NULL)
            put("payout_interest", p.payoutInterest?.let { "%.2f".format(Locale.US, it) } ?: JSONObject.NULL)
            put("payout_deduction", p.payoutDeduction?.let { "%.2f".format(Locale.US, it) } ?: JSONObject.NULL)
            put("closed", p.closed)
          },
        ),
      )
    }
    dao.getDpsInstallmentsOnce().forEach { inst ->
      records.put(
        JSONObject().put("entity", "dps_installment").put(
          "data",
          JSONObject().apply {
            put("uuid", inst.uuid)
            put("plan_uuid", inst.planUuid)
            put("amount", "%.2f".format(Locale.US, inst.amount))
            put("date", inst.date)
            put("note", inst.note ?: JSONObject.NULL)
          },
        ),
      )
    }

    val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
      timeZone = TimeZone.getTimeZone("UTC")
    }
    val avatarFilePath = metas[KEY_AVATAR_PATH]?.value
    val avatarBase64 = if (!avatarFilePath.isNullOrBlank() && File(avatarFilePath).exists()) {
      Base64.encodeToString(File(avatarFilePath).readBytes(), Base64.NO_WRAP)
    } else {
      null
    }

    val root = JSONObject().apply {
      put("kind", "khata-offline-backup")
      put("format", 1)
      put("app_version", "android-1.0")
      put("made_at", isoFormat.format(Date()))
      put("name", metas[KEY_USER_NAME]?.value ?: "Khata User")
      put("kv", kv)
      put("records", records)
      put("photos", photos)
      if (avatarBase64 != null) put("avatar", avatarBase64)
    }
    return root.toString()
  }

  private fun JSONObject.optDoubleCompat(key: String, defaultValue: Double = 0.0): Double {
    if (!has(key) || isNull(key)) return defaultValue
    val raw = opt(key)
    return when (raw) {
      is Number -> raw.toDouble()
      is String -> raw.trim().replace(",", "").toDoubleOrNull() ?: defaultValue
      else -> defaultValue
    }
  }

  private fun JSONObject.optNullableDouble(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)
    return when (raw) {
      is Number -> raw.toDouble()
      is String -> raw.trim().replace(",", "").toDoubleOrNull()
      else -> null
    }
  }

  private fun JSONObject.optNullableString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val s = optString(key, "").trim()
    return s.ifEmpty { null }
  }
}

data class ImportResult(
  val transactions: Int,
  val transfers: Int,
  val contacts: Int,
  val accounts: Int,
  val photos: Int,
)
