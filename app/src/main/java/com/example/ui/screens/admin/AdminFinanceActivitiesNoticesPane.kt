package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.QrAndPdfGenerator
import com.example.data.model.DonationRecord
import com.example.data.model.ExpenseRecord
import com.example.data.model.FinancialSummary
import com.example.data.model.HumanitarianActivity
import com.example.data.model.MemberContribution
import com.example.data.model.NoticeItem
import com.example.data.model.OrganizationConfig
import com.example.data.model.UserProfile
import com.example.ui.components.AnimatedOutlinedButton
import com.example.ui.components.BengaliEmptyState
import com.example.ui.components.EmbossedCard
import com.example.ui.components.StatusPill
import com.example.ui.screens.noticeTypeLabel
import com.example.core.tr

@Composable
fun AdminFinancePane(
    summary: FinancialSummary,
    contributions: List<MemberContribution>,
    donations: List<DonationRecord>,
    expenses: List<ExpenseRecord>,
    registeredUsers: List<UserProfile>,
    onAddContribution: (String, String, Double, Double, String, String, String) -> Unit,
    onDeleteContribution: (String) -> Unit,
    onSendContributionReminder: (MemberContribution) -> Unit,
    onAddDonation: (String, Double, String, String, String) -> Unit,
    onDeleteDonation: (String) -> Unit,
    onAddExpense: (String, String, Double, String, String) -> Unit,
    onDeleteExpense: (String) -> Unit
) {
    val context = LocalContext.current
    var financeTab by remember { mutableStateOf(0) }
    var showContribDialog by remember { mutableStateOf(false) }
    var showDonationDialog by remember { mutableStateOf(false) }
    var showExpenseDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Real Financial Summary Card
        EmbossedCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(tr("আর্থিক সারসংক্ষেপ (Firestore থেকে সরাসরি)", "Financial Summary (Live from Firestore)"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("মোট সদস্য চাঁদা:", "Contributions:"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("+ ৳${summary.totalContributions.toInt()}", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("মোট অনুদান:", "Donations:"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("+ ৳${summary.totalDonations.toInt()}", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.titleSmall)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("মোট ব্যয়:", "Expenses:"), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("- ৳${summary.totalExpenses.toInt()}", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.titleSmall)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(tr("বর্তমান তহবিল:", "Current Balance:"), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                Text(
                    "৳${summary.currentBalance.toInt()}",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (summary.currentBalance >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            AnimatedOutlinedButton(
                text = tr("আর্থিক স্বচ্ছতা রিপোর্ট (PDF)", "Transparency Report (PDF)"),
                onClick = { QrAndPdfGenerator.generateFinancialReportPdf(context, summary, contributions, donations, expenses) },
                icon = Icons.Outlined.PictureAsPdf,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedOutlinedButton(
                text = "${tr("চাঁদা", "Contrib")} (${contributions.size})",
                onClick = { financeTab = 0 },
                filledTint = financeTab == 0,
                accentColor = if (financeTab == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AnimatedOutlinedButton(
                text = "${tr("অনুদান", "Donations")} (${donations.size})",
                onClick = { financeTab = 1 },
                filledTint = financeTab == 1,
                accentColor = if (financeTab == 1) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            AnimatedOutlinedButton(
                text = "${tr("ব্যয়", "Expenses")} (${expenses.size})",
                onClick = { financeTab = 2 },
                filledTint = financeTab == 2,
                accentColor = if (financeTab == 2) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        when (financeTab) {
            0 -> {
                AnimatedOutlinedButton(
                    text = "সদস্য চাঁদা যুক্ত করুন",
                    onClick = { showContribDialog = true },
                    icon = Icons.Outlined.Add,
                    filledTint = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
                if (contributions.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "কোনো চাঁদার রেকর্ড নেই",
                                subtitle = "সদস্যদের মাসিক চাঁদা এখান থেকে যুক্ত করুন।"
                            )
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(contributions, key = { it.id }) { c ->
                            EmbossedCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${c.memberName} (${c.month})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("নির্ধারিত: ৳${c.expectedAmount.toInt()} • পরিশোধিত: ৳${c.paidAmount.toInt()} • বকেয়া: ৳${c.dueAmount.toInt()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${c.paymentDate} • ${c.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        IconButton(onClick = { QrAndPdfGenerator.generateContributionReceiptPdf(context, c) }) {
                                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = "রসিদ PDF", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        if (c.dueAmount > 0 && c.memberUid.isNotBlank()) {
                                            IconButton(onClick = { onSendContributionReminder(c) }) {
                                                Icon(Icons.Outlined.NotificationsActive, contentDescription = "বকেয়া রিমাইন্ডার", tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        IconButton(onClick = { onDeleteContribution(c.id) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                AnimatedOutlinedButton(
                    text = "নতুন অনুদান যুক্ত করুন",
                    onClick = { showDonationDialog = true },
                    icon = Icons.Outlined.Add,
                    filledTint = true,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
                if (donations.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "কোনো অনুদানের রেকর্ড নেই",
                                subtitle = "সংগঠনে প্রাপ্ত অনুদানের তথ্য এখানে সংরক্ষণ করুন।"
                            )
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(donations, key = { it.id }) { d ->
                            EmbossedCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${d.donorName} — ৳${d.amount.toInt()}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${d.purpose} • ${d.donationDate} (${d.paymentMethod})", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Row {
                                        IconButton(onClick = { QrAndPdfGenerator.generateDonationReceiptPdf(context, d) }) {
                                            Icon(Icons.Outlined.PictureAsPdf, contentDescription = "রসিদ PDF", tint = MaterialTheme.colorScheme.secondary)
                                        }
                                        IconButton(onClick = { onDeleteDonation(d.id) }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            else -> {
                AnimatedOutlinedButton(
                    text = "নতুন ব্যয় যুক্ত করুন",
                    onClick = { showExpenseDialog = true },
                    icon = Icons.Outlined.Add,
                    filledTint = true,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )
                if (expenses.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp)) {
                        item {
                            BengaliEmptyState(
                                icon = Icons.Outlined.AccountBalanceWallet,
                                title = "কোনো ব্যয়ের রেকর্ড নেই",
                                subtitle = "মানবিক কার্যক্রমের ব্যয়গুলো এখানে হিসাব রাখুন।"
                            )
                        }
                    }
                } else {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(expenses, key = { it.id }) { e ->
                            EmbossedCard {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${e.title} — ৳${e.amount.toInt()}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                                        Text("${e.category} • ${e.expenseDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(onClick = { onDeleteExpense(e.id) }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showContribDialog) {
        ContributionFormDialog(
            registeredUsers = registeredUsers,
            onDismiss = { showContribDialog = false },
            onSave = { uid, name, exp, paid, month, date, method ->
                onAddContribution(uid, name, exp, paid, month, date, method)
                showContribDialog = false
            }
        )
    }
    if (showDonationDialog) {
        DonationFormDialog(
            onDismiss = { showDonationDialog = false },
            onSave = { donor, amt, purpose, date, method ->
                onAddDonation(donor, amt, purpose, date, method)
                showDonationDialog = false
            }
        )
    }
    if (showExpenseDialog) {
        ExpenseFormDialog(
            onDismiss = { showExpenseDialog = false },
            onSave = { title, cat, amt, date, paidTo ->
                onAddExpense(title, cat, amt, date, paidTo)
                showExpenseDialog = false
            }
        )
    }
}

@Composable
fun AdminActivitiesAndNoticesPane(
    activities: List<HumanitarianActivity>,
    notices: List<NoticeItem>,
    orgConfig: OrganizationConfig,
    canManageActivities: Boolean,
    canManageNotices: Boolean,
    onSaveActivity: (String?, String, String, String, String, List<String>, String, String, Long, Long, Double, String) -> Unit,
    onDeleteActivity: (String) -> Unit,
    onSaveNotice: (String?, String, String, String, String, String, String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    var showNotices by remember { mutableStateOf(!canManageActivities) }
    var editingActivity by remember { mutableStateOf<HumanitarianActivity?>(null) }
    var showActivityDialog by remember { mutableStateOf(false) }
    var editingNotice by remember { mutableStateOf<NoticeItem?>(null) }
    var showNoticeDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (canManageActivities) {
                AnimatedOutlinedButton(
                    text = "${tr("কার্যক্রম", "Activities")} (${activities.size})",
                    onClick = { showNotices = false },
                    filledTint = !showNotices,
                    accentColor = if (!showNotices) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
            if (canManageNotices) {
                AnimatedOutlinedButton(
                    text = "${tr("নোটিশ ও ইভেন্ট", "Notices")} (${notices.size})",
                    onClick = { showNotices = true },
                    filledTint = showNotices,
                    accentColor = if (showNotices) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (!showNotices && canManageActivities) {
            AnimatedOutlinedButton(
                text = "নতুন কার্যক্রম যোগ করুন",
                onClick = { editingActivity = null; showActivityDialog = true },
                icon = Icons.Outlined.Add,
                filledTint = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            if (activities.isEmpty()) {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.VolunteerActivism,
                            title = "কোনো কার্যক্রম নেই",
                            subtitle = "উপরের বোতাম থেকে মানবিক কার্যক্রম যোগ করুন।"
                        )
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(activities, key = { it.id }) { a ->
                        EmbossedCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(a.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text("${a.category} • ${a.date} • ${a.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(
                                    label = if (a.status == "completed") tr("সম্পন্ন", "Completed") else tr("চলমান", "Ongoing"),
                                    color = if (a.status == "completed") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { editingActivity = a; showActivityDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeleteActivity(a.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        } else if (canManageNotices) {
            AnimatedOutlinedButton(
                text = "নতুন নোটিশ / ইভেন্ট প্রকাশ করুন",
                onClick = { editingNotice = null; showNoticeDialog = true },
                icon = Icons.Outlined.Add,
                filledTint = true,
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
            )
            if (notices.isEmpty()) {
                LazyColumn(contentPadding = PaddingValues(16.dp)) {
                    item {
                        BengaliEmptyState(
                            icon = Icons.Outlined.Campaign,
                            title = "কোনো নোটিশ নেই",
                            subtitle = "সদস্যদের জন্য নোটিশ, ঘোষণা বা মিটিং প্রকাশ করুন।"
                        )
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(notices, key = { it.id }) { n ->
                        EmbossedCard {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(n.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(n.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                }
                                StatusPill(label = noticeTypeLabel(n.type), color = MaterialTheme.colorScheme.secondary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { editingNotice = n; showNoticeDialog = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(onClick = { onDeleteNotice(n.id) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "মুছুন", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showActivityDialog) {
        ActivityFormDialog(
            initial = editingActivity,
            orgConfig = orgConfig,
            onDismiss = { showActivityDialog = false },
            onSave = { id, title, desc, cat, img, gallery, date, loc, parts, bens, budget, st ->
                onSaveActivity(id, title, desc, cat, img, gallery, date, loc, parts, bens, budget, st)
                showActivityDialog = false
            }
        )
    }

    if (showNoticeDialog) {
        NoticeFormDialog(
            initial = editingNotice,
            orgConfig = orgConfig,
            onDismiss = { showNoticeDialog = false },
            onSave = { id, title, body, type, evDate, loc, img, pinned ->
                onSaveNotice(id, title, body, type, evDate, loc, img, pinned)
                showNoticeDialog = false
            }
        )
    }
}
