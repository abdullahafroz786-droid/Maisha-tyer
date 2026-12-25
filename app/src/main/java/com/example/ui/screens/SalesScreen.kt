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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.BdtFormatter
import com.example.model.CartLine
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.ui.components.BrandChipBadge
import com.example.ui.components.MaishaSearchBar
import com.example.ui.components.StockBadge
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun TransactionBuilderScreen(
    isPurchase: Boolean,
    products: List<Product>,
    parties: List<Party>,
    cart: List<CartLine>,
    onAddToCart: (Product) -> Unit,
    onUpdateLine: (productId: String, qty: Long, price: Double) -> Unit,
    onClearCart: () -> Unit,
    onSubmit: (
        party: Party?,
        customName: String,
        discount: Double,
        paidAmount: Double,
        paymentMethod: String,
        notes: String
    ) -> Unit
) {
    val colors = LocalMaishaColors.current
    var query by remember { mutableStateOf("") }
    var selectedParty by remember { mutableStateOf<Party?>(null) }
    var customPartyName by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var notes by remember { mutableStateOf("") }
    var fullPaidAuto by remember { mutableStateOf(true) }

    val relevantParties = remember(parties, isPurchase) {
        val targetType = if (isPurchase) PartyType.SUPPLIER.name else PartyType.CUSTOMER.name
        parties.filter { it.partyType == targetType }
    }

    val filteredProducts = remember(products, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) products else products.filter {
            it.name.lowercase().contains(q) ||
                it.sku.lowercase().contains(q) ||
                it.barcode.lowercase().contains(q) ||
                it.brand.lowercase().contains(q)
        }
    }

    val subtotal = cart.sumOf { it.lineTotal }
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val total = (subtotal - discount).coerceAtLeast(0.0)
    val effectivePaid = when {
        paymentMethod == PaymentMethod.CREDIT -> 0.0
        fullPaidAuto && paidText.isBlank() -> total
        else -> (paidText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, total)
    }
    val due = (total - effectivePaid).coerceAtLeast(0.0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MaishaSearchBar(
                query = query,
                onQueryChange = { query = it },
                placeholder = "পণ্য যোগ করতে নাম/SKU/বারকোড লিখুন...",
                modifier = Modifier.testTag(if (isPurchase) "purchase_search" else "sale_search")
            )
        }

        // Quick product picker
        item {
            Text(
                text = if (isPurchase) "ক্রয়ের জন্য পণ্য নির্বাচন করুন" else "বিক্রয়ের জন্য পণ্য নির্বাচন করুন",
                style = MaterialTheme.typography.titleSmall
            )
        }

        items(filteredProducts.take(8), key = { it.id }) { p ->
            val canAdd = isPurchase || p.currentStock > 0L
            Surface(
                onClick = { if (canAdd) onAddToCart(p) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            BrandChipBadge(p.brand)
                            StockBadge(p.currentStock, p.minStock, p.unit)
                        }
                        Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (isPurchase) "সর্বশেষ ক্রয়: ${BdtFormatter.format(p.purchaseCost)}"
                            else "বিক্রয় দর: ${BdtFormatter.format(p.sellingPrice)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = if (isPurchase) MaterialTheme.colorScheme.primary else colors.profit
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (canAdd) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "যোগ করুন", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("যোগ", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Cart summary
        if (cart.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isPurchase) "ক্রয় তালিকা (${cart.size})" else "বিক্রয় কার্ট (${cart.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            OutlinedButton(onClick = onClearCart) {
                                Text("খালি করুন", style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        cart.forEach { line ->
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(line.product.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${BdtFormatter.format(line.unitPrice)} × ${line.quantity} = ${BdtFormatter.format(line.lineTotal)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = colors.profit
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onUpdateLine(line.product.id, line.quantity - 1, line.unitPrice) }) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "কমান", modifier = Modifier.size(18.dp))
                                    }
                                    Text(
                                        text = "${line.quantity}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily)
                                    )
                                    IconButton(onClick = { onUpdateLine(line.product.id, line.quantity + 1, line.unitPrice) }) {
                                        Icon(Icons.Outlined.Add, contentDescription = "বাড়ান", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onUpdateLine(line.product.id, 0, line.unitPrice) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "মুছুন", tint = colors.danger, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                        // Party picker
                        Text(
                            text = if (isPurchase) "সাপ্লায়ার নির্বাচন করুন" else "কাস্টমার নির্বাচন করুন",
                            style = MaterialTheme.typography.labelMedium
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = selectedParty == null,
                                onClick = { selectedParty = null },
                                label = { Text(if (isPurchase) "অন্যান্য" else "সাধারণ ক্রেতা") }
                            )
                            relevantParties.forEach { p ->
                                FilterChip(
                                    selected = selectedParty?.id == p.id,
                                    onClick = { selectedParty = p; customPartyName = p.name },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                        if (selectedParty == null) {
                            OutlinedTextField(
                                value = customPartyName,
                                onValueChange = { customPartyName = it },
                                label = { Text(if (isPurchase) "সাপ্লায়ারের নাম" else "কাস্টমারের নাম") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }

                        // Payment method
                        Text("পেমেন্ট মাধ্যম", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PaymentMethod.entries.forEach { pm ->
                                FilterChip(
                                    selected = paymentMethod == pm,
                                    onClick = {
                                        paymentMethod = pm
                                        if (pm == PaymentMethod.CREDIT) {
                                            fullPaidAuto = false
                                            paidText = "0"
                                        }
                                    },
                                    label = { Text(pm.labelBn) }
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it },
                                label = { Text("ছাড় (৳)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = paidText,
                                onValueChange = { paidText = it; fullPaidAuto = false },
                                label = { Text("জমা/পরিশোধ (৳)") },
                                placeholder = { Text(BdtFormatter.formatPlain(total)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("নোট (ঐচ্ছিক)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )

                        // Totals summary
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SummaryLine("উপ-মোট", BdtFormatter.format(subtotal))
                                if (discount > 0.0) SummaryLine("ছাড়", "- ${BdtFormatter.format(discount)}")
                                SummaryLine("সর্বমোট বিল", BdtFormatter.format(total), bold = true)
                                SummaryLine("পরিশোধিত", BdtFormatter.format(effectivePaid), color = colors.profit)
                                SummaryLine("বাকি", BdtFormatter.format(due), color = if (due > 0.0) colors.danger else MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Button(
                            onClick = {
                                onSubmit(selectedParty, customPartyName, discount, effectivePaid, paymentMethod.name, notes)
                                discountText = ""
                                paidText = ""
                                notes = ""
                                fullPaidAuto = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag(if (isPurchase) "submit_purchase_button" else "submit_sale_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPurchase) MaterialTheme.colorScheme.primary else colors.profit
                            )
                        ) {
                            Text(
                                text = if (isPurchase) "ক্রয় সম্পন্ন ও স্টক বৃদ্ধি করুন" else "বিক্রয় সম্পন্ন ও ইনভয়েস তৈরি করুন",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun SummaryLine(
    label: String,
    value: String,
    bold: Boolean = false,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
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
