package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.BdtFormatter
import com.example.data.DhakaTime
import com.example.model.Party
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.PaymentRecord
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMaishaColors

@Composable
fun AccountsScreen(
    parties: List<Party>,
    payments: List<PaymentRecord>,
    onSaveParty: (Party) -> Unit,
    onRecordPayment: (party: Party, amount: Double, method: String, refNo: String, notes: String) -> Unit
) {
    val colors = LocalMaishaColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Customer, 1 = Supplier, 2 = History
    var showAddParty by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<Party?>(null) }

    val customers = remember(parties) { parties.filter { it.partyType == PartyType.CUSTOMER.name } }
    val suppliers = remember(parties) { parties.filter { it.partyType == PartyType.SUPPLIER.name } }

    Scaffold(
        floatingActionButton = {
            if (selectedTab < 2) {
                FloatingActionButton(
                    onClick = { showAddParty = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("add_party_fab")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "নতুন অ্যাকাউন্ট")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("কাস্টমার (${customers.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("সাপ্লায়ার (${suppliers.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("পেমেন্ট হিস্ট্রি") })
            }

            if (selectedTab == 2) {
                if (payments.isEmpty()) {
                    EmptyStateCard(
                        icon = Icons.Outlined.Payments,
                        title = "কোনো পেমেন্ট রেকর্ড নেই",
                        message = "বাকি আদায় বা সাপ্লায়ার পরিশোধ করলে এখানে তালিকা দেখাবে।",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(payments, key = { it.id }) { pay ->
                            val isIn = pay.direction == "IN"
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pay.partyName, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = "${PaymentMethod.safeValueOf(pay.paymentMethod).labelBn} • ${DhakaTime.formatDateTimeBn(pay.epochMillis)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (pay.referenceNo.isNotBlank()) {
                                            Text("রেফ: ${pay.referenceNo}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily))
                                        }
                                    }
                                    Text(
                                        text = "${if (isIn) "+" else "-"} ${BdtFormatter.format(pay.amount)}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (isIn) colors.profit else colors.danger
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val list = if (selectedTab == 0) customers else suppliers
                val isCustomer = selectedTab == 0
                val totalDue = list.filter { it.balanceDue > 0 }.sumOf { it.balanceDue }

                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isCustomer) colors.warningContainer else colors.dangerContainer
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isCustomer) "মোট কাস্টমার পাওনা" else "মোট সাপ্লায়ার দেনা",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (isCustomer) colors.onWarningContainer else colors.onDangerContainer
                                )
                                Text(
                                    text = BdtFormatter.format(totalDue),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (isCustomer) colors.onWarningContainer else colors.onDangerContainer
                                )
                            }
                        }
                    }

                    if (list.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.People,
                                title = if (isCustomer) "কোনো কাস্টমার নেই" else "কোনো সাপ্লায়ার নেই",
                                message = "'+' বাটনে ট্যাপ করে নতুন অ্যাকাউন্ট যোগ করুন।"
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { party ->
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(party.name, style = MaterialTheme.typography.titleMedium)
                                            if (party.phone.isNotBlank()) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text(" ${party.phone}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            if (party.address.isNotBlank()) {
                                                Text(party.address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = if (isCustomer) "বাকি পাওনা" else "দেনা",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = BdtFormatter.format(party.balanceDue),
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = if (party.balanceDue > 0) colors.danger else colors.profit
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "মোট লেনদেন: ${BdtFormatter.format(party.totalVolume)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(
                                            onClick = { paymentTarget = party },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(if (isCustomer) "টাকা আদায়" else "টাকা পরিশোধ")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddParty) {
        AddPartyDialog(
            defaultType = if (selectedTab == 0) PartyType.CUSTOMER else PartyType.SUPPLIER,
            onDismiss = { showAddParty = false },
            onSave = { onSaveParty(it); showAddParty = false }
        )
    }

    paymentTarget?.let { party ->
        RecordPaymentDialog(
            party = party,
            onDismiss = { paymentTarget = null },
            onSubmit = { amt, method, refNo, notes ->
                onRecordPayment(party, amt, method, refNo, notes)
                paymentTarget = null
            }
        )
    }
}

@Composable
private fun AddPartyDialog(
    defaultType: PartyType,
    onDismiss: () -> Unit,
    onSave: (Party) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(defaultType) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("নতুন ${type.labelBn} যোগ করুন", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PartyType.entries.forEach { pt ->
                        FilterChip(selected = type == pt, onClick = { type = pt }, label = { Text(pt.labelBn) })
                    }
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("মোবাইল নম্বর") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("ঠিকানা") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("নোট") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("বাতিল") }
                    Button(
                        onClick = { onSave(Party(partyType = type.name, name = name, phone = phone, address = address, notes = notes)) },
                        enabled = name.isNotBlank(),
                        modifier = Modifier.weight(1f)
                    ) { Text("সংরক্ষণ") }
                }
            }
        }
    }
}

@Composable
private fun RecordPaymentDialog(
    party: Party,
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: String, refNo: String, notes: String) -> Unit
) {
    var amount by remember { mutableStateOf(if (party.balanceDue > 0) party.balanceDue.toLong().toString() else "") }
    var method by remember { mutableStateOf("CASH") }
    var refNo by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (party.partyType == PartyType.CUSTOMER.name) "টাকা আদায় — ${party.name}"
                    else "টাকা পরিশোধ — ${party.name}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("বর্তমান বাকি: ${BdtFormatter.format(party.balanceDue)}", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("টাকার পরিমাণ (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CASH" to "নগদ", "BKASH" to "বিকাশ", "BANK" to "ব্যাংক").forEach { (k, label) ->
                        FilterChip(selected = method == k, onClick = { method = k }, label = { Text(label) })
                    }
                }
                OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("রেফারেন্স / TRX নং") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("মন্তব্য") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("বাতিল") }
                    Button(
                        onClick = { onSubmit(amount.toDoubleOrNull() ?: 0.0, method, refNo, notes) },
                        enabled = (amount.toDoubleOrNull() ?: 0.0) > 0.0,
                        modifier = Modifier.weight(1f)
                    ) { Text("জমা দিন") }
                }
            }
        }
    }
}
