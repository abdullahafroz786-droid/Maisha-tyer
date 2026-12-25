package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BdtFormatter
import com.example.model.CostingMethod
import com.example.model.DashboardMetrics
import com.example.model.PeriodProfitSummary
import com.example.ui.components.BrandChipBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun ReportsScreen(
    metrics: DashboardMetrics,
    costingMethod: CostingMethod
) {
    val colors = LocalMaishaColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Periods, 1=Category, 2=Product

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "সক্রিয় কস্টিং মেথড: ${costingMethod.labelBn}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("দৈনিক/মাসিক/বার্ষিক") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("ক্যাটাগরি") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("পণ্য অনুযায়ী") })
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        PeriodCard(
                            PeriodProfitSummary(
                                label = "দৈনিক লাভ (${metrics.todayKey})",
                                sales = metrics.todaySales,
                                purchases = metrics.todayPurchases,
                                cogs = metrics.todayCogs,
                                grossProfit = metrics.todayGrossProfit,
                                expenses = metrics.todayExpenses,
                                netProfit = metrics.todayNetProfit
                            )
                        )
                    }
                    item { PeriodCard(metrics.monthlyProfit) }
                    item { PeriodCard(metrics.yearlyProfit) }
                }
                1 -> {
                    val maxProfit = (metrics.categoryProfits.maxOfOrNull { kotlin.math.abs(it.grossProfit) } ?: 1.0).coerceAtLeast(1.0)
                    items(metrics.categoryProfits) { row ->
                        val ratio = (kotlin.math.abs(row.grossProfit) / maxProfit).toFloat().coerceIn(0.05f, 1f)
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(row.category.labelBn, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = BdtFormatter.format(row.grossProfit),
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                        color = if (row.grossProfit >= 0) colors.profit else colors.danger
                                    )
                                }
                                Text(
                                    text = "বিক্রয় সংখ্যা: ${row.qtySold} • আয়: ${BdtFormatter.format(row.revenue)} • COGS: ${BdtFormatter.format(row.cogs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (row.revenue > 0.0) ratio else 0f)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (row.grossProfit >= 0) colors.profit else colors.danger)
                                    )
                                }
                            }
                        }
                    }
                }
                else -> {
                    items(metrics.productProfits, key = { it.productId }) { row ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            BrandChipBadge(row.brand)
                                            Text(row.category.labelBn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(row.name, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = BdtFormatter.format(row.grossProfit),
                                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                            color = if (row.grossProfit >= 0) colors.profit else colors.danger
                                        )
                                        Text("মোট লাভ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("বিক্রি: ${row.qtySold} • আয়: ${BdtFormatter.format(row.revenue)}", style = MaterialTheme.typography.labelSmall)
                                    Text("স্টক মূল্য: ${BdtFormatter.format(row.inventoryValue)}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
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
private fun PeriodCard(summary: PeriodProfitSummary) {
    val colors = LocalMaishaColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(summary.label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            ReportRow("মোট বিক্রয়", BdtFormatter.format(summary.sales), colors.profit)
            ReportRow("মোট ক্রয় (তথ্য)", BdtFormatter.format(summary.purchases), MaterialTheme.colorScheme.onSurfaceVariant)
            ReportRow("(-) বিক্রিত পণ্যের খরচ (COGS)", BdtFormatter.format(summary.cogs), colors.warning)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            ReportRow("মোট লাভ (Gross Profit)", BdtFormatter.format(summary.grossProfit), colors.profit, bold = true)
            ReportRow("(-) পরিচালন খরচ", BdtFormatter.format(summary.expenses), colors.danger)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            ReportRow(
                "নিট লাভ (Net Profit)",
                BdtFormatter.format(summary.netProfit),
                if (summary.netProfit >= 0) colors.profit else colors.danger,
                bold = true
            )
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String, color: androidx.compose.ui.graphics.Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall)
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall).copy(fontFamily = JetBrainsMonoFamily),
            color = color
        )
    }
}
