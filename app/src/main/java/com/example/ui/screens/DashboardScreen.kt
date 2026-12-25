package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BdtFormatter
import com.example.data.DhakaTime
import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.CostingMethod
import com.example.model.DashboardMetrics
import com.example.model.TxType
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun DashboardScreen(
    snapshot: BusinessSnapshot,
    metrics: DashboardMetrics,
    onQuickSale: () -> Unit,
    onQuickPurchase: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenLowStock: () -> Unit,
    onTransactionClick: (BusinessTransaction) -> Unit
) {
    val colors = LocalMaishaColors.current
    val method = CostingMethod.safeValueOf(snapshot.settings.costingMethod)
    val lowStockItems = snapshot.products.filter { it.currentStock <= it.minStock }
    val recentTx = snapshot.transactions.take(6)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Net Profit Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 3.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colors.navyHero, colors.navyHeroEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "আজকের নিট লাভ (${metrics.todayKey})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFCBD5E1)
                                )
                                Text(
                                    text = BdtFormatter.format(metrics.todayNetProfit),
                                    style = MaterialTheme.typography.displaySmall.copy(
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (metrics.todayNetProfit >= 0) Color(0xFF34D399) else Color(0xFFFCA5A5)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x33F59E0B)
                            ) {
                                Text(
                                    text = method.name,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = Color(0xFFFBBF24),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HeroStat("মোট লাভ (COGS)", BdtFormatter.format(metrics.todayGrossProfit), Modifier.weight(1f))
                            HeroStat("পরিচালন খরচ", BdtFormatter.format(metrics.todayExpenses), Modifier.weight(1f))
                            HeroStat("ইনভেন্টরি মূল্য", BdtFormatter.format(metrics.inventoryValue), Modifier.weight(1f))
                        }

                        Text(
                            text = "লাভের সূত্র: বিক্রয় − বিক্রিত পণ্যের খরচ (COGS) − পরিচালন খরচ (আজকের ক্রয় বাদ নয়)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE2E8F0).copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Quick Action Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onQuickSale,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_sale_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.profit)
                ) {
                    Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন বিক্রয়", style = MaterialTheme.typography.labelLarge)
                }
                Button(
                    onClick = onQuickPurchase,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("quick_purchase_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Icon(Icons.Outlined.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("নতুন ক্রয়", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // KPI Grid Row 1: Today's Sales & Purchases
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "আজকের বিক্রয়",
                    value = BdtFormatter.format(metrics.todaySales),
                    subtitle = "ক্যাশ ইন: ${BdtFormatter.format(metrics.cashInToday)}",
                    icon = Icons.Outlined.TrendingUp,
                    accentColor = colors.profit,
                    containerColor = colors.profitContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onQuickSale
                )
                MetricCard(
                    title = "আজকের ক্রয়",
                    value = BdtFormatter.format(metrics.todayPurchases),
                    subtitle = "ক্যাশ আউট: ${BdtFormatter.format(metrics.cashOutToday)}",
                    icon = Icons.Outlined.ShoppingBag,
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onQuickPurchase
                )
            }
        }

        // KPI Grid Row 2: Gross Profit (COGS) & Operating Expenses
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "বিক্রিত পণ্যের খরচ",
                    value = BdtFormatter.format(metrics.todayCogs),
                    subtitle = "পদ্ধতি: ${method.name}",
                    icon = Icons.Outlined.Assessment,
                    accentColor = colors.warning,
                    containerColor = colors.warningContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReports
                )
                MetricCard(
                    title = "মাসিক নিট লাভ",
                    value = BdtFormatter.format(metrics.monthlyProfit.netProfit),
                    subtitle = "বিক্রয়: ${BdtFormatter.format(metrics.monthlyProfit.sales)}",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    accentColor = if (metrics.monthlyProfit.netProfit >= 0) colors.profit else colors.danger,
                    containerColor = if (metrics.monthlyProfit.netProfit >= 0) colors.profitContainer else colors.dangerContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenReports
                )
            }
        }

        // KPI Grid Row 3: Receivables & Payables
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    title = "কাস্টমার পাওনা (বাকি)",
                    value = BdtFormatter.format(metrics.customerReceivables),
                    subtitle = "আদায় করতে ট্যাপ করুন",
                    icon = Icons.Outlined.ArrowDownward,
                    accentColor = colors.warning,
                    containerColor = colors.warningContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAccounts
                )
                MetricCard(
                    title = "সাপ্লায়ার দেনা",
                    value = BdtFormatter.format(metrics.supplierPayables),
                    subtitle = "পরিশোধ করতে ট্যাপ করুন",
                    icon = Icons.Outlined.ArrowUpward,
                    accentColor = colors.danger,
                    containerColor = colors.dangerContainer,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenAccounts
                )
            }
        }

        // Low stock alert banner
        if (lowStockItems.isNotEmpty()) {
            item {
                Surface(
                    onClick = onOpenLowStock,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.warningContainer
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = "কম স্টক সতর্কতা",
                            tint = colors.onWarningContainer,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "কম স্টক সতর্কতা (${lowStockItems.size} টি পণ্য)",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.onWarningContainer
                            )
                            Text(
                                text = lowStockItems.take(2).joinToString(" • ") { "${it.name} (${it.currentStock})" },
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onWarningContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "দেখুন",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onWarningContainer
                        )
                    }
                }
            }
        }

        // Recent Transactions
        item {
            SectionHeader(
                title = "সাম্প্রতিক লেনদেন",
                actionText = "সব রিপোর্ট",
                onActionClick = onOpenReports
            )
        }

        if (recentTx.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.ReceiptLong,
                    title = "কোনো লেনদেন নেই",
                    message = "প্রথম বিক্রয় বা ক্রয় ইনভয়েস তৈরি করলে এখানে দেখা যাবে।"
                )
            }
        } else {
            items(recentTx, key = { it.id }) { tx ->
                val type = TxType.safeValueOf(tx.txType)
                val isSale = type == TxType.SALE || type == TxType.PURCHASE_RETURN
                Surface(
                    onClick = { onTransactionClick(tx) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = tx.invoiceNo,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                StatusPill(
                                    label = type.labelBn,
                                    bg = if (isSale) colors.profitContainer else MaterialTheme.colorScheme.primaryContainer,
                                    fg = if (isSale) colors.onProfitContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = tx.partyName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = DhakaTime.formatDateTimeBn(tx.epochMillis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = BdtFormatter.format(tx.totalAmount),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = if (isSale) colors.profit else MaterialTheme.colorScheme.onSurface
                            )
                            if (tx.dueAmount > 0.0) {
                                Text(
                                    text = "বাকি: ${BdtFormatter.format(tx.dueAmount)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.danger
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun HeroStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCBD5E1),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
