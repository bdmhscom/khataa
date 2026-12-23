package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Label
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CategoryEntity
import com.example.data.model.ContactEntity
import com.example.data.model.WalletEntity
import com.example.ui.KhataUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.UserAvatar
import com.example.ui.theme.KhataThemeTokens
import com.example.util.KhataFormatters

@Composable
fun MoreScreen(
  state: KhataUiState.Ready,
  onToggleShortAmounts: (Boolean) -> Unit,
  onToggleDeductDps: (Boolean) -> Unit,
  onOpenDpsPage: () -> Unit,
  onEditProfile: () -> Unit,
  onAddWallet: () -> Unit,
  onEditWallet: (WalletEntity) -> Unit,
  onAddContact: () -> Unit,
  onEditContact: (ContactEntity) -> Unit,
  onAddCategory: () -> Unit,
  onEditCategory: (CategoryEntity) -> Unit,
  onDeleteCategory: (CategoryEntity) -> Unit,
  onExportPdf: () -> Unit,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onRestoreBundled: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val semantic = KhataThemeTokens.colors
  val context = LocalContext.current
  var showRestoreConfirm by remember { mutableStateOf(false) }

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
        Text(
          text = stringResource(R.string.nav_more),
          style = MaterialTheme.typography.headlineSmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      // Dedicated DPS & Committee Plans Shortcut
      item {
        val activeCount = state.dpsSummaries.count { !it.plan.closed }
        val totalInsts = state.dpsSummaries.sumOf { it.installments.size }
        Card(
          onClick = onOpenDpsPage,
          colors = CardDefaults.cardColors(containerColor = semantic.incomeContainer),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth().testTag("more_open_dps_card"),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(semantic.income.copy(alpha = 0.16f)),
            ) {
              Icon(
                imageVector = Icons.Rounded.Savings,
                contentDescription = null,
                tint = semantic.income,
              )
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.dps_plans),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = "${state.dpsSummaries.size} plans ($activeCount active) · $totalInsts installments",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
              contentDescription = "Open DPS page",
              tint = semantic.income,
            )
          }
        }
      }

      // Profile Card
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(20.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              UserAvatar(
                avatarPath = state.profile.avatarPath,
                name = state.profile.name,
                size = 62.dp,
              )
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = state.profile.name,
                  style = MaterialTheme.typography.titleLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                if (state.profile.email.isNotBlank()) {
                  Text(
                    text = state.profile.email,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (!state.profile.backupMadeAt.isNullOrBlank()) {
                  Text(
                    text = "Backup: ${KhataFormatters.formatDateDisplay(state.profile.backupMadeAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.income,
                  )
                }
              }
              IconButton(onClick = onEditProfile) {
                Icon(
                  imageVector = Icons.Rounded.Edit,
                  contentDescription = "Edit profile",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }

            if (state.profile.countries.isNotEmpty()) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                state.profile.countries.forEach { c ->
                  Column(
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(12.dp))
                      .background(MaterialTheme.colorScheme.surfaceContainerLow)
                      .padding(12.dp),
                  ) {
                    Text(
                      text = "${KhataFormatters.countryFlag(c.code)} ${c.name}",
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      text = "${c.role.replaceFirstChar { it.uppercase() }} · ${c.currency}",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.short_amounts_label),
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = stringResource(R.string.short_amounts_desc),
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = state.profile.shortAmounts,
                onCheckedChange = onToggleShortAmounts,
                modifier = Modifier.testTag("switch_short_amounts"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Deduct DPS from Available Balance",
                  style = MaterialTheme.typography.titleSmall,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Keep active DPS installments separate from spendable cash total",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = state.profile.deductDpsFromBalance,
                onCheckedChange = onToggleDeductDps,
                modifier = Modifier.testTag("switch_deduct_dps"),
              )
            }
          }
        }
      }

      // Wallets Manager (Full CRUD)
      item {
        SectionHeader(
          title = "Wallets (${state.wallets.size})",
          actionLabel = "+ Add",
          onAction = onAddWallet,
        )
      }
      items(state.wallets, key = { "w_${it.uuid}" }) { wallet ->
        val wSum = state.walletSummaries[wallet.uuid]
        Card(
          onClick = { onEditWallet(wallet) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.AccountBalanceWallet,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${KhataFormatters.countryFlag(wallet.countryCode)} ${wallet.currencyCode} (${if (wallet.countryRole == "home") "Home" else "Work"})",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = if (wSum != null) "Available: ${KhataFormatters.formatMoney(wSum.balance, wallet.currencyCode, state.profile.shortAmounts)}" else "Opening: ${wallet.openingBalance}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onEditWallet(wallet) }) {
              Icon(Icons.Rounded.Edit, contentDescription = "Edit wallet", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      // Offline Backup Tools
      item {
        SectionHeader(title = stringResource(R.string.backup_section))
      }
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "${state.transactions.size} entries · ${state.transfers.size} transfers · ${state.contacts.size} contacts · ${state.accounts.size} accounts",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
              onClick = onExportPdf,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("more_export_pdf_btn"),
            ) {
              Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.export_pdf_btn))
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onExportBackup,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("more_export_backup_btn"),
              ) {
                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export")
              }
              FilledTonalButton(
                onClick = onImportBackup,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .testTag("more_import_backup_btn"),
              ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Import")
              }
            }
            OutlinedButton(
              onClick = { showRestoreConfirm = true },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.outlinedButtonColors(contentColor = semantic.expense),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("more_restore_bundled_btn"),
            ) {
              Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(stringResource(R.string.reset_bundled_btn))
            }
          }
        }
      }

      // Contacts Directory
      item {
        SectionHeader(
          title = "${stringResource(R.string.contacts_section)} (${state.contacts.size})",
          actionLabel = "+ Add",
          onAction = onAddContact,
        )
      }
      items(state.contacts, key = { it.uuid }) { contact ->
        Card(
          onClick = { onEditContact(contact) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            ) {
              Text(
                text = contact.name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = contact.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (!contact.company.isNullOrBlank()) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    Icons.Rounded.Business,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Text(
                    text = contact.company,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (!contact.note.isNullOrBlank()) {
                Text(
                  text = contact.note,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            if (!contact.phone.isNullOrBlank()) {
              IconButton(
                onClick = {
                  runCatching {
                    val clean = contact.phone.lines().firstOrNull()?.trim().orEmpty()
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")))
                  }
                },
              ) {
                Icon(Icons.Rounded.Phone, contentDescription = "Call ${contact.name}", tint = semantic.income)
              }
            }
            if (!contact.email.isNullOrBlank()) {
              IconButton(
                onClick = {
                  runCatching {
                    context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${contact.email}")))
                  }
                },
              ) {
                Icon(Icons.Rounded.Email, contentDescription = "Email ${contact.name}", tint = semantic.transfer)
              }
            }
          }
        }
      }

      // Custom Categories
      item {
        SectionHeader(
          title = "${stringResource(R.string.categories_section)} (${state.categories.size})",
          actionLabel = "+ Add",
          onAction = onAddCategory,
        )
      }
      items(state.categories, key = { it.uuid }) { cat ->
        Card(
          onClick = { onEditCategory(cat) },
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, semantic.cardBorder),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Label,
              contentDescription = null,
              tint = if (cat.type == "income") semantic.income else semantic.expense,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = cat.name,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = cat.type.replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onEditCategory(cat) }) {
              Icon(
                Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.cd_edit_item),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
            }
            IconButton(onClick = { onDeleteCategory(cat) }) {
              Icon(
                Icons.Rounded.DeleteOutline,
                contentDescription = stringResource(R.string.cd_delete_item),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(80.dp)) }
    }
  }

  if (showRestoreConfirm) {
    AlertDialog(
      onDismissRequest = { showRestoreConfirm = false },
      title = { Text(stringResource(R.string.reset_dialog_title)) },
      text = { Text(stringResource(R.string.reset_dialog_message)) },
      confirmButton = {
        Button(
          onClick = {
            showRestoreConfirm = false
            onRestoreBundled()
          },
          colors = ButtonDefaults.buttonColors(containerColor = semantic.expense),
        ) {
          Text(stringResource(R.string.confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreConfirm = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }
}
