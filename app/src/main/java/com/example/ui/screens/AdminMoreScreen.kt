package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.AssignmentReturn
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BdtFormatter
import com.example.data.DhakaTime
import com.example.data.PdfPrintHelper
import com.example.model.BusinessSettings
import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.CostingMethod
import com.example.model.Employee
import com.example.model.EmployeeRole
import com.example.model.SecondaryScreen
import com.example.model.TxType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun MoreHubScreen(
    isDemoMode: Boolean,
    activeRole: EmployeeRole,
    onOpenSecondary: (SecondaryScreen) -> Unit,
    onSwitchRolePreview: (EmployeeRole) -> Unit,
    onSignOutOrExit: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("মাইশা টায়ার এন্ড ব্যাটারী", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("MAISHA-ADMIN • 01912733084 • Asia/Dhaka", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                    Text("মোড: ${if (isDemoMode) "আইসোলেটেড ডেমো মোড" else "লাইভ ক্লাউড (Firestore)"}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        item { MoreRow(Icons.Outlined.AddShoppingCart, "ক্রয় ও স্টক ইন", "নতুন পণ্য ক্রয়, স্টক বৃদ্ধি ও ব্যাচ খরচ") { onOpenSecondary(SecondaryScreen.PURCHASES) } }
        item { MoreRow(Icons.Outlined.People, "কাস্টমার ও সাপ্লায়ার হিসাব", "বাকি পাওনা, দেনা ও পেমেন্ট হিস্ট্রি") { onOpenSecondary(SecondaryScreen.ACCOUNTS) } }
        item { MoreRow(Icons.Outlined.ReceiptLong, "ইনভয়েস ও ডেলিভারি চালান", "A4, ৮০ মি.মি. থার্মাল প্রিন্ট, PDF ও ফেরত") { onOpenSecondary(SecondaryScreen.INVOICES) } }
        item { MoreRow(Icons.Outlined.Assessment, "লাভ-ক্ষতি রিপোর্ট", "দৈনিক/মাসিক/বার্ষিক, ক্যাটাগরি ও পণ্য লাভ") { onOpenSecondary(SecondaryScreen.REPORTS) } }
        item { MoreRow(Icons.Outlined.AdminPanelSettings, "কর্মচারী ও অনুমতি (RBAC)", "পৃথক অ্যাকাউন্ট ও মডিউল অনুমতি নিয়ন্ত্রণ") { onOpenSecondary(SecondaryScreen.EMPLOYEES) } }
        item { MoreRow(Icons.Outlined.Settings, "সেটিংস ও ব্যাকআপ", "FIFO / গড় মূল্য, ইনভয়েস প্রিফিক্স ও JSON ব্যাকআপ") { onOpenSecondary(SecondaryScreen.SETTINGS) } }
        item { MoreRow(Icons.Outlined.History, "অডিট লগ", "সকল লেনদেন ও পরিবর্তনের অপরিবর্তনীয় রেকর্ড") { onOpenSecondary(SecondaryScreen.AUDIT_LOGS) } }
        item { MoreRow(Icons.Outlined.DeveloperMode, "ডিপ্লয়মেন্ট ও APK নির্দেশিকা", "Firebase, ক্লাউড ফাংশন ও APK বিল্ড গাইড") { onOpenSecondary(SecondaryScreen.DEPLOY_GUIDE) } }

        // Interactive role preview switcher (strictly labelled!)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("ভূমিকা প্রিভিউ (অনুমতি যাচাই)", style = MaterialTheme.typography.titleSmall)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmployeeRole.entries.forEach { role ->
                            FilterChip(
                                selected = activeRole == role,
                                onClick = { onSwitchRolePreview(role) },
                                label = { Text(role.labelBn) }
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOutOrExit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isDemoMode) "ডেমো থেকে বের হোন" else "সাইন-আউট করুন")
            }
        }
    }
}

@Composable
private fun MoreRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun InvoicesArchiveScreen(
    transactions: List<BusinessTransaction>,
    onPrintClick: (BusinessTransaction) -> Unit,
    onReturnClick: (BusinessTransaction) -> Unit
) {
    val colors = LocalMaishaColors.current
    var filterType by remember { mutableStateOf<TxType?>(null) }
    val filtered = remember(transactions, filterType) {
        if (filterType == null) transactions else transactions.filter { it.txType == filterType?.name }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = filterType == null, onClick = { filterType = null }, label = { Text("সব (${transactions.size})") })
            TxType.entries.forEach { t ->
                FilterChip(selected = filterType == t, onClick = { filterType = t }, label = { Text(t.labelBn) })
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Outlined.ReceiptLong,
                title = "কোনো ইনভয়েস নেই",
                message = "বিক্রয় বা ক্রয় সম্পন্ন করলে ইনভয়েস ও চালান এখানে জমা হবে।",
                modifier = Modifier.padding(16.dp)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { tx ->
                    val t = TxType.safeValueOf(tx.txType)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.invoiceNo + if (tx.challanNo.isNotBlank()) " • চালান: ${tx.challanNo}" else "",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(tx.partyName, style = MaterialTheme.typography.bodyMedium)
                                    Text(DhakaTime.formatDateTimeBn(tx.epochMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    StatusPill(
                                        label = t.labelBn,
                                        bg = if (t == TxType.SALE) colors.profitContainer else MaterialTheme.colorScheme.primaryContainer,
                                        fg = if (t == TxType.SALE) colors.onProfitContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(BdtFormatter.format(tx.totalAmount), style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { onPrintClick(tx) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                    Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("প্রিন্ট / PDF")
                                }
                                if (t == TxType.SALE || t == TxType.PURCHASE) {
                                    OutlinedButton(onClick = { onReturnClick(tx) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(10.dp)) {
                                        Icon(Icons.AutoMirrored.Outlined.AssignmentReturn, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("ফেরত এন্ট্রি")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmployeesScreen(
    employees: List<Employee>,
    onSaveEmployee: (Employee) -> Unit
) {
    var showAdd by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("কর্মচারী তালিকা (${employees.size})", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { showAdd = true }) {
                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("নতুন কর্মচারী")
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(employees, key = { it.id }) { emp ->
                val role = EmployeeRole.safeValueOf(emp.role)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(emp.name, style = MaterialTheme.typography.titleSmall)
                            Text("${emp.employeeCode} • ${emp.phone}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("ভূমিকা: ${role.labelBn}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Switch(
                            checked = emp.active,
                            onCheckedChange = { checked ->
                                if (emp.employeeCode != "MAISHA-ADMIN") {
                                    onSaveEmployee(emp.copy(active = checked))
                                }
                            },
                            enabled = emp.employeeCode != "MAISHA-ADMIN"
                        )
                    }
                }
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("MTB-EMP-${employees.size + 1}") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(EmployeeRole.CASHIER) }

        Dialog(onDismissRequest = { showAdd = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("নতুন কর্মচারী যোগ করুন", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("কর্মচারী কোড *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Google ইমেইল") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        EmployeeRole.entries.filter { it != EmployeeRole.ADMIN }.forEach { r ->
                            FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r.labelBn) })
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showAdd = false }, modifier = Modifier.weight(1f)) { Text("বাতিল") }
                        Button(
                            onClick = {
                                onSaveEmployee(
                                    Employee(
                                        employeeCode = code.trim(),
                                        name = name.trim(),
                                        phone = phone.trim(),
                                        email = email.trim(),
                                        role = role.name,
                                        permissions = role.defaultPermissions,
                                        active = true
                                    )
                                )
                                showAdd = false
                            },
                            enabled = name.isNotBlank() && code.isNotBlank(),
                            modifier = Modifier.weight(1f)
                        ) { Text("সংরক্ষণ") }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsBackupScreen(
    snapshot: BusinessSnapshot,
    isDemoMode: Boolean,
    onSaveSettings: (BusinessSettings) -> Unit
) {
    val context = LocalContext.current
    val initial = snapshot.settings
    var bName by remember(initial) { mutableStateOf(initial.businessName) }
    var phone by remember(initial) { mutableStateOf(initial.phone) }
    var address by remember(initial) { mutableStateOf(initial.address) }
    var method by remember(initial) { mutableStateOf(CostingMethod.safeValueOf(initial.costingMethod)) }
    var footerNote by remember(initial) { mutableStateOf(initial.footerNote) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ইনভেন্টরি কস্টিং মেথড", style = MaterialTheme.typography.titleMedium)
                    CostingMethod.entries.forEach { m ->
                        Surface(
                            onClick = { method = m },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = if (method == m) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(m.labelBn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(m.descBn, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("ব্যবসার তথ্য", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = bName, onValueChange = { bName = it }, label = { Text("ব্যবসার নাম") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("ফোন নম্বর") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = footerNote, onValueChange = { footerNote = it }, label = { Text("ইনভয়েস ফুটার বার্তা") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveSettings(
                                initial.copy(
                                    businessName = bName,
                                    phone = phone,
                                    address = address,
                                    costingMethod = method.name,
                                    footerNote = footerNote
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("সেটিংস সংরক্ষণ করুন")
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("নিরাপদ JSON ব্যাকআপ এক্সপোর্ট", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "পণ্য (${snapshot.products.size}), লেনদেন (${snapshot.transactions.size}), কাস্টমার/সাপ্লায়ার (${snapshot.parties.size}), খরচ (${snapshot.expenses.size}) এর একটি ব্যাকআপ ফাইল তৈরি ও শেয়ার করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                val file = PdfPrintHelper.exportBackupJson(context, snapshot, isDemoMode)
                                PdfPrintHelper.shareBackup(context, file)
                            } catch (e: Exception) {
                                Toast.makeText(context, "ব্যাকআপ ত্রুটি: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("ব্যাকআপ এক্সপোর্ট ও শেয়ার")
                    }
                }
            }
        }
    }
}

@Composable
fun AuditLogsScreen(logs: List<com.example.model.AuditLog>) {
    if (logs.isEmpty()) {
        EmptyStateCard(
            icon = Icons.Outlined.History,
            title = "কোনো অডিট লগ নেই",
            message = "সকল গুরুত্বপূর্ণ কার্যক্রম এখানে অপরিবর্তনীয়ভাবে সংরক্ষিত হবে।",
            modifier = Modifier.padding(16.dp)
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(logs, key = { it.id }) { log ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            text = "${log.module} • ${log.action}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(log.actorName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(log.summary, style = MaterialTheme.typography.bodySmall)
                    Text(DhakaTime.formatDateTimeBn(log.epochMillis), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun DeployGuideScreen() {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GuideCard(
                "১. প্ল্যাটফর্ম ও আর্কিটেকচার তথ্য",
                "এই AI Studio ওয়ার্কস্পেসটি নেটিভ Android (Kotlin + Jetpack Compose) অ্যাপ্লিকেশন তৈরি করে, যা ফোন ও ট্যাবলেট উভয়েই রেসপনসিভ। লাইভ ক্লাউড ডেটার জন্য Cloud Firestore ও Google Sign-In (Credential Manager) যুক্ত রয়েছে।"
            )
        }
        item {
            GuideCard(
                "২. Firebase Firestore রুলস ডিপ্লয়",
                "ওয়ার্কস্পেসের রুটে `firestore.rules`, `firebase-blueprint.json`, `firebase.json` ও `firestore.test.js` তৈরি আছে। লোকাল CLI থেকে টেস্ট ও ডিপ্লয় করতে:\n• firebase emulators:exec --only firestore \"node --test firestore.test.js\"\n• firebase deploy --only firestore:rules"
            )
        }
        item {
            GuideCard(
                "৩. পৃথক কর্মচারী অ্যাকাউন্ট ও Cloud Functions",
                "সার্ভার-সাইড কাস্টম ক্লেইম ও অ্যাডমিন অনুমোদিত কর্মচারী লগইনের জন্য Firebase Console-এ Email/Password বা Google Workspace অ্যাক্সেস চালু করে `functions/` ফোল্ডারে callable Cloud Functions ডিপ্লয় করা যাবে। বর্তমান ডেমো ও লাইভ মোডে রুলস-ভিত্তিক tenant isolation সক্রিয়।"
            )
        }
        item {
            GuideCard(
                "৪. Android APK বিল্ড নির্দেশিকা",
                "• AI Studio মেনু থেকে প্রজেক্ট Export / GitHub Push করুন।\n• অথবা Android Studio-তে খুলে Run / Build → Build Bundle(s) / APK(s) → Build APK(s)।\n• কমান্ড লাইনে: ./gradlew :app:assembleDebug (অথবা release signing সহ assembleRelease)।"
            )
        }
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
