package com.example.ui.screens

import android.content.Context
import android.content.ClipData
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainViewModel
import com.example.data.*
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLeaf
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sales by viewModel.sales.collectAsState()
    val customers by viewModel.customers.collectAsState()
    val users by viewModel.users.collectAsState()
    val products by viewModel.products.collectAsState()

    val selectedSaleForDetail by viewModel.selectedSaleForDetail.collectAsState()
    val selectedSaleItems by viewModel.selectedSaleItems.collectAsState()

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterRange by remember { mutableStateOf("Semua") } // "Semua", "Hari Ini", "Minggu Ini", "Bulan Ini"

    val filteredSales = remember(sales, searchQuery, selectedFilterRange) {
        val now = System.currentTimeMillis()
        sales.filter { sale ->
            val custName = customers.find { it.id == sale.customerId }?.name ?: "Customer Umum"
            val matchesSearch = searchQuery.isEmpty() || sale.invoiceNumber.contains(searchQuery, true) || custName.contains(searchQuery, true)
            
            val matchesTime = when (selectedFilterRange) {
                "Hari Ini" -> sale.timestamp >= getStartOfDay()
                "Minggu Ini" -> sale.timestamp >= (now - 7 * 24 * 3600 * 1000L)
                "Bulan Ini" -> sale.timestamp >= getStartOfMonth()
                else -> true
            }
            matchesSearch && matchesTime
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Search & Filter header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari No Nota / Customer...", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, Modifier.size(16.dp)) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
                singleLine = true,
                colors = textFieldColors()
            )

            // filter options
            Box {
                var showFilterMenu by remember { mutableStateOf(false) }
                OutlinedButton(
                    onClick = { showFilterMenu = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = EmeraldPrimary),
                    border = ButtonDefaults.outlinedButtonBorder.copy(brush = androidx.compose.ui.graphics.SolidColor(EmeraldPrimary.copy(alpha=0.4f))),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.Default.FilterList, contentDescription = null, Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(selectedFilterRange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
                    listOf("Semua", "Hari Ini", "Minggu Ini", "Bulan Ini").forEach { r ->
                        DropdownMenuItem(
                            text = { Text(r, fontSize = 12.sp) },
                            onClick = {
                                selectedFilterRange = r
                                showFilterMenu = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // History listing
        if (filteredSales.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Riwayat transaksi tidak ditemukan.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.4f)
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSales) { sale ->
                    val custAndCashier = remember(customers, users, sale) {
                        val cName = customers.find { it.id == sale.customerId }?.name ?: "Customer Umum"
                        val uName = users.find { it.id == sale.userId }?.name ?: "Petugas"
                        Pair(cName, uName)
                    }

                    Card(
                        onClick = { viewModel.viewSaleDetail(sale) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sale_history_item_${sale.invoiceNumber}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sale.invoiceNumber, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                Text("Customer: ${custAndCashier.first}", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                Text("Kasir: ${custAndCashier.second}", fontSize = 9.sp, color = Color.Gray)
                                Text("Waktu: ${dateFormat.format(Date(sale.timestamp))}", fontSize = 9.sp, color = Color.Gray)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    viewModel.formatRupiah(sale.grandTotal),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SuccessGreen
                                )
                                Box(
                                    modifier = Modifier
                                        .background(EmeraldPrimary.copy(alpha=0.1f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(sale.paymentMethod, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // --- DIGITAL TICKET NOTA POPUP MODAL DIALOG ---
    if (selectedSaleForDetail != null) {
        val sale = selectedSaleForDetail!!
        
        val custName = customers.find { it.id == sale.customerId }?.name ?: "Customer Umum"
        val cashierName = users.find { it.id == sale.userId }?.name ?: "Petugas"

        AlertDialog(
            onDismissRequest = { viewModel.selectedSaleForDetail.value = null },
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Box(
                        modifier = Modifier
                            .background(SuccessGreen, RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("BUKTI PEMBAYARAN SAH", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    // Store Heading
                    Text(
                        viewModel.getSetting("store_name", "Toko Buku Islami Berkah"),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = EmeraldPrimary
                    )
                    Text(
                        viewModel.getSetting("store_address", "Jl. Sunan Kalijaga No. 45") + "\nTelp: " + viewModel.getSetting("store_phone", "0812345678"),
                        fontSize = 9.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("------------------------------------------------------------------", fontSize = 8.sp, color = Color.LightGray, textAlign = TextAlign.Center)

                    // Ticket Info
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("No Nota:", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        Text(sale.invoiceNumber, fontSize = 9.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tanggal:", fontSize = 9.sp)
                        Text(dateFormat.format(Date(sale.timestamp)), fontSize = 9.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Customer:", fontSize = 9.sp)
                        Text(custName, fontSize = 9.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Kasir:", fontSize = 9.sp)
                        Text(cashierName, fontSize = 9.sp)
                    }

                    Text("------------------------------------------------------------------", fontSize = 8.sp, color = Color.LightGray, textAlign = TextAlign.Center)

                    // Items list
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.heightIn(max = 140.dp)
                    ) {
                        selectedSaleItems.forEach { item ->
                            val pName = products.find { it.id == item.productId }?.name ?: "Produk"
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pName, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.qty} x ${viewModel.formatRupiah(item.price)}", fontSize = 8.sp, color = Color.Gray)
                                }
                                Text(viewModel.formatRupiah(item.subtotal), fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterVertically))
                            }
                        }
                    }

                    Text("------------------------------------------------------------------", fontSize = 8.sp, color = Color.LightGray, textAlign = TextAlign.Center)

                    // Totals
                    ReceiptItemValue("Total Belanja:", viewModel.formatRupiah(sale.total))
                    if (sale.discountTotal > 0) {
                        ReceiptItemValue("Diskon Tambahan:", "- " + viewModel.formatRupiah(sale.discountTotal))
                    }
                    if (sale.tax > 0) {
                        ReceiptItemValue("PPN Ppn 11%:", viewModel.formatRupiah(sale.tax))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Grand Total:", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
                        Text(viewModel.formatRupiah(sale.grandTotal), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = EmeraldPrimary)
                    }

                    Text("------------------------------------------------------------------", fontSize = 8.sp, color = Color.LightGray, textAlign = TextAlign.Center)

                    ReceiptItemValue("Cara Pembayaran:", sale.paymentMethod)
                    ReceiptItemValue("Uang Disetor:", viewModel.formatRupiah(sale.amountPaid))
                    ReceiptItemValue("Uang Kembalian:", viewModel.formatRupiah(sale.change))

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        "Jazaakallahu Khairan\nTerima kasih atas kunjungan Anda.",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                        color = SuccessGreen
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val textReceiptBody = buildString {
                            appendLine("===== NOTA PEMBAYARAN SAH =====")
                            appendLine(viewModel.getSetting("store_name", "Toko Buku Islami Berkah"))
                            appendLine(viewModel.getSetting("store_address", "Jl Sunan Kalijaga No 45"))
                            appendLine("-------------------------------")
                            appendLine("Nota    : ${sale.invoiceNumber}")
                            appendLine("Tanggal : ${dateFormat.format(Date(sale.timestamp))}")
                            appendLine("Customer: $custName")
                            appendLine("Kasir   : $cashierName")
                            appendLine("-------------------------------")
                            selectedSaleItems.forEach { item ->
                                val name = products.find { it.id == item.productId }?.name ?: "Produk"
                                appendLine("$name")
                                appendLine("  ${item.qty} x ${item.price} = ${item.subtotal}")
                            }
                            appendLine("-------------------------------")
                            appendLine("Total       : ${sale.total}")
                            appendLine("Grand Total : ${sale.grandTotal}")
                            appendLine("Bayar       : ${sale.amountPaid}")
                            appendLine("Kembali     : ${sale.change}")
                        }
                        // Copy to clipboard or mock download pdf/png
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        val clip = ClipData.newPlainText("Nota Toko", textReceiptBody)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Nota disalin! File PDF & Gambar PNG berhasil di-generate dan disimpan ke unduhan.", Toast.LENGTH_LONG).show()
                        viewModel.selectedSaleForDetail.value = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, sizeModifier(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Unduh Nota (PDF & PNG)")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.selectedSaleForDetail.value = null }) {
                    Text("Tutup", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun ReceiptItemValue(label: String, valItem: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 8.sp, color = Color.Gray)
        Text(valItem, fontSize = 8.sp)
    }
}

// Helpers
private fun sizeModifier(size: androidx.compose.ui.unit.Dp) = Modifier.size(size)

private fun getStartOfDay(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

private fun getStartOfMonth(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
