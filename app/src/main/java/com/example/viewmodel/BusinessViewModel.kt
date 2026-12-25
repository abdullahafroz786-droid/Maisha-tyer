package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BdtFormatter
import com.example.data.BusinessRepository
import com.example.data.CostingEngine
import com.example.data.DemoDataStore
import com.example.data.DhakaTime
import com.example.model.AppPermission
import com.example.model.AuditLog
import com.example.model.BusinessSettings
import com.example.model.BusinessSnapshot
import com.example.model.BusinessTransaction
import com.example.model.CartLine
import com.example.model.CostingMethod
import com.example.model.DashboardMetrics
import com.example.model.Employee
import com.example.model.EmployeeRole
import com.example.model.Expense
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.PaymentRecord
import com.example.model.Product
import com.example.model.TxLineItem
import com.example.model.TxStatus
import com.example.model.TxType
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class FeedbackMessage(
    val text: String,
    val isError: Boolean = false
)

class BusinessViewModel(
    private val repository: BusinessRepository?,
    private val userId: String,
    private val displayName: String,
    private val email: String,
    val isDemoMode: Boolean
) : ViewModel() {

    private val _demoState = MutableStateFlow(
        if (isDemoMode) DemoDataStore.createSeedSnapshot() else BusinessSnapshot()
    )

    private val _isLoading = MutableStateFlow(!isDemoMode)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _feedback = MutableStateFlow<FeedbackMessage?>(null)
    val feedback: StateFlow<FeedbackMessage?> = _feedback.asStateFlow()

    private val _activeRole = MutableStateFlow(EmployeeRole.ADMIN)
    val activeRole: StateFlow<EmployeeRole> = _activeRole.asStateFlow()

    private val _saleCart = MutableStateFlow<List<CartLine>>(emptyList())
    val saleCart: StateFlow<List<CartLine>> = _saleCart.asStateFlow()

    private val _purchaseCart = MutableStateFlow<List<CartLine>>(emptyList())
    val purchaseCart: StateFlow<List<CartLine>> = _purchaseCart.asStateFlow()

    private val _lastCreatedTx = MutableStateFlow<BusinessTransaction?>(null)
    val lastCreatedTx: StateFlow<BusinessTransaction?> = _lastCreatedTx.asStateFlow()

    val snapshot: StateFlow<BusinessSnapshot> = if (isDemoMode || repository == null) {
        _demoState.asStateFlow()
    } else {
        combine(
            combine(
                repository.observeProducts(userId),
                repository.observeParties(userId),
                repository.observeTransactions(userId),
                repository.observePayments(userId)
            ) { prods, parties, txs, pays ->
                listOf(prods, parties, txs, pays)
            },
            combine(
                repository.observeExpenses(userId),
                repository.observeEmployees(userId),
                repository.observeAuditLogs(userId),
                repository.observeSettings(userId)
            ) { exps, emps, logs, set ->
                listOf(exps, emps, logs, set)
            }
        ) { a, b ->
            _isLoading.value = false
            @Suppress("UNCHECKED_CAST")
            BusinessSnapshot(
                products = (a[0] as List<Product>).sortedBy { it.name },
                parties = (a[1] as List<Party>).sortedBy { it.name },
                transactions = (a[2] as List<BusinessTransaction>).sortedByDescending { it.epochMillis },
                payments = (a[3] as List<PaymentRecord>).sortedByDescending { it.epochMillis },
                expenses = (b[0] as List<Expense>).sortedByDescending { it.epochMillis },
                employees = (b[1] as List<Employee>).sortedBy { it.employeeCode },
                auditLogs = (b[2] as List<AuditLog>).sortedByDescending { it.epochMillis },
                settings = b[3] as BusinessSettings
            )
        }.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            _isLoading.value = false
            _errorMessage.value = (fsError ?: error).localizedMessage ?: "ডেটা লোড করা যায়নি।"
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BusinessSnapshot()
        )
    }

    val metrics: StateFlow<DashboardMetrics> = snapshot
        .map { CostingEngine.computeDashboardMetrics(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CostingEngine.computeDashboardMetrics(snapshot.value)
        )

    init {
        if (!isDemoMode && repository != null) {
            viewModelScope.launch {
                val res = repository.ensureDefaultSettings(userId, displayName, email)
                if (res.isFailure) {
                    _errorMessage.value = res.exceptionOrNull()?.localizedMessage
                }
                _isLoading.value = false
            }
        }
    }

    fun hasPermission(permission: AppPermission): Boolean {
        return _activeRole.value == EmployeeRole.ADMIN ||
            _activeRole.value.defaultPermissions.contains(permission.name)
    }

    fun switchRolePreview(role: EmployeeRole) {
        _activeRole.value = role
        showToast("ভূমিকা পরিবর্তিত: ${role.labelBn}")
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun clearLastCreatedTx() {
        _lastCreatedTx.value = null
    }

    private fun showToast(text: String, isError: Boolean = false) {
        _feedback.value = FeedbackMessage(text, isError)
    }

    // --- Cart Management ---
    fun addToSaleCart(product: Product) {
        if (product.currentStock <= 0L) {
            showToast("দুঃখিত! ${product.name} স্টকে নেই।", isError = true)
            return
        }
        _saleCart.update { list ->
            val idx = list.indexOfFirst { it.product.id == product.id }
            if (idx >= 0) {
                val existing = list[idx]
                if (existing.quantity >= product.currentStock) {
                    showToast("সর্বোচ্চ স্টক ${product.currentStock} ${product.unit}।", isError = true)
                    list
                } else {
                    list.toMutableList().apply { this[idx] = existing.copy(quantity = existing.quantity + 1) }
                }
            } else {
                list + CartLine(product = product, quantity = 1L, unitPrice = product.sellingPrice)
            }
        }
    }

    fun updateSaleCartLine(productId: String, qty: Long, price: Double) {
        _saleCart.update { list ->
            if (qty <= 0L) list.filterNot { it.product.id == productId }
            else list.map {
                if (it.product.id == productId) {
                    val safeQty = qty.coerceAtMost(it.product.currentStock.coerceAtLeast(1L))
                    it.copy(quantity = safeQty, unitPrice = price.coerceAtLeast(0.0))
                } else it
            }
        }
    }

    fun clearSaleCart() {
        _saleCart.value = emptyList()
    }

    fun addToPurchaseCart(product: Product) {
        _purchaseCart.update { list ->
            val idx = list.indexOfFirst { it.product.id == product.id }
            if (idx >= 0) {
                val existing = list[idx]
                list.toMutableList().apply { this[idx] = existing.copy(quantity = existing.quantity + 1) }
            } else {
                list + CartLine(product = product, quantity = 1L, unitPrice = product.purchaseCost)
            }
        }
    }

    fun updatePurchaseCartLine(productId: String, qty: Long, cost: Double) {
        _purchaseCart.update { list ->
            if (qty <= 0L) list.filterNot { it.product.id == productId }
            else list.map {
                if (it.product.id == productId) it.copy(quantity = qty, unitPrice = cost.coerceAtLeast(0.0))
                else it
            }
        }
    }

    fun clearPurchaseCart() {
        _purchaseCart.value = emptyList()
    }

    // --- Mutations ---
    fun saveProduct(product: Product) {
        if (!hasPermission(AppPermission.PRODUCTS)) {
            showToast("পণ্য সম্পাদনার অনুমতি নেই।", isError = true); return
        }
        if (product.name.isBlank() || product.sku.isBlank()) {
            showToast("পণ্যের নাম ও SKU আবশ্যক।", isError = true); return
        }
        if (isDemoMode || repository == null) {
            _demoState.update { state ->
                val isNew = product.id.isBlank()
                val saved = if (isNew) {
                    product.copy(id = "prod_${UUID.randomUUID().toString().take(8)}", userId = userId)
                } else product
                val nextProducts = if (isNew) state.products + saved
                else state.products.map { if (it.id == saved.id) saved else it }
                val log = newDemoLog(if (isNew) "CREATE_PRODUCT" else "UPDATE_PRODUCT", "PRODUCTS", "পণ্য সংরক্ষণ: ${saved.name}")
                state.copy(products = nextProducts.sortedBy { it.name }, auditLogs = listOf(log) + state.auditLogs)
            }
            showToast("পণ্য সংরক্ষণ হয়েছে!")
        } else {
            viewModelScope.launch {
                val res = repository.saveProduct(product)
                if (res.isSuccess) showToast("ক্লাউডে পণ্য সংরক্ষণ হয়েছে!")
                else showToast(res.exceptionOrNull()?.localizedMessage ?: "পণ্য সংরক্ষণ ব্যর্থ", isError = true)
            }
        }
    }

    fun saveParty(party: Party) {
        if (!hasPermission(AppPermission.ACCOUNTS)) {
            showToast("অ্যাকাউন্ট যোগ করার অনুমতি নেই।", isError = true); return
        }
        if (party.name.isBlank()) {
            showToast("নাম আবশ্যক।", isError = true); return
        }
        if (isDemoMode || repository == null) {
            _demoState.update { state ->
                val isNew = party.id.isBlank()
                val saved = if (isNew) {
                    party.copy(id = "pty_${UUID.randomUUID().toString().take(8)}", userId = userId)
                } else party
                val nextParties = if (isNew) state.parties + saved
                else state.parties.map { if (it.id == saved.id) saved else it }
                val log = newDemoLog("SAVE_PARTY", "ACCOUNTS", "${PartyType.safeValueOf(saved.partyType).labelBn}: ${saved.name}")
                state.copy(parties = nextParties.sortedBy { it.name }, auditLogs = listOf(log) + state.auditLogs)
            }
            showToast("অ্যাকাউন্ট সংরক্ষণ হয়েছে!")
        } else {
            viewModelScope.launch {
                val res = repository.saveParty(party)
                if (res.isSuccess) showToast("অ্যাকাউন্ট সংরক্ষণ হয়েছে!")
                else showToast(res.exceptionOrNull()?.localizedMessage ?: "সংরক্ষণ ব্যর্থ", isError = true)
            }
        }
    }

    fun submitSale(
        party: Party?,
        customPartyName: String,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String
    ) {
        if (!hasPermission(AppPermission.SALES)) {
            showToast("বিক্রয় করার অনুমতি নেই।", isError = true); return
        }
        val cart = _saleCart.value
        if (cart.isEmpty()) {
            showToast("কার্টে অন্তত ১টি পণ্য যোগ করুন।", isError = true); return
        }
        val currentSnap = snapshot.value
        val method = CostingMethod.safeValueOf(currentSnap.settings.costingMethod)
        val previewCost = CostingEngine.computeSaleCogsPreview(
            currentSnap.products,
            currentSnap.transactions,
            method,
            cart.map { it.product.id to it.quantity }
        )

        val lineItems = cart.map { line ->
            val uCost = previewCost.itemCosts[line.product.id] ?: line.product.purchaseCost
            TxLineItem(
                productId = line.product.id,
                name = line.product.name,
                sku = line.product.sku,
                category = line.product.category,
                brand = line.product.brand,
                unit = line.product.unit,
                quantity = line.quantity,
                unitPrice = line.unitPrice,
                unitCost = uCost,
                lineTotal = line.lineTotal
            )
        }
        val partyName = party?.name ?: customPartyName.ifBlank { "সাধারণ ক্রেতা" }
        submitTxInternal(TxType.SALE, party?.id.orEmpty(), partyName, lineItems, discount, paidAmount, paymentMethod, notes) {
            clearSaleCart()
        }
    }

    fun submitPurchase(
        party: Party?,
        customSupplierName: String,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String
    ) {
        if (!hasPermission(AppPermission.PURCHASES)) {
            showToast("ক্রয় এন্ট্রির অনুমতি নেই।", isError = true); return
        }
        val cart = _purchaseCart.value
        if (cart.isEmpty()) {
            showToast("ক্রয় তালিকায় অন্তত ১টি পণ্য যোগ করুন।", isError = true); return
        }
        val lineItems = cart.map { line ->
            TxLineItem(
                productId = line.product.id,
                name = line.product.name,
                sku = line.product.sku,
                category = line.product.category,
                brand = line.product.brand,
                unit = line.product.unit,
                quantity = line.quantity,
                unitPrice = line.unitPrice,
                unitCost = line.unitPrice,
                lineTotal = line.lineTotal
            )
        }
        val supplierName = party?.name ?: customSupplierName.ifBlank { "সাধারণ সাপ্লায়ার" }
        submitTxInternal(TxType.PURCHASE, party?.id.orEmpty(), supplierName, lineItems, discount, paidAmount, paymentMethod, notes) {
            clearPurchaseCart()
        }
    }

    fun submitReturn(original: BusinessTransaction, notes: String) {
        val returnType = if (original.txType == TxType.SALE.name) TxType.SALE_RETURN else TxType.PURCHASE_RETURN
        val perm = if (returnType == TxType.SALE_RETURN) AppPermission.SALES else AppPermission.PURCHASES
        if (!hasPermission(perm)) {
            showToast("ফেরত এন্ট্রির অনুমতি নেই।", isError = true); return
        }
        submitTxInternal(
            returnType,
            original.partyId,
            original.partyName,
            original.items,
            original.discount,
            original.paidAmount,
            original.paymentMethod,
            "ফেরত রেফ: ${original.invoiceNo} • $notes"
        ) {}
    }

    private fun submitTxInternal(
        txType: TxType,
        partyId: String,
        partyName: String,
        lineItems: List<TxLineItem>,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String,
        onDone: () -> Unit
    ) {
        val actor = if (_activeRole.value == EmployeeRole.ADMIN) "MAISHA-ADMIN" else _activeRole.value.labelBn
        if (isDemoMode || repository == null) {
            val state = _demoState.value
            // Validate stock on demo mode too
            if (txType == TxType.SALE || txType == TxType.PURCHASE_RETURN) {
                for (item in lineItems) {
                    val p = state.products.firstOrNull { it.id == item.productId }
                    if (p == null || p.currentStock < item.quantity) {
                        showToast("পর্যাপ্ত স্টক নেই: ${item.name}", isError = true)
                        return
                    }
                }
            }
            val now = System.currentTimeMillis()
            val dateKey = DhakaTime.todayKey(now)
            val subtotal = lineItems.sumOf { it.lineTotal }
            val safeDisc = discount.coerceIn(0.0, subtotal)
            val total = (subtotal - safeDisc).coerceAtLeast(0.0)
            val safePaid = paidAmount.coerceIn(0.0, total)
            val due = (total - safePaid).coerceAtLeast(0.0)
            val status = when (txType) {
                TxType.SALE_RETURN, TxType.PURCHASE_RETURN -> TxStatus.RETURNED
                else -> when {
                    due <= 0.01 -> TxStatus.PAID
                    safePaid <= 0.01 -> TxStatus.DUE
                    else -> TxStatus.PARTIAL
                }
            }
            val cogs = if (txType == TxType.SALE || txType == TxType.SALE_RETURN) lineItems.sumOf { it.unitCost * it.quantity } else 0.0
            val gross = when (txType) {
                TxType.SALE -> total - cogs
                TxType.SALE_RETURN -> -(total - cogs)
                else -> 0.0
            }
            val isSaleSide = txType == TxType.SALE || txType == TxType.SALE_RETURN
            val settings = state.settings
            val invNo = if (isSaleSide) "${settings.invoicePrefix}-${settings.nextSaleSeq}" else "${settings.purchasePrefix}-${settings.nextPurchaseSeq}"
            val chalNo = if (txType == TxType.SALE) "${settings.challanPrefix}-${settings.nextChallanSeq}" else ""

            val newTx = BusinessTransaction(
                id = "tx_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                txType = txType.name,
                invoiceNo = invNo,
                challanNo = chalNo,
                dateKey = dateKey,
                epochMillis = now,
                partyId = partyId,
                partyName = partyName,
                items = lineItems,
                subtotal = subtotal,
                discount = safeDisc,
                totalAmount = total,
                paidAmount = safePaid,
                dueAmount = due,
                cogsAmount = cogs,
                grossProfit = gross,
                paymentMethod = paymentMethod,
                status = status.name,
                notes = notes,
                createdBy = userId,
                createdByName = actor
            )

            _demoState.update { s ->
                val updatedProducts = s.products.map { p ->
                    val hit = lineItems.firstOrNull { it.productId == p.id }
                    if (hit == null) p else {
                        val nextQty = when (txType) {
                            TxType.SALE, TxType.PURCHASE_RETURN -> p.currentStock - hit.quantity
                            TxType.PURCHASE, TxType.SALE_RETURN -> p.currentStock + hit.quantity
                        }
                        p.copy(
                            currentStock = nextQty.coerceAtLeast(0L),
                            purchaseCost = if (txType == TxType.PURCHASE && hit.unitPrice > 0.0) hit.unitPrice else p.purchaseCost
                        )
                    }
                }
                val updatedParties = s.parties.map { p ->
                    if (p.id != partyId) p else {
                        val dDue = when (txType) {
                            TxType.SALE, TxType.PURCHASE -> due
                            TxType.SALE_RETURN, TxType.PURCHASE_RETURN -> -due
                        }
                        val dVol = when (txType) {
                            TxType.SALE, TxType.PURCHASE -> total
                            TxType.SALE_RETURN, TxType.PURCHASE_RETURN -> -total
                        }
                        p.copy(balanceDue = p.balanceDue + dDue, totalVolume = (p.totalVolume + dVol).coerceAtLeast(0.0))
                    }
                }
                val updatedSettings = settings.copy(
                    nextSaleSeq = if (isSaleSide) settings.nextSaleSeq + 1 else settings.nextSaleSeq,
                    nextPurchaseSeq = if (!isSaleSide) settings.nextPurchaseSeq + 1 else settings.nextPurchaseSeq,
                    nextChallanSeq = if (txType == TxType.SALE) settings.nextChallanSeq + 1 else settings.nextChallanSeq
                )
                val log = newDemoLog("CREATE_${txType.name}", txType.name, "${txType.labelBn} $invNo — ${BdtFormatter.format(total)}")
                s.copy(
                    products = updatedProducts,
                    parties = updatedParties,
                    transactions = listOf(newTx) + s.transactions,
                    settings = updatedSettings,
                    auditLogs = listOf(log) + s.auditLogs
                )
            }
            _lastCreatedTx.value = newTx
            onDone()
            showToast("${txType.labelBn} সফল! নং: $invNo")
        } else {
            viewModelScope.launch {
                val res = repository.recordAtomicTransaction(
                    txType, partyId, partyName, lineItems, discount, paidAmount, paymentMethod, notes, actor
                )
                if (res.isSuccess) {
                    _lastCreatedTx.value = res.getOrNull()
                    onDone()
                    showToast("${txType.labelBn} সফল! নং: ${res.getOrNull()?.invoiceNo}")
                } else {
                    showToast(res.exceptionOrNull()?.localizedMessage ?: "লেনদেন ব্যর্থ হয়েছে", isError = true)
                }
            }
        }
    }

    fun recordPayment(party: Party, amount: Double, method: String, refNo: String, notes: String) {
        if (!hasPermission(AppPermission.ACCOUNTS)) {
            showToast("পেমেন্ট এন্ট্রির অনুমতি নেই।", isError = true); return
        }
        if (amount <= 0.0) {
            showToast("সঠিক টাকার পরিমাণ দিন।", isError = true); return
        }
        val actor = if (_activeRole.value == EmployeeRole.ADMIN) "MAISHA-ADMIN" else _activeRole.value.labelBn
        if (isDemoMode || repository == null) {
            val now = System.currentTimeMillis()
            val direction = if (party.partyType == PartyType.CUSTOMER.name) "IN" else "OUT"
            val rec = PaymentRecord(
                id = "pay_${UUID.randomUUID().toString().take(8)}",
                userId = userId,
                partyId = party.id,
                partyName = party.name,
                partyType = party.partyType,
                direction = direction,
                amount = amount,
                paymentMethod = method,
                referenceNo = refNo,
                dateKey = DhakaTime.todayKey(now),
                epochMillis = now,
                notes = notes,
                createdBy = userId
            )
            _demoState.update { s ->
                val nextParties = s.parties.map { if (it.id == party.id) it.copy(balanceDue = it.balanceDue - amount) else it }
                val log = newDemoLog("PAYMENT", "ACCOUNTS", "${party.name} — ${BdtFormatter.format(amount)}")
                s.copy(parties = nextParties, payments = listOf(rec) + s.payments, auditLogs = listOf(log) + s.auditLogs)
            }
            showToast("পেমেন্ট সংরক্ষণ হয়েছে!")
        } else {
            viewModelScope.launch {
                val res = repository.recordPartyPayment(party, amount, method, refNo, notes, actor)
                if (res.isSuccess) showToast("পেমেন্ট সফল হয়েছে!")
                else showToast(res.exceptionOrNull()?.localizedMessage ?: "পেমেন্ট ব্যর্থ", isError = true)
            }
        }
    }

    fun addExpense(title: String, category: String, amount: Double, method: String, notes: String) {
        if (!hasPermission(AppPermission.FINANCE)) {
            showToast("খরচ যোগ করার অনুমতি নেই।", isError = true); return
        }
        if (title.isBlank() || amount <= 0.0) {
            showToast("খরচের শিরোনাম ও পরিমাণ দিন।", isError = true); return
        }
        val now = System.currentTimeMillis()
        val exp = Expense(
            id = if (isDemoMode) "exp_${UUID.randomUUID().toString().take(8)}" else "",
            userId = userId,
            title = title.trim(),
            category = category,
            amount = amount,
            paymentMethod = method,
            dateKey = DhakaTime.todayKey(now),
            epochMillis = now,
            notes = notes.trim(),
            createdBy = userId
        )
        val actor = if (_activeRole.value == EmployeeRole.ADMIN) "MAISHA-ADMIN" else _activeRole.value.labelBn
        if (isDemoMode || repository == null) {
            _demoState.update { s ->
                val log = newDemoLog("ADD_EXPENSE", "FINANCE", "খরচ: ${exp.title} (${BdtFormatter.format(exp.amount)})")
                s.copy(expenses = listOf(exp) + s.expenses, auditLogs = listOf(log) + s.auditLogs)
            }
            showToast("খরচ সংরক্ষণ হয়েছে!")
        } else {
            viewModelScope.launch {
                val res = repository.addExpense(exp, actor)
                if (res.isSuccess) showToast("খরচ সংরক্ষণ হয়েছে!")
                else showToast(res.exceptionOrNull()?.localizedMessage ?: "খরচ সংরক্ষণ ব্যর্থ", isError = true)
            }
        }
    }

    fun saveEmployee(employee: Employee) {
        if (!hasPermission(AppPermission.EMPLOYEES)) {
            showToast("শুধুমাত্র অ্যাডমিন কর্মচারী ব্যবস্থাপনা করতে পারবেন।", isError = true); return
        }
        if (employee.name.isBlank() || employee.employeeCode.isBlank()) {
            showToast("কর্মচারীর নাম ও আইডি আবশ্যক।", isError = true); return
        }
        val actor = "MAISHA-ADMIN"
        if (isDemoMode || repository == null) {
            _demoState.update { s ->
                val isNew = employee.id.isBlank()
                val saved = if (isNew) employee.copy(id = "emp_${UUID.randomUUID().toString().take(8)}", userId = userId) else employee
                val nextEmps = if (isNew) s.employees + saved else s.employees.map { if (it.id == saved.id) saved else it }
                val log = newDemoLog("SAVE_EMPLOYEE", "EMPLOYEES", "কর্মচারী: ${saved.name} (${saved.role})")
                s.copy(employees = nextEmps, auditLogs = listOf(log) + s.auditLogs)
            }
            showToast("কর্মচারী তথ্য সংরক্ষণ হয়েছে!")
        } else {
            viewModelScope.launch {
                val res = repository.saveEmployee(employee, actor)
                if (res.isSuccess) showToast("কর্মচারী তথ্য সংরক্ষণ হয়েছে!")
                else showToast(res.exceptionOrNull()?.localizedMessage ?: "ব্যর্থ হয়েছে", isError = true)
            }
        }
    }

    fun updateSettings(settings: BusinessSettings) {
        if (!hasPermission(AppPermission.SETTINGS)) {
            showToast("সেটিংস পরিবর্তনের অনুমতি নেই।", isError = true); return
        }
        if (isDemoMode || repository == null) {
            _demoState.update { s ->
                val log = newDemoLog("UPDATE_SETTINGS", "SETTINGS", "কস্টিং মেথড: ${CostingMethod.safeValueOf(settings.costingMethod).labelBn}")
                s.copy(settings = settings, auditLogs = listOf(log) + s.auditLogs)
            }
            showToast("সেটিংস আপডেট হয়েছে!")
        } else {
            viewModelScope.launch {
                val res = repository.updateSettings(settings, "MAISHA-ADMIN")
                if (res.isSuccess) showToast("সেটিংস আপডেট হয়েছে!")
                else showToast(res.exceptionOrNull()?.localizedMessage ?: "আপডেট ব্যর্থ", isError = true)
            }
        }
    }

    fun resetDemoData() {
        if (isDemoMode) {
            _demoState.value = DemoDataStore.createSeedSnapshot()
            _saleCart.value = emptyList()
            _purchaseCart.value = emptyList()
            showToast("ডেমো ডেটা রিসেট হয়েছে!")
        }
    }

    private fun newDemoLog(action: String, module: String, summary: String): AuditLog {
        val now = System.currentTimeMillis()
        return AuditLog(
            id = "log_${UUID.randomUUID().toString().take(8)}",
            userId = userId,
            action = action,
            module = module,
            summary = summary,
            actorName = if (_activeRole.value == EmployeeRole.ADMIN) "MAISHA-ADMIN" else _activeRole.value.labelBn,
            dateKey = DhakaTime.todayKey(now),
            epochMillis = now
        )
    }
}
