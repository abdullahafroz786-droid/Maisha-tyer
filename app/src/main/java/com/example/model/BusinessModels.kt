package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class ProductCategory(val labelBn: String) {
    TIRE("টায়ার"),
    BATTERY("ব্যাটারী"),
    ENGINE_OIL("ইঞ্জিন অয়েল / মবিল"),
    OTHER("অন্যান্য পণ্য");

    companion object {
        fun safeValueOf(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

val STANDARD_BRANDS = listOf(
    "DUNLOP",
    "YOKOHAMA",
    "BRIDGESTONE",
    "LUCAS",
    "VOLVO",
    "HAMKO",
    "অন্যান্য"
)

enum class CostingMethod(val labelBn: String, val descBn: String) {
    FIFO("FIFO (আগে কেনা আগে বিক্রি)", "পুরোনো ক্রয় মূল্যে আগে বিক্রিত পণ্যের খরচ (COGS) হিসাব হয়।"),
    WEIGHTED_AVG("গড় মূল্য (Weighted Average)", "সব ব্যাচের মোট ক্রয় মূল্যকে মোট স্টক দিয়ে ভাগ করে গড় খরচ হিসাব হয়।");

    companion object {
        fun safeValueOf(raw: String?): CostingMethod =
            entries.firstOrNull { it.name == raw } ?: FIFO
    }
}

enum class TxType(val labelBn: String) {
    SALE("বিক্রয়"),
    PURCHASE("ক্রয়"),
    SALE_RETURN("বিক্রয় ফেরত"),
    PURCHASE_RETURN("ক্রয় ফেরত");

    companion object {
        fun safeValueOf(raw: String?): TxType =
            entries.firstOrNull { it.name == raw } ?: SALE
    }
}

enum class PaymentMethod(val labelBn: String) {
    CASH("নগদ"),
    BKASH("বিকাশ"),
    NAGAD("নগদ (মোবাইল)"),
    BANK("ব্যাংক"),
    CREDIT("বাকি"),
    MIXED("মিশ্র");

    companion object {
        fun safeValueOf(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: CASH
    }
}

enum class TxStatus(val labelBn: String) {
    PAID("পরিশোধিত"),
    PARTIAL("আংশিক পরিশোধ"),
    DUE("বাকি"),
    RETURNED("ফেরত");

    companion object {
        fun safeValueOf(raw: String?): TxStatus =
            entries.firstOrNull { it.name == raw } ?: PAID
    }
}

enum class PartyType(val labelBn: String) {
    CUSTOMER("কাস্টমার"),
    SUPPLIER("সাপ্লায়ার");

    companion object {
        fun safeValueOf(raw: String?): PartyType =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class ExpenseCategory(val labelBn: String) {
    RENT("দোকান ভাড়া"),
    SALARY("কর্মচারী বেতন"),
    ELECTRICITY("বিদ্যুৎ বিল"),
    TRANSPORT("পরিবহন / ভাড়া"),
    MAINTENANCE("মেরামত ও রক্ষণাবেক্ষণ"),
    TEA_SNACKS("চা-নাস্তা / আপ্যায়ন"),
    OTHER("অন্যান্য খরচ");

    companion object {
        fun safeValueOf(raw: String?): ExpenseCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

enum class EmployeeRole(val labelBn: String, val defaultPermissions: List<String>) {
    ADMIN("অ্যাডমিন (MAISHA-ADMIN)", AppPermission.entries.map { it.name }),
    MANAGER("ম্যানেজার", listOf("DASHBOARD", "PRODUCTS", "SALES", "PURCHASES", "ACCOUNTS", "FINANCE", "REPORTS")),
    CASHIER("ক্যাশিয়ার", listOf("DASHBOARD", "PRODUCTS", "SALES", "ACCOUNTS")),
    INVENTORY_CLERK("স্টক রক্ষক", listOf("DASHBOARD", "PRODUCTS", "PURCHASES")),
    ACCOUNTANT("হিসাবরক্ষক", listOf("DASHBOARD", "ACCOUNTS", "FINANCE", "REPORTS"));

    companion object {
        fun safeValueOf(raw: String?): EmployeeRole =
            entries.firstOrNull { it.name == raw } ?: CASHIER
    }
}

enum class AppPermission(val labelBn: String) {
    DASHBOARD("ড্যাশবোর্ড"),
    PRODUCTS("পণ্য ও স্টক"),
    SALES("বিক্রয় ও ইনভয়েস"),
    PURCHASES("ক্রয় ও স্টক ইন"),
    ACCOUNTS("কাস্টমার ও সাপ্লায়ার হিসাব"),
    FINANCE("ক্যাশবুক ও খরচ"),
    REPORTS("লাভ-ক্ষতি রিপোর্ট"),
    EMPLOYEES("কর্মচারী ও অনুমতি"),
    SETTINGS("সেটিংস ও ব্যাকআপ"),
    AUDIT_LOGS("অডিট লগ")
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sku: String = "",
    val barcode: String = "",
    val category: String = ProductCategory.TIRE.name,
    val brand: String = "DUNLOP",
    val model: String = "",
    val size: String = "",
    val unit: String = "পিস",
    val dealerPrice: Double = 0.0,
    val mrp: Double = 0.0,
    val sellingPrice: Double = 0.0,
    val purchaseCost: Double = 0.0,
    val openingStock: Long = 0L,
    val currentStock: Long = 0L,
    val minStock: Long = 2L,
    val supplierId: String = "",
    val supplierName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("name", name.trim().take(120))
        put("sku", sku.trim().take(64))
        if (barcode.isNotBlank()) put("barcode", barcode.trim().take(64))
        put("category", category)
        put("brand", brand.trim().take(60))
        if (model.isNotBlank()) put("model", model.trim().take(80))
        if (this@Product.size.isNotBlank()) put("size", this@Product.size.trim().take(60))
        put("unit", unit.trim().ifBlank { "পিস" }.take(30))
        put("dealerPrice", dealerPrice.coerceAtLeast(0.0))
        put("mrp", mrp.coerceAtLeast(0.0))
        put("sellingPrice", sellingPrice.coerceAtLeast(0.0))
        put("purchaseCost", purchaseCost.coerceAtLeast(0.0))
        put("openingStock", openingStock.coerceAtLeast(0L))
        put("currentStock", currentStock.coerceAtLeast(0L))
        put("minStock", minStock.coerceAtLeast(0L))
        if (supplierId.isNotBlank()) put("supplierId", supplierId.take(128))
        if (supplierName.isNotBlank()) put("supplierName", supplierName.take(120))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }

    fun toUpdateMap(): Map<String, Any> = buildMap {
        put("name", name.trim().take(120))
        put("sku", sku.trim().take(64))
        put("barcode", barcode.trim().take(64))
        put("category", category)
        put("brand", brand.trim().take(60))
        put("model", model.trim().take(80))
        put("size", this@Product.size.trim().take(60))
        put("unit", unit.trim().ifBlank { "পিস" }.take(30))
        put("dealerPrice", dealerPrice.coerceAtLeast(0.0))
        put("mrp", mrp.coerceAtLeast(0.0))
        put("sellingPrice", sellingPrice.coerceAtLeast(0.0))
        put("purchaseCost", purchaseCost.coerceAtLeast(0.0))
        put("openingStock", openingStock.coerceAtLeast(0L))
        put("currentStock", currentStock.coerceAtLeast(0L))
        put("minStock", minStock.coerceAtLeast(0L))
        put("supplierId", supplierId.take(128))
        put("supplierName", supplierName.take(120))
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Party(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partyType: String = PartyType.CUSTOMER.name,
    val name: String = "",
    val phone: String = "",
    val address: String = "",
    val balanceDue: Double = 0.0,
    val totalVolume: Double = 0.0,
    val notes: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("partyType", partyType)
        put("name", name.trim().take(120))
        put("phone", phone.trim().take(30))
        if (address.isNotBlank()) put("address", address.trim().take(240))
        put("balanceDue", balanceDue)
        put("totalVolume", totalVolume.coerceAtLeast(0.0))
        if (notes.isNotBlank()) put("notes", notes.trim().take(500))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class TxLineItem(
    val productId: String = "",
    val name: String = "",
    val sku: String = "",
    val category: String = ProductCategory.TIRE.name,
    val brand: String = "",
    val unit: String = "পিস",
    val quantity: Long = 0L,
    val unitPrice: Double = 0.0,
    val unitCost: Double = 0.0,
    val lineTotal: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name.take(120),
        "sku" to sku.take(64),
        "category" to category,
        "brand" to brand.take(60),
        "unit" to unit.take(30),
        "quantity" to quantity,
        "unitPrice" to unitPrice,
        "unitCost" to unitCost,
        "lineTotal" to lineTotal
    )
}

@Keep
@IgnoreExtraProperties
data class BusinessTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txType: String = TxType.SALE.name,
    val invoiceNo: String = "",
    val challanNo: String = "",
    val dateKey: String = "",
    val epochMillis: Long = 0L,
    val partyId: String = "",
    val partyName: String = "",
    val items: List<TxLineItem> = emptyList(),
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val cogsAmount: Double = 0.0,
    val grossProfit: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val status: String = TxStatus.PAID.name,
    val notes: String = "",
    val createdBy: String = "",
    val createdByName: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("txType", txType)
        put("invoiceNo", invoiceNo.take(60))
        if (challanNo.isNotBlank()) put("challanNo", challanNo.take(60))
        put("dateKey", dateKey)
        put("epochMillis", epochMillis)
        if (partyId.isNotBlank()) put("partyId", partyId.take(128))
        put("partyName", partyName.trim().ifBlank { "সাধারণ ক্রেতা" }.take(120))
        put("items", items.take(50).map { it.toMap() })
        put("subtotal", subtotal.coerceAtLeast(0.0))
        put("discount", discount.coerceAtLeast(0.0))
        put("totalAmount", totalAmount.coerceAtLeast(0.0))
        put("paidAmount", paidAmount.coerceAtLeast(0.0))
        put("dueAmount", dueAmount.coerceAtLeast(0.0))
        put("cogsAmount", cogsAmount.coerceAtLeast(0.0))
        put("grossProfit", grossProfit)
        put("paymentMethod", paymentMethod)
        put("status", status)
        if (notes.isNotBlank()) put("notes", notes.trim().take(500))
        put("createdBy", createdBy.take(128))
        put("createdByName", createdByName.take(120))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val partyId: String = "",
    val partyName: String = "",
    val partyType: String = PartyType.CUSTOMER.name,
    val direction: String = "IN", // IN = Customer collection, OUT = Supplier payout
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val referenceNo: String = "",
    val dateKey: String = "",
    val epochMillis: Long = 0L,
    val notes: String = "",
    val createdBy: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("partyId", partyId.take(128))
        put("partyName", partyName.trim().take(120))
        put("partyType", partyType)
        put("direction", direction)
        put("amount", amount.coerceAtLeast(0.01))
        put("paymentMethod", if (paymentMethod in listOf("CASH", "BKASH", "NAGAD", "BANK")) paymentMethod else "CASH")
        if (referenceNo.isNotBlank()) put("referenceNo", referenceNo.trim().take(80))
        put("dateKey", dateKey)
        put("epochMillis", epochMillis)
        if (notes.isNotBlank()) put("notes", notes.trim().take(400))
        put("createdBy", createdBy.take(128))
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Expense(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = ExpenseCategory.OTHER.name,
    val amount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.CASH.name,
    val dateKey: String = "",
    val epochMillis: Long = 0L,
    val notes: String = "",
    val createdBy: String = "",
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("title", title.trim().take(120))
        put("category", category)
        put("amount", amount.coerceAtLeast(0.01))
        put("paymentMethod", if (paymentMethod in listOf("CASH", "BKASH", "NAGAD", "BANK")) paymentMethod else "CASH")
        put("dateKey", dateKey)
        put("epochMillis", epochMillis)
        if (notes.isNotBlank()) put("notes", notes.trim().take(400))
        put("createdBy", createdBy.take(128))
        put("createdAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class Employee(
    @DocumentId val id: String = "",
    val userId: String = "",
    val employeeCode: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = EmployeeRole.CASHIER.name,
    val permissions: List<String> = emptyList(),
    val active: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("employeeCode", employeeCode.trim().take(40))
        put("name", name.trim().take(100))
        if (email.isNotBlank()) put("email", email.trim().take(120))
        put("phone", phone.trim().take(30))
        put("role", role)
        put("permissions", permissions.take(20))
        put("active", active)
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val module: String = "",
    val summary: String = "",
    val actorName: String = "",
    val dateKey: String = "",
    val epochMillis: Long = 0L,
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "action" to action.take(60),
        "module" to module.take(60),
        "summary" to summary.take(400),
        "actorName" to actorName.take(120),
        "dateKey" to dateKey,
        "epochMillis" to epochMillis,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class BusinessSettings(
    @DocumentId val id: String = "business",
    val userId: String = "",
    val businessName: String = "মাইশা টায়ার এন্ড ব্যাটারী",
    val businessNameEn: String = "MAISHA TYRE & BATTERY",
    val phone: String = "01912733084",
    val address: String = "বাংলাদেশ",
    val currency: String = "BDT",
    val timezone: String = "Asia/Dhaka",
    val adminLoginId: String = "MAISHA-ADMIN",
    val costingMethod: String = CostingMethod.FIFO.name,
    val invoicePrefix: String = "MTB-S",
    val purchasePrefix: String = "MTB-P",
    val challanPrefix: String = "MTB-C",
    val nextSaleSeq: Long = 1001L,
    val nextPurchaseSeq: Long = 1001L,
    val nextChallanSeq: Long = 1001L,
    val footerNote: String = "ধন্যবাদ, আবার আসবেন — মাইশা টায়ার এন্ড ব্যাটারী",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = buildMap {
        put("userId", uid)
        put("businessName", businessName.trim().take(120))
        put("businessNameEn", businessNameEn.trim().take(120))
        put("phone", phone.trim().take(30))
        put("address", address.trim().take(240))
        put("currency", currency.take(10))
        put("timezone", timezone.take(40))
        put("adminLoginId", adminLoginId.take(60))
        put("costingMethod", costingMethod)
        put("invoicePrefix", invoicePrefix.take(20))
        put("purchasePrefix", purchasePrefix.take(20))
        put("challanPrefix", challanPrefix.take(20))
        put("nextSaleSeq", nextSaleSeq.coerceAtLeast(1L))
        put("nextPurchaseSeq", nextPurchaseSeq.coerceAtLeast(1L))
        put("nextChallanSeq", nextChallanSeq.coerceAtLeast(1L))
        put("footerNote", footerNote.take(240))
        put("createdAt", FieldValue.serverTimestamp())
        put("updatedAt", FieldValue.serverTimestamp())
    }
}
