package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
  @PrimaryKey val uuid: String,
  val currencyCode: String,
  val openingBalance: Double,
  val countryCode: String,
  val countryRole: String,
  val closed: Boolean,
)

@Entity(tableName = "accounts")
data class AccountEntity(
  @PrimaryKey val uuid: String,
  val walletUuid: String,
  val name: String,
  val bankName: String,
  val accountNo: String,
  val openingBalance: Double,
  val isActive: Boolean,
)

@Entity(tableName = "categories")
data class CategoryEntity(
  @PrimaryKey val uuid: String,
  val type: String, // "income" or "expense"
  val name: String,
  val icon: String,
)

@Entity(tableName = "contacts")
data class ContactEntity(
  @PrimaryKey val uuid: String,
  val name: String,
  val company: String?,
  val phone: String?,
  val email: String?,
  val address: String?,
  val note: String?,
  val hasPhoto: Boolean,
)

@Entity(tableName = "transactions")
data class TransactionEntity(
  @PrimaryKey val uuid: String,
  val walletUuid: String,
  val accountUuid: String?,
  val type: String, // "income" or "expense"
  val amount: Double,
  val category: String,
  val note: String,
  val date: String, // YYYY-MM-DD
  val hasReceipt: Boolean,
  val receiptPath: String?,
  val createdAt: String,
)

@Entity(tableName = "transfers")
data class TransferEntity(
  @PrimaryKey val uuid: String,
  val fromWalletUuid: String,
  val toWalletUuid: String,
  val fromAccountUuid: String?,
  val toAccountUuid: String?,
  val fromAmount: Double,
  val toAmount: Double,
  val fee: Double,
  val rate: Double,
  val method: String?,
  val reference: String?,
  val date: String,
  val note: String?,
)

@Entity(tableName = "dps_plans")
data class DpsPlanEntity(
  @PrimaryKey val uuid: String,
  val walletUuid: String,
  val name: String,
  val monthlyAmount: Double,
  val months: Int,
  val rate: Double,
  val startDate: String,
  val receivedOn: String?,
  val receivedAmount: Double?,
  val payoutInterest: Double?,
  val payoutDeduction: Double?,
  val closed: Boolean,
)

@Entity(tableName = "dps_installments")
data class DpsInstallmentEntity(
  @PrimaryKey val uuid: String,
  val planUuid: String,
  val amount: Double,
  val date: String,
  val note: String?,
)

@Entity(tableName = "recurring_items")
data class RecurringEntity(
  @PrimaryKey val id: Int,
  val walletUuid: String,
  val type: String,
  val amount: Double,
  val category: String,
  val note: String,
  val frequency: String,
  val mode: String,
  val startDate: String,
  val nextDate: String,
  val isActive: Boolean,
)

@Entity(tableName = "kv_meta")
data class KvMetaEntity(
  @PrimaryKey val key: String,
  val value: String,
)

data class CountryInfo(
  val code: String,
  val name: String,
  val role: String,
  val currency: String,
  val walletUuid: String,
  val closed: Boolean,
)

data class UserProfile(
  val name: String,
  val email: String,
  val homeCountry: String,
  val workCountry: String,
  val shortAmounts: Boolean,
  val timezone: String,
  val countries: List<CountryInfo>,
  val avatarPath: String?,
  val backupMadeAt: String?,
  val deductDpsFromBalance: Boolean = true,
)
