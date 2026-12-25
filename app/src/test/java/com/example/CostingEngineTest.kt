package com.example

import com.example.data.CostingEngine
import com.example.model.BusinessSettings
import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.CostingMethod
import com.example.model.Expense
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.TxLineItem
import com.example.model.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CostingEngineTest {

    @Test
    fun fifo_and_weighted_average_profit_never_subtract_todays_purchases() {
        val today = "2026-12-25"
        val product = Product(
            id = "p1",
            name = "Dunlop Tyre",
            sku = "DN-1",
            category = ProductCategory.TIRE.name,
            brand = "DUNLOP",
            openingStock = 2L,
            currentStock = 3L,
            minStock = 2L,
            purchaseCost = 5000.0,
            sellingPrice = 7000.0
        )

        // Purchase 4 units today at 6000 each = 24,000 (way more than today's sales!)
        val purchaseToday = BusinessTransaction(
            id = "tx_p",
            txType = TxType.PURCHASE.name,
            invoiceNo = "MTB-P-1",
            dateKey = today,
            epochMillis = 1000L,
            items = listOf(TxLineItem("p1", "Dunlop Tyre", "DN-1", ProductCategory.TIRE.name, "DUNLOP", "পিস", 4L, 6000.0, 6000.0, 24000.0)),
            subtotal = 24000.0,
            totalAmount = 24000.0,
            paidAmount = 24000.0
        )

        // Sell 3 units today at 7000 each = 21,000
        val saleToday = BusinessTransaction(
            id = "tx_s",
            txType = TxType.SALE.name,
            invoiceNo = "MTB-S-1",
            dateKey = today,
            epochMillis = 2000L,
            items = listOf(TxLineItem("p1", "Dunlop Tyre", "DN-1", ProductCategory.TIRE.name, "DUNLOP", "পিস", 3L, 7000.0, 5000.0, 21000.0)),
            subtotal = 21000.0,
            totalAmount = 21000.0,
            paidAmount = 21000.0
        )

        val expenseToday = Expense(
            id = "e1",
            title = "ভাড়া",
            amount = 500.0,
            dateKey = today,
            epochMillis = 2500L
        )

        // FIFO: 2 @ 5000 + 1 @ 6000 = 16,000 COGS -> Gross = 5,000 -> Net = 4,500
        val fifoSnap = BusinessSnapshot(
            products = listOf(product),
            transactions = listOf(purchaseToday, saleToday),
            expenses = listOf(expenseToday),
            settings = BusinessSettings(costingMethod = CostingMethod.FIFO.name)
        )
        val fifoMetrics = CostingEngine.computeDashboardMetrics(fifoSnap, today)
        assertEquals(21000.0, fifoMetrics.todaySales, 0.01)
        assertEquals(24000.0, fifoMetrics.todayPurchases, 0.01)
        assertEquals(16000.0, fifoMetrics.todayCogs, 0.01)
        assertEquals(5000.0, fifoMetrics.todayGrossProfit, 0.01)
        assertEquals(4500.0, fifoMetrics.todayNetProfit, 0.01)
        assertTrue(fifoMetrics.todayNetProfit > 0.0) // NOT 21000 - 24000 = -3000!

        // WEIGHTED AVG: (2*5000 + 4*6000)/6 = 34000/6 = 5666.6667 -> 3 units COGS = 17,000 -> Gross = 4,000 -> Net = 3,500
        val avgSnap = fifoSnap.copy(settings = BusinessSettings(costingMethod = CostingMethod.WEIGHTED_AVG.name))
        val avgMetrics = CostingEngine.computeDashboardMetrics(avgSnap, today)
        assertEquals(17000.0, avgMetrics.todayCogs, 0.05)
        assertEquals(4000.0, avgMetrics.todayGrossProfit, 0.05)
        assertEquals(3500.0, avgMetrics.todayNetProfit, 0.05)
    }

    @Test
    fun receivables_payables_and_low_stock_computed_accurately() {
        val snap = BusinessSnapshot(
            products = listOf(
                Product(id = "a", currentStock = 1L, minStock = 3L, purchaseCost = 100.0, openingStock = 1L),
                Product(id = "b", currentStock = 10L, minStock = 2L, purchaseCost = 200.0, openingStock = 10L)
            ),
            parties = listOf(
                Party(id = "c1", partyType = PartyType.CUSTOMER.name, balanceDue = 12000.0),
                Party(id = "s1", partyType = PartyType.SUPPLIER.name, balanceDue = 35000.0)
            )
        )
        val m = CostingEngine.computeDashboardMetrics(snap, "2026-12-25")
        assertEquals(1, m.lowStockCount)
        assertEquals(12000.0, m.customerReceivables, 0.01)
        assertEquals(35000.0, m.supplierPayables, 0.01)
        assertEquals(2100.0, m.inventoryValue, 0.01)
    }
}
