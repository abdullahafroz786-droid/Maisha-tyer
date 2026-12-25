package com.example.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BdtFormatter
import com.example.data.DhakaTime
import com.example.data.PdfPrintHelper
import com.example.data.PrintLayoutMode
import com.example.model.BusinessSettings
import com.example.model.BusinessTransaction
import com.example.model.PaymentMethod
import com.example.model.TxType
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun PrintPreviewDialog(
    transaction: BusinessTransaction,
    settings: BusinessSettings,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(PrintLayoutMode.A4_INVOICE) }
    val isThermal = mode == PrintLayoutMode.THERMAL_80MM
    val isChallan = mode == PrintLayoutMode.CHALLAN_A4

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("প্রিন্ট প্রিভিউ ও PDF", style = MaterialTheme.typography.titleLarge)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "বন্ধ করুন")
                    }
                }

                // Layout selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrintLayoutMode.entries.forEach { layout ->
                        FilterChip(
                            selected = mode == layout,
                            onClick = { mode = layout },
                            label = { Text(layout.labelBn, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Paper preview box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .then(if (isThermal) Modifier.width(260.dp) else Modifier.fillMaxWidth())
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(8.dp))
                            .padding(if (isThermal) 12.dp else 18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = settings.businessName,
                            style = if (isThermal) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                            color = Color(0xFF0F2A44),
                            fontWeight = FontWeight.Bold,
                            textAlign = if (isThermal) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${settings.businessNameEn} • ${settings.phone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF475569),
                            textAlign = if (isThermal) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = when {
                                isChallan -> "ডেলিভারি চালান (CHALLAN)"
                                else -> "${TxType.safeValueOf(transaction.txType).labelBn} ইনভয়েস"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFD97706),
                            textAlign = if (isThermal) TextAlign.Center else TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider(color = Color(0xFFCBD5E1))
                        Text(
                            text = "নং: ${if (isChallan && transaction.challanNo.isNotBlank()) transaction.challanNo else transaction.invoiceNo}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "তারিখ: ${DhakaTime.formatDateTimeBn(transaction.epochMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155)
                        )
                        Text(
                            text = "ক্রেতা/পক্ষ: ${transaction.partyName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155)
                        )
                        Text(
                            text = "পেমেন্ট: ${PaymentMethod.safeValueOf(transaction.paymentMethod).labelBn}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF334155)
                        )
                        HorizontalDivider(color = Color(0xFFCBD5E1))

                        transaction.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.bodySmall, color = Color(0xFF0F172A), fontWeight = FontWeight.Medium)
                                    Text(
                                        text = if (isChallan) "${item.quantity} ${item.unit}"
                                        else "${item.quantity} ${item.unit} × ${BdtFormatter.format(item.unitPrice)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF64748B)
                                    )
                                }
                                if (!isChallan) {
                                    Text(
                                        text = BdtFormatter.format(item.lineTotal),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0xFFCBD5E1))
                        if (!isChallan) {
                            PreviewTotalRow("উপ-মোট", BdtFormatter.format(transaction.subtotal), bold = false)
                            if (transaction.discount > 0.0) {
                                PreviewTotalRow("ছাড়", "- ${BdtFormatter.format(transaction.discount)}", bold = false)
                            }
                            PreviewTotalRow("সর্বমোট বিল", BdtFormatter.format(transaction.totalAmount), bold = true)
                            PreviewTotalRow("পরিশোধিত", BdtFormatter.format(transaction.paidAmount), bold = false)
                            PreviewTotalRow("বাকি", BdtFormatter.format(transaction.dueAmount), bold = transaction.dueAmount > 0.0)
                        } else {
                            Text(
                                text = "মোট আইটেম সংখ্যা: ${transaction.items.sumOf { it.quantity }}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFF0F172A)
                            )
                            Spacer(Modifier.height(22.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("গ্রহীতার স্বাক্ষর", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                                Text("বিক্রেতার স্বাক্ষর", style = MaterialTheme.typography.labelSmall, color = Color(0xFF475569))
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = settings.footerNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            try {
                                val file = PdfPrintHelper.generateInvoicePdf(context, transaction, settings, mode)
                                PdfPrintHelper.sharePdf(context, file)
                            } catch (e: Exception) {
                                Toast.makeText(context, "PDF ত্রুটি: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("PDF শেয়ার")
                    }
                    Button(
                        onClick = {
                            try {
                                PdfPrintHelper.printInvoice(context, transaction, settings, mode)
                            } catch (e: Exception) {
                                Toast.makeText(context, "প্রিন্ট ত্রুটি: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_invoice_button")
                    ) {
                        Icon(Icons.Outlined.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("প্রিন্ট করুন")
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewTotalRow(label: String, value: String, bold: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall,
            color = Color(0xFF0F172A)
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodySmall).copy(
                fontFamily = JetBrainsMonoFamily
            ),
            color = Color(0xFF0F172A)
        )
    }
}
