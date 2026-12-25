package com.example.model

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainNavTab(val route: String, val labelBn: String) {
    DASHBOARD("dashboard", "ড্যাশবোর্ড"),
    PRODUCTS("products", "পণ্য"),
    SALES("sales", "বিক্রয়"),
    FINANCE("finance", "হিসাব"),
    MORE("more", "আরও")
}

enum class SecondaryScreen(val route: String, val titleBn: String) {
    NONE("none", ""),
    PURCHASES("purchases", "ক্রয় ও স্টক ইন"),
    ACCOUNTS("accounts", "কাস্টমার ও সাপ্লায়ার"),
    INVOICES("invoices", "ইনভয়েস ও চালান"),
    REPORTS("reports", "লাভ-ক্ষতি রিপোর্ট"),
    EMPLOYEES("employees", "কর্মচারী ও অনুমতি"),
    SETTINGS("settings", "সেটিংস ও ব্যাকআপ"),
    AUDIT_LOGS("audit_logs", "অডিট লগ"),
    DEPLOY_GUIDE("deploy_guide", "ডিপ্লয় ও APK নির্দেশিকা")
}

data class CartLine(
    val product: Product,
    val quantity: Long = 1L,
    val unitPrice: Double = product.sellingPrice
) {
    val lineTotal: Double get() = quantity * unitPrice
}

data class ProductProfitRow(
    val productId: String,
    val name: String,
    val sku: String,
    val category: ProductCategory,
    val brand: String,
    val qtySold: Long,
    val revenue: Double,
    val cogs: Double,
    val grossProfit: Double,
    val remainingStock: Long,
    val inventoryValue: Double,
    val unitCost: Double
)

data class CategoryProfitRow(
    val category: ProductCategory,
    val qtySold: Long,
    val revenue: Double,
    val cogs: Double,
    val grossProfit: Double
)

data class PeriodProfitSummary(
    val label: String,
    val sales: Double,
    val purchases: Double,
    val cogs: Double,
    val grossProfit: Double,
    val expenses: Double,
    val netProfit: Double
)

data class DashboardMetrics(
    val todayKey: String,
    val todaySales: Double,
    val todayPurchases: Double,
    val todayCogs: Double,
    val todayGrossProfit: Double,
    val todayExpenses: Double,
    val todayNetProfit: Double,
    val cashInToday: Double,
    val cashOutToday: Double,
    val customerReceivables: Double,
    val supplierPayables: Double,
    val inventoryValue: Double,
    val lowStockCount: Int,
    val totalProducts: Int,
    val monthlyProfit: PeriodProfitSummary,
    val yearlyProfit: PeriodProfitSummary,
    val categoryProfits: List<CategoryProfitRow>,
    val productProfits: List<ProductProfitRow>,
    val unitCostMap: Map<String, Double>
)

data class BusinessSnapshot(
    val products: List<Product> = emptyList(),
    val parties: List<Party> = emptyList(),
    val transactions: List<BusinessTransaction> = emptyList(),
    val payments: List<PaymentRecord> = emptyList(),
    val expenses: List<Expense> = emptyList(),
    val employees: List<Employee> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val settings: BusinessSettings = BusinessSettings()
)
