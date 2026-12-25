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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.window.DialogProperties
import com.example.data.BdtFormatter
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.Product
import com.example.model.ProductCategory
import com.example.model.STANDARD_BRANDS
import com.example.ui.components.BrandChipBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MaishaSearchBar
import com.example.ui.components.StockBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun ProductsScreen(
    products: List<Product>,
    suppliers: List<Party>,
    unitCostMap: Map<String, Double>,
    lowStockOnlyInitial: Boolean = false,
    onSaveProduct: (Product) -> Unit,
    onAddToSale: (Product) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<ProductCategory?>(null) }
    var selectedBrand by remember { mutableStateOf<String?>(null) }
    var lowStockOnly by remember { mutableStateOf(lowStockOnlyInitial) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showForm by remember { mutableStateOf(false) }

    val filtered = remember(products, query, selectedCategory, selectedBrand, lowStockOnly) {
        products.filter { p ->
            val q = query.trim().lowercase()
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.sku.lowercase().contains(q) ||
                p.barcode.lowercase().contains(q) ||
                p.brand.lowercase().contains(q) ||
                p.size.lowercase().contains(q)
            val matchCat = selectedCategory == null || p.category == selectedCategory?.name
            val matchBrand = selectedBrand == null || p.brand.equals(selectedBrand, ignoreCase = true)
            val matchLow = !lowStockOnly || p.currentStock <= p.minStock
            matchQuery && matchCat && matchBrand && matchLow
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingProduct = null
                    showForm = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("add_product_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "নতুন পণ্য যোগ করুন")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaishaSearchBar(
                    query = query,
                    onQueryChange = { query = it },
                    placeholder = "নাম, SKU, বারকোড বা সাইজ দিয়ে খুঁজুন...",
                    modifier = Modifier.testTag("product_search_input")
                )

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null && !lowStockOnly,
                        onClick = { selectedCategory = null; lowStockOnly = false },
                        label = { Text("সব (${products.size})") }
                    )
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text("কম স্টক") }
                    )
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                            label = { Text(cat.labelBn) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    STANDARD_BRANDS.take(6).forEach { brand ->
                        FilterChip(
                            selected = selectedBrand == brand,
                            onClick = { selectedBrand = if (selectedBrand == brand) null else brand },
                            label = { Text(brand, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily)) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Outlined.Inventory2,
                    title = "কোনো পণ্য পাওয়া যায়নি",
                    message = "অন্য নাম/কোড দিয়ে খুঁজুন অথবা '+' বাটনে ট্যাপ করে নতুন পণ্য যোগ করুন।",
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { p ->
                        val cat = ProductCategory.safeValueOf(p.category)
                        val calcUnitCost = unitCostMap[p.id] ?: p.purchaseCost
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            BrandChipBadge(p.brand)
                                            Text(
                                                text = cat.labelBn,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = buildString {
                                                append("SKU: ${p.sku}")
                                                if (p.size.isNotBlank()) append(" • ${p.size}")
                                                if (p.model.isNotBlank()) append(" • ${p.model}")
                                            },
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (p.barcode.isNotBlank()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Outlined.QrCode2, contentDescription = "বারকোড", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(Modifier.width(4.dp))
                                                Text(p.barcode, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = {
                                            editingProduct = p
                                            showForm = true
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "সম্পাদনা", modifier = Modifier.size(20.dp))
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StockBadge(p.currentStock, p.minStock, p.unit)
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = BdtFormatter.format(p.sellingPrice),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = LocalMaishaColors.current.profit
                                        )
                                        Text(
                                            text = "ক্রয় খরচ: ${BdtFormatter.format(calcUnitCost)} • MRP: ${BdtFormatter.format(p.mrp)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (p.currentStock > 0L) {
                                    OutlinedButton(
                                        onClick = { onAddToSale(p) },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("বিক্রয় কার্টে যোগ করুন")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        ProductFormDialog(
            initial = editingProduct,
            suppliers = suppliers.filter { it.partyType == PartyType.SUPPLIER.name },
            onDismiss = { showForm = false },
            onSave = {
                onSaveProduct(it)
                showForm = false
            }
        )
    }
}

@Composable
private fun ProductFormDialog(
    initial: Product?,
    suppliers: List<Party>,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var barcode by remember { mutableStateOf(initial?.barcode.orEmpty()) }
    var category by remember { mutableStateOf(ProductCategory.safeValueOf(initial?.category)) }
    var brand by remember { mutableStateOf(initial?.brand?.ifBlank { "DUNLOP" } ?: "DUNLOP") }
    var model by remember { mutableStateOf(initial?.model.orEmpty()) }
    var size by remember { mutableStateOf(initial?.size.orEmpty()) }
    var unit by remember { mutableStateOf(initial?.unit?.ifBlank { "পিস" } ?: "পিস") }
    var dealerPrice by remember { mutableStateOf(if ((initial?.dealerPrice ?: 0.0) > 0) initial?.dealerPrice.toString() else "") }
    var mrp by remember { mutableStateOf(if ((initial?.mrp ?: 0.0) > 0) initial?.mrp.toString() else "") }
    var sellingPrice by remember { mutableStateOf(if ((initial?.sellingPrice ?: 0.0) > 0) initial?.sellingPrice.toString() else "") }
    var purchaseCost by remember { mutableStateOf(if ((initial?.purchaseCost ?: 0.0) > 0) initial?.purchaseCost.toString() else "") }
    var openingStock by remember { mutableStateOf((initial?.openingStock ?: 0L).toString()) }
    var currentStock by remember { mutableStateOf((initial?.currentStock ?: 0L).toString()) }
    var minStock by remember { mutableStateOf((initial?.minStock ?: 2L).toString()) }
    var supplierName by remember { mutableStateOf(initial?.supplierName.orEmpty()) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (initial == null) "নতুন পণ্য যোগ করুন" else "পণ্য সম্পাদনা",
                    style = MaterialTheme.typography.titleLarge
                )

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("পণ্যের নাম *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU কোড *") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("বারকোড") }, modifier = Modifier.weight(1f), singleLine = true)
                }

                Text("ক্যাটাগরি", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat.labelBn) })
                    }
                }

                Text("ব্র্যান্ড", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    STANDARD_BRANDS.forEach { b ->
                        FilterChip(selected = brand == b, onClick = { brand = b }, label = { Text(b) })
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("মডেল") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = size, onValueChange = { size = it }, label = { Text("সাইজ") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("একক") }, modifier = Modifier.width(84.dp), singleLine = true)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchaseCost,
                        onValueChange = { purchaseCost = it },
                        label = { Text("ক্রয় মূল্য (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dealerPrice,
                        onValueChange = { dealerPrice = it },
                        label = { Text("ডিলার মূল্য") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = mrp,
                        onValueChange = { mrp = it },
                        label = { Text("MRP (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = sellingPrice,
                        onValueChange = { sellingPrice = it },
                        label = { Text("বিক্রয় মূল্য *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = openingStock,
                        onValueChange = { openingStock = it; if (initial == null) currentStock = it },
                        label = { Text("প্রারম্ভিক স্টক") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = currentStock,
                        onValueChange = { currentStock = it },
                        label = { Text("বর্তমান স্টক") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = minStock,
                        onValueChange = { minStock = it },
                        label = { Text("সর্বনিম্ন") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.8f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = supplierName,
                    onValueChange = { supplierName = it },
                    label = { Text("সাপ্লায়ার") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                if (suppliers.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        suppliers.forEach { sup ->
                            FilterChip(
                                selected = supplierName == sup.name,
                                onClick = { supplierName = sup.name },
                                label = { Text(sup.name) }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            val open = openingStock.toLongOrNull() ?: 0L
                            val cur = currentStock.toLongOrNull() ?: open
                            val matchedSup = suppliers.firstOrNull { it.name == supplierName }
                            onSave(
                                (initial ?: Product()).copy(
                                    name = name.trim(),
                                    sku = sku.trim(),
                                    barcode = barcode.trim(),
                                    category = category.name,
                                    brand = brand,
                                    model = model.trim(),
                                    size = size.trim(),
                                    unit = unit.trim().ifBlank { "পিস" },
                                    dealerPrice = dealerPrice.toDoubleOrNull() ?: 0.0,
                                    mrp = mrp.toDoubleOrNull() ?: 0.0,
                                    sellingPrice = sellingPrice.toDoubleOrNull() ?: 0.0,
                                    purchaseCost = purchaseCost.toDoubleOrNull() ?: 0.0,
                                    openingStock = open,
                                    currentStock = cur,
                                    minStock = minStock.toLongOrNull() ?: 2L,
                                    supplierId = matchedSup?.id.orEmpty(),
                                    supplierName = supplierName.trim()
                                )
                            )
                        },
                        enabled = name.isNotBlank() && sku.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_product_button")
                    ) {
                        Text("সংরক্ষণ করুন")
                    }
                }
            }
        }
    }
}
