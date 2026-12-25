package com.example.data

import com.example.model.AuditLog
import com.example.model.BusinessSettings
import com.example.model.BusinessTransaction
import com.example.model.Employee
import com.example.model.Expense
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.PaymentRecord
import com.example.model.Product
import com.example.model.TxLineItem
import com.example.model.TxStatus
import com.example.model.TxType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Live Cloud Firestore repository scoped strictly to `/users/{uid}/...`
 * Uses named database `R.string.firestore_database_id` passed at DI boundary.
 */
class BusinessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("লাইভ ডেটা অ্যাক্সেসের আগে Google সাইন-ইন প্রয়োজন।")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private inline fun <reified T> observeSubcollection(
        collectionName: String,
        uid: String
    ): Flow<List<T>> = flow {
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snap ->
                    snap.toObjects(T::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProducts(uid: String): Flow<List<Product>> = observeSubcollection("products", uid)
    fun observeParties(uid: String): Flow<List<Party>> = observeSubcollection("parties", uid)
    fun observeTransactions(uid: String): Flow<List<BusinessTransaction>> = observeSubcollection("transactions", uid)
    fun observePayments(uid: String): Flow<List<PaymentRecord>> = observeSubcollection("payments", uid)
    fun observeExpenses(uid: String): Flow<List<Expense>> = observeSubcollection("expenses", uid)
    fun observeEmployees(uid: String): Flow<List<Employee>> = observeSubcollection("employees", uid)
    fun observeAuditLogs(uid: String): Flow<List<AuditLog>> = observeSubcollection("auditLogs", uid)

    fun observeSettings(uid: String): Flow<BusinessSettings> = flow {
        val path = "users/$uid/settings/business"
        emitAll(
            userDoc(uid).collection("settings").document("business")
                .snapshots()
                .map { snap ->
                    snap.toObject(BusinessSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: BusinessSettings(userId = uid)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultSettings(uid: String, displayName: String, email: String): Result<Unit> {
        val docRef = userDoc(uid).collection("settings").document("business")
        return try {
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val defaults = BusinessSettings(userId = uid)
                docRef.set(defaults.toCreateMap(uid)).await()
                val adminEmp = Employee(
                    userId = uid,
                    employeeCode = "MAISHA-ADMIN",
                    name = displayName.ifBlank { "MAISHA-ADMIN" },
                    email = email,
                    phone = "01912733084",
                    role = "ADMIN",
                    permissions = com.example.model.AppPermission.entries.map { it.name },
                    active = true
                )
                userDoc(uid).collection("employees").document("emp_admin")
                    .set(adminEmp.toCreateMap(uid)).await()
                appendAuditLog(uid, "INIT", "SYSTEM", "মাইশা টায়ার এন্ড ব্যাটারী ক্লাউড ডেটাবেস চালু হয়েছে", "MAISHA-ADMIN")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun saveProduct(product: Product): Result<Unit> {
        var path = "users/unknown/products"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("products")
            val isNew = product.id.isBlank()
            val ref = if (isNew) col.document() else col.document(product.id)
            path = ref.path
            if (isNew) {
                ref.set(product.toCreateMap(uid)).await()
                appendAuditLog(uid, "CREATE_PRODUCT", "PRODUCTS", "নতুন পণ্য যোগ হয়েছে: ${product.name} (${product.sku})", "MAISHA-ADMIN")
            } else {
                ref.update(product.toUpdateMap()).await()
                appendAuditLog(uid, "UPDATE_PRODUCT", "PRODUCTS", "পণ্য হালনাগাদ হয়েছে: ${product.name}", "MAISHA-ADMIN")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveParty(party: Party): Result<Unit> {
        var path = "users/unknown/parties"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("parties")
            val ref = if (party.id.isBlank()) col.document() else col.document(party.id)
            path = ref.path
            if (party.id.isBlank()) {
                ref.set(party.toCreateMap(uid)).await()
                appendAuditLog(uid, "CREATE_PARTY", "ACCOUNTS", "${PartyType.safeValueOf(party.partyType).labelBn} যোগ হয়েছে: ${party.name}", "MAISHA-ADMIN")
            } else {
                val updates = buildMap<String, Any> {
                    put("partyType", party.partyType)
                    put("name", party.name.trim().take(120))
                    put("phone", party.phone.trim().take(30))
                    put("address", party.address.trim().take(240))
                    put("notes", party.notes.trim().take(500))
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updates).await()
                appendAuditLog(uid, "UPDATE_PARTY", "ACCOUNTS", "অ্যাকাউন্ট আপডেট: ${party.name}", "MAISHA-ADMIN")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomic stock-validated transaction for SALE, PURCHASE, SALE_RETURN, PURCHASE_RETURN.
     * Automatically increments invoice/challan sequences, adjusts product stock, and updates party balance.
     */
    suspend fun recordAtomicTransaction(
        txType: TxType,
        partyId: String,
        partyName: String,
        lineItems: List<TxLineItem>,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String,
        actorName: String
    ): Result<BusinessTransaction> {
        var path = "users/unknown/transactions"
        return try {
            val uid = requireUserId()
            require(lineItems.isNotEmpty()) { "অন্তত ১টি পণ্য নির্বাচন করুন।" }
            val userRef = userDoc(uid)
            val settingsRef = userRef.collection("settings").document("business")
            val txRef = userRef.collection("transactions").document()
            path = txRef.path

            val now = System.currentTimeMillis()
            val dateKey = DhakaTime.todayKey(now)

            val createdTx = db.runTransaction { txn ->
                val settingsSnap = txn.get(settingsRef)
                val settings = settingsSnap.toObject(BusinessSettings::class.java) ?: BusinessSettings(userId = uid)

                val productSnaps = lineItems.associate { item ->
                    val pRef = userRef.collection("products").document(item.productId)
                    item.productId to (pRef to txn.get(pRef))
                }

                val partySnapPair = if (partyId.isNotBlank()) {
                    val pRef = userRef.collection("parties").document(partyId)
                    pRef to txn.get(pRef)
                } else null

                // Validate stock for SALE / PURCHASE_RETURN
                for (item in lineItems) {
                    val (_, snap) = productSnaps[item.productId]
                        ?: error("পণ্য পাওয়া যায়নি: ${item.name}")
                    if (!snap.exists()) error("পণ্য ডাটাবেসে নেই: ${item.name}")
                    val currentStock = snap.getLong("currentStock") ?: 0L
                    when (txType) {
                        TxType.SALE, TxType.PURCHASE_RETURN -> {
                            if (item.quantity <= 0L) error("সঠিক পরিমাণ দিন: ${item.name}")
                            if (currentStock < item.quantity) {
                                error("পর্যাপ্ত স্টক নেই: ${item.name} (বর্তমান স্টক: $currentStock)")
                            }
                        }
                        TxType.PURCHASE, TxType.SALE_RETURN -> {
                            if (item.quantity <= 0L) error("সঠিক পরিমাণ দিন: ${item.name}")
                        }
                    }
                }

                val subtotal = lineItems.sumOf { it.lineTotal }
                val safeDiscount = discount.coerceIn(0.0, subtotal)
                val totalAmount = (subtotal - safeDiscount).coerceAtLeast(0.0)
                val safePaid = paidAmount.coerceIn(0.0, totalAmount)
                val dueAmount = (totalAmount - safePaid).coerceAtLeast(0.0)
                val status = when (txType) {
                    TxType.SALE_RETURN, TxType.PURCHASE_RETURN -> TxStatus.RETURNED
                    else -> when {
                        dueAmount <= 0.01 -> TxStatus.PAID
                        safePaid <= 0.01 -> TxStatus.DUE
                        else -> TxStatus.PARTIAL
                    }
                }
                val cogsAmount = when (txType) {
                    TxType.SALE, TxType.SALE_RETURN -> lineItems.sumOf { it.unitCost * it.quantity }
                    else -> 0.0
                }
                val grossProfit = when (txType) {
                    TxType.SALE -> totalAmount - cogsAmount
                    TxType.SALE_RETURN -> -(totalAmount - cogsAmount)
                    else -> 0.0
                }

                val isSaleSide = txType == TxType.SALE || txType == TxType.SALE_RETURN
                val invoiceNo = if (isSaleSide) {
                    "${settings.invoicePrefix}-${settings.nextSaleSeq}"
                } else {
                    "${settings.purchasePrefix}-${settings.nextPurchaseSeq}"
                }
                val challanNo = if (txType == TxType.SALE) {
                    "${settings.challanPrefix}-${settings.nextChallanSeq}"
                } else ""

                // Update stocks atomically
                for (item in lineItems) {
                    val (pRef, snap) = productSnaps.getValue(item.productId)
                    val cur = snap.getLong("currentStock") ?: 0L
                    val nextStock = when (txType) {
                        TxType.SALE, TxType.PURCHASE_RETURN -> cur - item.quantity
                        TxType.PURCHASE, TxType.SALE_RETURN -> cur + item.quantity
                    }
                    val updateMap = mutableMapOf<String, Any>(
                        "currentStock" to nextStock,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (txType == TxType.PURCHASE && item.unitPrice > 0.0) {
                        updateMap["purchaseCost"] = item.unitPrice
                    }
                    txn.update(pRef, updateMap)
                }

                // Update party balance atomically
                if (partySnapPair != null && partySnapPair.second.exists()) {
                    val (partyRef, pSnap) = partySnapPair
                    val curDue = pSnap.getDouble("balanceDue") ?: 0.0
                    val curVol = pSnap.getDouble("totalVolume") ?: 0.0
                    val deltaDue = when (txType) {
                        TxType.SALE, TxType.PURCHASE -> dueAmount
                        TxType.SALE_RETURN, TxType.PURCHASE_RETURN -> -dueAmount
                    }
                    val deltaVol = when (txType) {
                        TxType.SALE, TxType.PURCHASE -> totalAmount
                        TxType.SALE_RETURN, TxType.PURCHASE_RETURN -> -totalAmount
                    }
                    txn.update(
                        partyRef,
                        mapOf(
                            "balanceDue" to (curDue + deltaDue),
                            "totalVolume" to (curVol + deltaVol).coerceAtLeast(0.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Advance numbering sequence
                val seqUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (isSaleSide) seqUpdates["nextSaleSeq"] = settings.nextSaleSeq + 1L
                else seqUpdates["nextPurchaseSeq"] = settings.nextPurchaseSeq + 1L
                if (txType == TxType.SALE) seqUpdates["nextChallanSeq"] = settings.nextChallanSeq + 1L
                if (settingsSnap.exists()) {
                    txn.update(settingsRef, seqUpdates)
                } else {
                    val fresh = settings.copy(
                        nextSaleSeq = if (isSaleSide) settings.nextSaleSeq + 1L else settings.nextSaleSeq,
                        nextPurchaseSeq = if (!isSaleSide) settings.nextPurchaseSeq + 1L else settings.nextPurchaseSeq,
                        nextChallanSeq = if (txType == TxType.SALE) settings.nextChallanSeq + 1L else settings.nextChallanSeq
                    )
                    txn.set(settingsRef, fresh.toCreateMap(uid))
                }

                val newTx = BusinessTransaction(
                    id = txRef.id,
                    userId = uid,
                    txType = txType.name,
                    invoiceNo = invoiceNo,
                    challanNo = challanNo,
                    dateKey = dateKey,
                    epochMillis = now,
                    partyId = partyId,
                    partyName = partyName.ifBlank { if (isSaleSide) "সাধারণ ক্রেতা" else "সাপ্লায়ার" },
                    items = lineItems,
                    subtotal = subtotal,
                    discount = safeDiscount,
                    totalAmount = totalAmount,
                    paidAmount = safePaid,
                    dueAmount = dueAmount,
                    cogsAmount = cogsAmount,
                    grossProfit = grossProfit,
                    paymentMethod = paymentMethod,
                    status = status.name,
                    notes = notes,
                    createdBy = uid,
                    createdByName = actorName
                )
                txn.set(txRef, newTx.toCreateMap(uid))
                newTx
            }.await()

            appendAuditLog(
                uid,
                "CREATE_${txType.name}",
                txType.name,
                "${txType.labelBn} ${createdTx.invoiceNo} — ${BdtFormatter.format(createdTx.totalAmount)}",
                actorName
            )
            Result.success(createdTx)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordPartyPayment(
        party: Party,
        amount: Double,
        paymentMethod: String,
        referenceNo: String,
        notes: String,
        actorName: String
    ): Result<Unit> {
        var path = "users/unknown/payments"
        return try {
            val uid = requireUserId()
            require(amount > 0.0) { "টাকার পরিমাণ শূন্যের চেয়ে বেশি হতে হবে।" }
            val now = System.currentTimeMillis()
            val dateKey = DhakaTime.todayKey(now)
            val direction = if (party.partyType == PartyType.CUSTOMER.name) "IN" else "OUT"

            val userRef = userDoc(uid)
            val partyRef = userRef.collection("parties").document(party.id)
            val payRef = userRef.collection("payments").document()
            path = payRef.path

            db.runTransaction { txn ->
                val pSnap = txn.get(partyRef)
                val curDue = pSnap.getDouble("balanceDue") ?: 0.0
                txn.update(
                    partyRef,
                    mapOf(
                        "balanceDue" to (curDue - amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val rec = PaymentRecord(
                    userId = uid,
                    partyId = party.id,
                    partyName = party.name,
                    partyType = party.partyType,
                    direction = direction,
                    amount = amount,
                    paymentMethod = paymentMethod,
                    referenceNo = referenceNo,
                    dateKey = dateKey,
                    epochMillis = now,
                    notes = notes,
                    createdBy = uid
                )
                txn.set(payRef, rec.toCreateMap(uid))
            }.await()

            appendAuditLog(
                uid,
                "PARTY_PAYMENT",
                "ACCOUNTS",
                "${party.name} — ${BdtFormatter.format(amount)} (${if (direction == "IN") "আদায়" else "পরিশোধ"})",
                actorName
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addExpense(expense: Expense, actorName: String): Result<Unit> {
        var path = "users/unknown/expenses"
        return try {
            val uid = requireUserId()
            require(expense.amount > 0.0) { "খরচের পরিমাণ সঠিক নয়।" }
            val ref = userDoc(uid).collection("expenses").document()
            path = ref.path
            ref.set(expense.copy(createdBy = uid).toCreateMap(uid)).await()
            appendAuditLog(uid, "ADD_EXPENSE", "FINANCE", "খরচ: ${expense.title} — ${BdtFormatter.format(expense.amount)}", actorName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEmployee(employee: Employee, actorName: String): Result<Unit> {
        var path = "users/unknown/employees"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("employees")
            val isNew = employee.id.isBlank()
            val ref = if (isNew) col.document() else col.document(employee.id)
            path = ref.path
            if (isNew) {
                ref.set(employee.toCreateMap(uid)).await()
            } else {
                val updates = buildMap<String, Any> {
                    put("employeeCode", employee.employeeCode.trim().take(40))
                    put("name", employee.name.trim().take(100))
                    put("email", employee.email.trim().take(120))
                    put("phone", employee.phone.trim().take(30))
                    put("role", employee.role)
                    put("permissions", employee.permissions.take(20))
                    put("active", employee.active)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.update(updates).await()
            }
            appendAuditLog(uid, "SAVE_EMPLOYEE", "EMPLOYEES", "কর্মচারী আপডেট: ${employee.name} (${employee.role})", actorName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(settings: BusinessSettings, actorName: String): Result<Unit> {
        var path = "users/unknown/settings/business"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("settings").document("business")
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(settings.toCreateMap(uid)).await()
            } else {
                ref.update(
                    mapOf(
                        "businessName" to settings.businessName.trim().take(120),
                        "businessNameEn" to settings.businessNameEn.trim().take(120),
                        "phone" to settings.phone.trim().take(30),
                        "address" to settings.address.trim().take(240),
                        "costingMethod" to settings.costingMethod,
                        "invoicePrefix" to settings.invoicePrefix.trim().take(20),
                        "purchasePrefix" to settings.purchasePrefix.trim().take(20),
                        "challanPrefix" to settings.challanPrefix.trim().take(20),
                        "footerNote" to settings.footerNote.trim().take(240),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            appendAuditLog(uid, "UPDATE_SETTINGS", "SETTINGS", "সেটিংস ও কস্টিং মেথড (${settings.costingMethod}) হালনাগাদ হয়েছে", actorName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private suspend fun appendAuditLog(
        uid: String,
        action: String,
        module: String,
        summary: String,
        actorName: String
    ) {
        try {
            val now = System.currentTimeMillis()
            val log = AuditLog(
                userId = uid,
                action = action,
                module = module,
                summary = summary,
                actorName = actorName,
                dateKey = DhakaTime.todayKey(now),
                epochMillis = now
            )
            userDoc(uid).collection("auditLogs").document().set(log.toCreateMap(uid)).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/auditLogs")
        }
    }
}
