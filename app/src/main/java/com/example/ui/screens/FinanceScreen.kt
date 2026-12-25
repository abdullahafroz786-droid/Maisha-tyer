package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.BdtFormatter
import com.example.data.DhakaTime
import com.example.model.DashboardMetrics
import com.example.model.Expense
import com.example.model.ExpenseCategory
import com.example.model.PaymentMethod
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun FinanceScreen(
    expenses: List<Expense>,
    metrics: DashboardMetrics,
    onAddExpense: (title: String, category: String, amount: Double, method: String, notes: String) -> Unit,
    onOpenReports: () -> Unit
) {
    val colors = LocalMaishaColors.current
    var showAddExpense by remember { mutableStateOf(false) }

    val netCashToday = metrics.cashInToday - metrics.cashOutToday - metrics.todayExpenses

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddExpense = true },
                containerColor = colors.danger,
                modifier = Modifier.testTag("add_expense_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন খরচ যোগ করুন")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text("দৈনিক ক্যাশবুক ও পরিচালন খরচ", style = MaterialTheme.typography.titleLarge)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "আজকের ক্যাশ ইন",
                        value = BdtFormatter.format(metrics.cashInToday),
                        icon = Icons.Outlined.ArrowDownward,
                        accentColor = colors.profit,
                        containerColor = colors.profitContainer,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        title = "আজকের ক্যাশ আউট",
                        value = BdtFormatter.format(metrics.cashOutToday + metrics.todayExpenses),
                        subtitle = "খরচ: ${BdtFormatter.format(metrics.todayExpenses)}",
                        icon = Icons.Outlined.ArrowUpward,
                        accentColor = colors.danger,
                        containerColor = colors.dangerContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                MetricCard(
                    title = "আজকের নিট ক্যাশ ব্যালেন্স",
                    value = BdtFormatter.format(netCashToday),
                    subtitle = "ক্যাশ ইন − (সাপ্লায়ার/ফেরত পেমেন্ট + পরিচালন খরচ)",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accentColor = if (netCashToday >= 0) colors.profit else colors.danger,
                    containerColor = if (netCashToday >= 0) colors.profitContainer else colors.dangerContainer,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // P&L Snapshot Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SectionHeader("আজকের লাভ-ক্ষতি (P&L)", actionText = "বিস্তারিত", onActionClick = onOpenReports)
                        PlRow("মোট বিক্রয়", BdtFormatter.format(metrics.todaySales), colors.profit)
                        PlRow("(-) বিক্রিত পণ্যের খরচ (COGS)", BdtFormatter.format(metrics.todayCogs), colors.warning)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        PlRow("মোট লাভ (Gross Profit)", BdtFormatter.format(metrics.todayGrossProfit), colors.profit, bold = true)
                        PlRow("(-) পরিচালন খরচ", BdtFormatter.format(metrics.todayExpenses), colors.danger)
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        PlRow(
                            "নিট লাভ (Net Profit)",
                            BdtFormatter.format(metrics.todayNetProfit),
                            if (metrics.todayNetProfit >= 0) colors.profit else colors.danger,
                            bold = true
                        )
                    }
                }
            }

            item {
                SectionHeader("খরচের তালিকা (${expenses.size})")
            }

            if (expenses.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.MoneyOff,
                        title = "কোনো খরচ লিপিবদ্ধ নেই",
                        message = "'+' বাটনে ট্যাপ করে দোকান ভাড়া, বেতন, বিদ্যুৎ বা পরিবহন খরচ যোগ করুন।"
                    )
                }
            } else {
                items(expenses, key = { it.id }) { exp ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${ExpenseCategory.safeValueOf(exp.category).labelBn} • ${PaymentMethod.safeValueOf(exp.paymentMethod).labelBn}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DhakaTime.formatDateTimeBn(exp.epochMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = BdtFormatter.format(exp.amount),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.danger
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddExpense) {
        AddExpenseDialog(
            onDismiss = { showAddExpense = false },
            onSave = { t, c, a, m, n ->
                onAddExpense(t, c, a, m, n)
                showAddExpense = false
            }
        )
    }
}

@Composable
private fun PlRow(label: String, value: String, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall)
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall).copy(
                fontFamily = JetBrainsMonoFamily
            ),
            color = color
        )
    }
}

@Composable
private fun AddExpenseDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, amount: Double, method: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ExpenseCategory.TRANSPORT) }
    var amount by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("CASH") }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("নতুন পরিচালন খরচ", style = MaterialTheme.typography.titleLarge)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("খরচের বিবরণ *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Text("খাত", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelBn) })
                    }
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("টাকার পরিমাণ (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH" to "নগদ", "BKASH" to "বিকাশ", "BANK" to "ব্যাংক").forEach { (k, label) ->
                        FilterChip(selected = method == k, onClick = { method = k }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("মন্তব্য") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("বাতিল") }
                    Button(
                        onClick = { onSave(title, category.name, amount.toDoubleOrNull() ?: 0.0, method, notes) },
                        enabled = title.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.weight(1f)
                    ) { Text("সংরক্ষণ") }
                }
            }
        }
    }
}
