package com.example.data

import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.CategoryProfitRow
import com.example.model.CostingMethod
import com.example.model.DashboardMetrics
import com.example.model.PeriodProfitSummary
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.ProductProfitRow
import com.example.model.TxType
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object DhakaTime {
    val zone: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

    fun todayKey(nowMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = zone
        return sdf.format(Date(nowMillis))
    }

    fun monthKey(dateKey: String): String = dateKey.take(7) // YYYY-MM

    fun yearKey(dateKey: String): String = dateKey.take(4) // YYYY

    fun formatDateTimeBn(epochMillis: Long): String {
        if (epochMillis <= 0L) return "এইমাত্র"
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        sdf.timeZone = zone
        return sdf.format(Date(epochMillis))
    }

    fun formatDateBn(dateKey: String): String = dateKey.ifBlank { todayKey() }
}

object BdtFormatter {
    private val formatter = DecimalFormat("#,##0.##")

    fun format(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        val sign = if (safe < -0.004) "-" else ""
        return "${sign}৳ ${formatter.format(abs(safe))}"
    }

    fun formatPlain(amount: Double): String {
        val safe = if (amount.isNaN() || amount.isInfinite()) 0.0 else amount
        return formatter.format(safe)
    }
}

private data class CostLayer(
    var qty: Long,
    val unitCost: Double
)

data class TxCostComputation(
    val totalCogs: Double,
    val itemCosts: Map<String, Double>
)

/**
 * Pure inventory costing and P&L calculation engine.
 * Supports both FIFO and Weighted Average costing strictly on goods sold (COGS).
 * NEVER calculates profit as Sales minus Today's Purchases.
 */
object CostingEngine {

    fun computeSaleCogsPreview(
        products: List<Product>,
        transactions: List<BusinessTransaction>,
        method: CostingMethod,
        saleItems: List<Pair<String, Long>>
    ): TxCostComputation {
        val unitCosts = computeCurrentUnitCosts(products, transactions, method)
        val layersByProduct = buildRemainingLayers(products, transactions, method)

        var totalCogs = 0.0
        val costPerItem = mutableMapOf<String, Double>()

        for ((productId, qty) in saleItems) {
            if (qty <= 0L) continue
            val fallbackCost = unitCosts[productId]
                ?: products.firstOrNull { it.id == productId }?.purchaseCost
                ?: 0.0

            val lineCogs = when (method) {
                CostingMethod.FIFO -> {
                    val layers = layersByProduct[productId]?.toMutableList() ?: mutableListOf()
                    var needed = qty
                    var accCost = 0.0
                    var i = 0
                    while (needed > 0L && i < layers.size) {
                        val layer = layers[i]
                        if (layer.qty > 0L) {
                            val take = minOf(needed, layer.qty)
                            accCost += take * layer.unitCost
                            needed -= take
                        }
                        i++
                    }
                    if (needed > 0L) {
                        accCost += needed * fallbackCost
                    }
                    accCost
                }
                CostingMethod.WEIGHTED_AVG -> qty * fallbackCost
            }
            costPerItem[productId] = if (qty > 0L) lineCogs / qty else fallbackCost
            totalCogs += lineCogs
        }
        return TxCostComputation(totalCogs = totalCogs, itemCosts = costPerItem)
    }

    private fun buildRemainingLayers(
        products: List<Product>,
        transactions: List<BusinessTransaction>,
        method: CostingMethod
    ): Map<String, MutableList<CostLayer>> {
        val layersMap = mutableMapOf<String, MutableList<CostLayer>>()
        val avgCostMap = mutableMapOf<String, Double>()
        val qtyMap = mutableMapOf<String, Long>()

        for (p in products) {
            val initQty = p.openingStock.coerceAtLeast(0L)
            val initCost = p.purchaseCost.coerceAtLeast(0.0)
            val list = mutableListOf<CostLayer>()
            if (initQty > 0L) list.add(CostLayer(initQty, initCost))
            layersMap[p.id] = list
            avgCostMap[p.id] = initCost
            qtyMap[p.id] = initQty
        }

        val sortedTx = transactions.sortedWith(compareBy({ it.epochMillis }, { it.invoiceNo }))
        for (tx in sortedTx) {
            val type = TxType.safeValueOf(tx.txType)
            for (item in tx.items) {
                val pid = item.productId
                if (pid.isBlank() || item.quantity <= 0L) continue
                val layers = layersMap.getOrPut(pid) { mutableListOf() }
                val curQty = qtyMap[pid] ?: 0L
                val curAvg = avgCostMap[pid] ?: item.unitCost.coerceAtLeast(item.unitPrice)

                when (type) {
                    TxType.PURCHASE -> {
                        val unitCost = item.unitPrice.coerceAtLeast(0.0)
                        val newQty = curQty + item.quantity
                        val newAvg = if (newQty > 0L) ((curQty * curAvg) + (item.quantity * unitCost)) / newQty else unitCost
                        layers.add(CostLayer(item.quantity, unitCost))
                        qtyMap[pid] = newQty
                        avgCostMap[pid] = newAvg
                    }
                    TxType.PURCHASE_RETURN -> {
                        var rem = item.quantity
                        while (rem > 0L && layers.isNotEmpty()) {
                            val last = layers.last()
                            if (last.qty <= rem) {
                                rem -= last.qty
                                layers.removeAt(layers.lastIndex)
                            } else {
                                last.qty -= rem
                                rem = 0L
                            }
                        }
                        qtyMap[pid] = (curQty - item.quantity).coerceAtLeast(0L)
                    }
                    TxType.SALE -> {
                        if (method == CostingMethod.FIFO) {
                            var rem = item.quantity
                            while (rem > 0L && layers.isNotEmpty()) {
                                val first = layers.first()
                                if (first.qty <= rem) {
                                    rem -= first.qty
                                    layers.removeAt(0)
                                } else {
                                    first.qty -= rem
                                    rem = 0L
                                }
                            }
                        }
                        qtyMap[pid] = (curQty - item.quantity).coerceAtLeast(0L)
                    }
                    TxType.SALE_RETURN -> {
                        val unitCost = if (item.unitCost > 0.0) item.unitCost else curAvg
                        layers.add(0, CostLayer(item.quantity, unitCost))
                        qtyMap[pid] = curQty + item.quantity
                    }
                }
            }
        }
        return layersMap
    }

    fun computeCurrentUnitCosts(
        products: List<Product>,
        transactions: List<BusinessTransaction>,
        method: CostingMethod
    ): Map<String, Double> {
        val result = mutableMapOf<String, Double>()
        val layersByProduct = mutableMapOf<String, MutableList<CostLayer>>()
        val avgCostMap = mutableMapOf<String, Double>()
        val qtyMap = mutableMapOf<String, Long>()

        for (p in products) {
            val initQty = p.openingStock.coerceAtLeast(0L)
            val initCost = p.purchaseCost.coerceAtLeast(0.0)
            val list = mutableListOf<CostLayer>()
            if (initQty > 0L) list.add(CostLayer(initQty, initCost))
            layersByProduct[p.id] = list
            avgCostMap[p.id] = initCost
            qtyMap[p.id] = initQty
        }

        val sortedTx = transactions.sortedWith(compareBy({ it.epochMillis }, { it.invoiceNo }))
        for (tx in sortedTx) {
            val type = TxType.safeValueOf(tx.txType)
            for (item in tx.items) {
                val pid = item.productId
                if (pid.isBlank() || item.quantity <= 0L) continue
                val layers = layersByProduct.getOrPut(pid) { mutableListOf() }
                val curQty = qtyMap[pid] ?: 0L
                val curAvg = avgCostMap[pid] ?: item.unitPrice

                when (type) {
                    TxType.PURCHASE -> {
                        val unitCost = item.unitPrice.coerceAtLeast(0.0)
                        val newQty = curQty + item.quantity
                        val newAvg = if (newQty > 0L) ((curQty * curAvg) + (item.quantity * unitCost)) / newQty else unitCost
                        layers.add(CostLayer(item.quantity, unitCost))
                        qtyMap[pid] = newQty
                        avgCostMap[pid] = newAvg
                    }
                    TxType.PURCHASE_RETURN -> {
                        var rem = item.quantity
                        while (rem > 0L && layers.isNotEmpty()) {
                            val last = layers.last()
                            if (last.qty <= rem) {
                                rem -= last.qty
                                layers.removeAt(layers.lastIndex)
                            } else {
                                last.qty -= rem
                                rem = 0L
                            }
                        }
                        qtyMap[pid] = (curQty - item.quantity).coerceAtLeast(0L)
                    }
                    TxType.SALE -> {
                        if (method == CostingMethod.FIFO) {
                            var rem = item.quantity
                            while (rem > 0L && layers.isNotEmpty()) {
                                val first = layers.first()
                                if (first.qty <= rem) {
                                    rem -= first.qty
                                    layers.removeAt(0)
                                } else {
                                    first.qty -= rem
                                    rem = 0L
                                }
                            }
                        }
                        qtyMap[pid] = (curQty - item.quantity).coerceAtLeast(0L)
                    }
                    TxType.SALE_RETURN -> {
                        val unitCost = if (item.unitCost > 0.0) item.unitCost else curAvg
                        layers.add(0, CostLayer(item.quantity, unitCost))
                        qtyMap[pid] = curQty + item.quantity
                    }
                }
            }
        }

        for (p in products) {
            result[p.id] = when (method) {
                CostingMethod.FIFO -> {
                    val layers = layersByProduct[p.id]
                    val totalQty = layers?.sumOf { it.qty } ?: 0L
                    val totalVal = layers?.sumOf { it.qty * it.unitCost } ?: 0.0
                    if (totalQty > 0L) totalVal / totalQty else p.purchaseCost
                }
                CostingMethod.WEIGHTED_AVG -> avgCostMap[p.id] ?: p.purchaseCost
            }
        }
        return result
    }

    /**
     * Recomputes exact COGS & Gross Profit for every transaction chronologically
     * using the configured FIFO or Weighted-Average costing method.
     */
    fun computeDashboardMetrics(
        snapshot: BusinessSnapshot,
        todayKey: String = DhakaTime.todayKey()
    ): DashboardMetrics {
        val method = CostingMethod.safeValueOf(snapshot.settings.costingMethod)
        val productMap = snapshot.products.associateBy { it.id }

        val layersMap = mutableMapOf<String, MutableList<CostLayer>>()
        val avgCostMap = mutableMapOf<String, Double>()
        val qtyMap = mutableMapOf<String, Long>()

        for (p in snapshot.products) {
            val initQty = p.openingStock.coerceAtLeast(0L)
            val initCost = p.purchaseCost.coerceAtLeast(0.0)
            val list = mutableListOf<CostLayer>()
            if (initQty > 0L) list.add(CostLayer(initQty, initCost))
            layersMap[p.id] = list
            avgCostMap[p.id] = initCost
            qtyMap[p.id] = initQty
        }

        val sortedTx = snapshot.transactions.sortedWith(compareBy({ it.epochMillis }, { it.invoiceNo }))
        val txCogsMap = mutableMapOf<String, Double>()
        val txGrossMap = mutableMapOf<String, Double>()

        val productQtySold = mutableMapOf<String, Long>()
        val productRevenue = mutableMapOf<String, Double>()
        val productCogs = mutableMapOf<String, Double>()

        for (tx in sortedTx) {
            val type = TxType.safeValueOf(tx.txType)
            val discountRatio = if (tx.subtotal > 0.0) (tx.totalAmount / tx.subtotal).coerceIn(0.0, 1.0) else 1.0
            var txCogs = 0.0

            for (item in tx.items) {
                val pid = item.productId
                val qty = item.quantity.coerceAtLeast(0L)
                if (qty <= 0L) continue
                val layers = layersMap.getOrPut(pid) { mutableListOf() }
                val curQty = qtyMap[pid] ?: 0L
                val fallbackCost = productMap[pid]?.purchaseCost ?: item.unitCost
                val curAvg = avgCostMap[pid] ?: fallbackCost

                when (type) {
                    TxType.PURCHASE -> {
                        val unitCost = item.unitPrice.coerceAtLeast(0.0)
                        val newQty = curQty + qty
                        val newAvg = if (newQty > 0L) ((curQty * curAvg) + (qty * unitCost)) / newQty else unitCost
                        layers.add(CostLayer(qty, unitCost))
                        qtyMap[pid] = newQty
                        avgCostMap[pid] = newAvg
                    }
                    TxType.PURCHASE_RETURN -> {
                        var rem = qty
                        while (rem > 0L && layers.isNotEmpty()) {
                            val last = layers.last()
                            if (last.qty <= rem) {
                                rem -= last.qty
                                layers.removeAt(layers.lastIndex)
                            } else {
                                last.qty -= rem
                                rem = 0L
                            }
                        }
                        qtyMap[pid] = (curQty - qty).coerceAtLeast(0L)
                    }
                    TxType.SALE -> {
                        val itemCogs = when (method) {
                            CostingMethod.FIFO -> {
                                var rem = qty
                                var cost = 0.0
                                while (rem > 0L && layers.isNotEmpty()) {
                                    val first = layers.first()
                                    val take = minOf(rem, first.qty)
                                    cost += take * first.unitCost
                                    first.qty -= take
                                    if (first.qty <= 0L) layers.removeAt(0)
                                    rem -= take
                                }
                                if (rem > 0L) cost += rem * curAvg
                                cost
                            }
                            CostingMethod.WEIGHTED_AVG -> qty * curAvg
                        }
                        qtyMap[pid] = (curQty - qty).coerceAtLeast(0L)
                        txCogs += itemCogs
                        val netLineRevenue = item.lineTotal * discountRatio
                        productQtySold[pid] = (productQtySold[pid] ?: 0L) + qty
                        productRevenue[pid] = (productRevenue[pid] ?: 0.0) + netLineRevenue
                        productCogs[pid] = (productCogs[pid] ?: 0.0) + itemCogs
                    }
                    TxType.SALE_RETURN -> {
                        val unitCost = if (item.unitCost > 0.0) item.unitCost else curAvg
                        val itemCogs = qty * unitCost
                        layers.add(0, CostLayer(qty, unitCost))
                        qtyMap[pid] = curQty + qty
                        txCogs -= itemCogs
                        val netLineRevenue = item.lineTotal * discountRatio
                        productQtySold[pid] = (productQtySold[pid] ?: 0L) - qty
                        productRevenue[pid] = (productRevenue[pid] ?: 0.0) - netLineRevenue
                        productCogs[pid] = (productCogs[pid] ?: 0.0) - itemCogs
                    }
                }
            }

            txCogsMap[tx.id] = txCogs
            txGrossMap[tx.id] = when (type) {
                TxType.SALE -> tx.totalAmount - txCogs
                TxType.SALE_RETURN -> -(tx.totalAmount + txCogs)
                else -> 0.0
            }
        }

        val unitCostMap = mutableMapOf<String, Double>()
        var inventoryValue = 0.0
        for (p in snapshot.products) {
            val stock = p.currentStock.coerceAtLeast(0L)
            val layers = layersMap[p.id]
            val unitCost = when (method) {
                CostingMethod.FIFO -> {
                    val layerQty = layers?.sumOf { it.qty } ?: 0L
                    val layerVal = layers?.sumOf { it.qty * it.unitCost } ?: 0.0
                    if (layerQty > 0L) layerVal / layerQty else p.purchaseCost
                }
                CostingMethod.WEIGHTED_AVG -> avgCostMap[p.id] ?: p.purchaseCost
            }
            unitCostMap[p.id] = unitCost
            inventoryValue += stock * unitCost
        }

        fun buildPeriodSummary(label: String, matcher: (String) -> Boolean): PeriodProfitSummary {
            var sales = 0.0
            var purchases = 0.0
            var cogs = 0.0
            var gross = 0.0
            for (tx in snapshot.transactions) {
                if (!matcher(tx.dateKey)) continue
                when (TxType.safeValueOf(tx.txType)) {
                    TxType.SALE -> {
                        sales += tx.totalAmount
                        cogs += txCogsMap[tx.id] ?: tx.cogsAmount
                        gross += txGrossMap[tx.id] ?: tx.grossProfit
                    }
                    TxType.SALE_RETURN -> {
                        sales -= tx.totalAmount
                        cogs += txCogsMap[tx.id] ?: -tx.cogsAmount
                        gross += txGrossMap[tx.id] ?: -tx.grossProfit
                    }
                    TxType.PURCHASE -> purchases += tx.totalAmount
                    TxType.PURCHASE_RETURN -> purchases -= tx.totalAmount
                }
            }
            val expenses = snapshot.expenses.filter { matcher(it.dateKey) }.sumOf { it.amount }
            return PeriodProfitSummary(
                label = label,
                sales = sales,
                purchases = purchases,
                cogs = cogs,
                grossProfit = gross,
                expenses = expenses,
                netProfit = gross - expenses
            )
        }

        val todaySummary = buildPeriodSummary("আজকের হিসাব") { it == todayKey }
        val thisMonth = DhakaTime.monthKey(todayKey)
        val monthlySummary = buildPeriodSummary("চলতি মাস ($thisMonth)") { it.startsWith(thisMonth) }
        val thisYear = DhakaTime.yearKey(todayKey)
        val yearlySummary = buildPeriodSummary("চলতি বছর ($thisYear)") { it.startsWith(thisYear) }

        val cashInFromTx = snapshot.transactions
            .filter { it.dateKey == todayKey }
            .sumOf {
                when (TxType.safeValueOf(it.txType)) {
                    TxType.SALE, TxType.PURCHASE_RETURN -> it.paidAmount
                    else -> 0.0
                }
            }
        val cashOutFromTx = snapshot.transactions
            .filter { it.dateKey == todayKey }
            .sumOf {
                when (TxType.safeValueOf(it.txType)) {
                    TxType.PURCHASE, TxType.SALE_RETURN -> it.paidAmount
                    else -> 0.0
                }
            }
        val cashInPayments = snapshot.payments.filter { it.dateKey == todayKey && it.direction == "IN" }.sumOf { it.amount }
        val cashOutPayments = snapshot.payments.filter { it.dateKey == todayKey && it.direction == "OUT" }.sumOf { it.amount }

        val customerReceivables = snapshot.parties
            .filter { it.partyType == "CUSTOMER" && it.balanceDue > 0.0 }
            .sumOf { it.balanceDue }
        val supplierPayables = snapshot.parties
            .filter { it.partyType == "SUPPLIER" && it.balanceDue > 0.0 }
            .sumOf { it.balanceDue }

        val productProfits = snapshot.products.map { p ->
            val rev = productRevenue[p.id] ?: 0.0
            val cogs = productCogs[p.id] ?: 0.0
            val uCost = unitCostMap[p.id] ?: p.purchaseCost
            ProductProfitRow(
                productId = p.id,
                name = p.name,
                sku = p.sku,
                category = ProductCategory.safeValueOf(p.category),
                brand = p.brand,
                qtySold = productQtySold[p.id] ?: 0L,
                revenue = rev,
                cogs = cogs,
                grossProfit = rev - cogs,
                remainingStock = p.currentStock,
                inventoryValue = p.currentStock.coerceAtLeast(0L) * uCost,
                unitCost = uCost
            )
        }.sortedByDescending { it.grossProfit }

        val categoryProfits = ProductCategory.entries.map { cat ->
            val rows = productProfits.filter { it.category == cat }
            CategoryProfitRow(
                category = cat,
                qtySold = rows.sumOf { it.qtySold },
                revenue = rows.sumOf { it.revenue },
                cogs = rows.sumOf { it.cogs },
                grossProfit = rows.sumOf { it.grossProfit }
            )
        }

        val lowStockCount = snapshot.products.count { it.currentStock <= it.minStock }

        return DashboardMetrics(
            todayKey = todayKey,
            todaySales = todaySummary.sales,
            todayPurchases = todaySummary.purchases,
            todayCogs = todaySummary.cogs,
            todayGrossProfit = todaySummary.grossProfit,
            todayExpenses = todaySummary.expenses,
            todayNetProfit = todaySummary.netProfit,
            cashInToday = cashInFromTx + cashInPayments,
            cashOutToday = cashOutFromTx + cashOutPayments,
            customerReceivables = customerReceivables,
            supplierPayables = supplierPayables,
            inventoryValue = inventoryValue,
            lowStockCount = lowStockCount,
            totalProducts = snapshot.products.size,
            monthlyProfit = monthlySummary,
            yearlyProfit = yearlySummary,
            categoryProfits = categoryProfits,
            productProfits = productProfits,
            unitCostMap = unitCostMap
        )
    }
}
