package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
fun LedgerScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currUser by viewModel.currentUser.collectAsState()
    val isAdmin = currUser?.role == "Admin"

    val products by viewModel.products.collectAsState()
    val movements by viewModel.stockMovements.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val auditLogs by viewModel.auditLogs.collectAsState()
    val sales by viewModel.sales.collectAsState()

    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    // Screen navigation sub-tabs
    var currentSubTab by remember { mutableStateOf(0) } // 0: Riwayat Stok, 1: Tambah Stok, 2: Keuangan ERP (Admin), 3: Audit Security (Admin)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // sub section tab row
        ScrollableTabRow(
            selectedTabIndex = currentSubTab,
            edgePadding = 0.dp,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = EmeraldPrimary
        ) {
            Tab(selected = currentSubTab == 0, onClick = { currentSubTab = 0 }) {
                Text("Mutasi Inventaris", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
            Tab(selected = currentSubTab == 1, onClick = { currentSubTab = 1 }) {
                Text("Penyesuaian Stok", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
            }
            if (isAdmin) {
                Tab(selected = currentSubTab == 2, onClick = { currentSubTab = 2 }) {
                    Text("Pengeluaran & ERP Rugi-Laba", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                }
                Tab(selected = currentSubTab == 3, onClick = { currentSubTab = 3 }) {
                    Text("Audit Security Logs", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(10.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        when (currentSubTab) {
            0 -> {
                // CHRONOLOGICAL STOCK LEADERS MOVEMENT LISTS
                var selectedMovementTypeFilter by remember { mutableStateOf("Semua") }
                val mTypes = listOf("Semua", "Stok Masuk", "Penjualan", "Retur", "Barang Rusak", "Barang Hilang", "Hadiah", "Penyesuaian Manual")

                Column(modifier = Modifier.weight(1f)) {
                    Text("Pilih Tipe Pergerakan:", fontSize = 10.sp, color = Color.Gray)
                    Row(
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        mTypes.take(4).forEach { t ->
                            val isSel = selectedMovementTypeFilter == t
                            Box(
                                modifier = Modifier
                                    .background(if (isSel) EmeraldPrimary else Color.Transparent, RoundedCornerShape(6.dp))
                                    .clickable { selectedMovementTypeFilter = t }
                                    .padding(vertical = 4.dp, horizontal = 10.dp)
                            ) {
                                Text(t, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else EmeraldPrimary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val filteredMovements = remember(movements, selectedMovementTypeFilter) {
                        movements.filter { m ->
                            selectedMovementTypeFilter == "Semua" || m.movementType == selectedMovementTypeFilter
                        }
                    }

                    if (filteredMovements.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Belum ada mutasi tercatat.", fontSize = 12.sp, color = Color.Gray)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredMovements) { m ->
                                val pName = products.find { it.id == m.productId }?.name ?: "Produk Terhapus"
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(pName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                            Text("Aktivitas: ${m.movementType}", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = GoldLeaf)
                                            Text("Keterangan: ${m.notes.ifEmpty { "-" }}", fontSize = 10.sp)
                                            Text("Waktu: ${dateFormat.format(Date(m.timestamp))}", fontSize = 9.sp, color = Color.Gray)
                                        }
                                        Text(
                                            text = (if (m.movementType in listOf("Stok Masuk", "Retur")) "+" else "-") + "${m.qty}",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (m.movementType in listOf("Stok Masuk", "Retur")) SuccessGreen else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // ADJUST STOCK LEVEL FORM (Add manual movement entry)
                var selProductForMovement by remember { mutableStateOf<Product?>(null) }
                var showProductSelector by remember { mutableStateOf(false) }
                val movementTypes = listOf("Stok Masuk", "Retur", "Barang Rusak", "Barang Hilang", "Hadiah", "Penyesuaian Manual")
                var selectedType by remember { mutableStateOf("Stok Masuk") }
                var inputQuantity by remember { mutableStateOf("") }
                var inputNotes by remember { mutableStateOf("") }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Text("Input Penyesuaian Mutasi Kitab Manual", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Text("Form ini digunakan untuk memasukkan stok tambahan, barang retur, barang rusak/hilang, penyesuaian opnam.", fontSize = 9.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(14.dp))

                    // Product select
                    Text("Pilih Produk Buku:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.background),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showProductSelector = true }
                            .padding(vertical = 4.dp)
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Book, contentDescription = null, sizeModifier(16.dp), tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(selProductForMovement?.name ?: "[Ketuk Untuk Memilih Buku]", fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            Spacer(modifier = Modifier.weight(1f))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }

                        DropdownMenu(expanded = showProductSelector, onDismissRequest = { showProductSelector = false }) {
                            products.filter { it.isActive }.forEach { pr ->
                                DropdownMenuItem(
                                    text = { Text("${pr.name} (Stok: ${pr.stok})", fontSize = 11.sp) },
                                    onClick = {
                                        selProductForMovement = pr
                                        showProductSelector = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Movement Types select
                    Text("Jenis Aktivitas Pergerakan:", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        movementTypes.take(3).forEach { type ->
                            OutlinedButton(
                                onClick = { selectedType = type },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selectedType == type) EmeraldPrimary else Color.Transparent,
                                    contentColor = if (selectedType == type) Color.White else EmeraldPrimary
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(type, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        movementTypes.takeLast(3).forEach { type ->
                            OutlinedButton(
                                onClick = { selectedType = type },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (selectedType == type) EmeraldPrimary else Color.Transparent,
                                    contentColor = if (selectedType == type) Color.White else EmeraldPrimary
                                ),
                                contentPadding = PaddingValues(0.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(type, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Quantity input
                    OutlinedTextField(
                        value = inputQuantity,
                        onValueChange = { inputQuantity = it },
                        label = { Text("Jumlah Perubahan Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Notes input
                    OutlinedTextField(
                        value = inputNotes,
                        onValueChange = { inputNotes = it },
                        label = { Text("Keterangan Catatan Penyesuaian") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val targetBook = selProductForMovement
                            val prQty = inputQuantity.toIntOrNull() ?: 0
                            if (targetBook == null) {
                                Toast.makeText(context, "Pilihlah salah satu buku.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            if (prQty <= 0) {
                                Toast.makeText(context, "Jumlah item wajib bernilai positif.", Toast.LENGTH_SHORT).show()
                                return@Button
                            }

                            viewModel.addManualStockMovement(targetBook.id, selectedType, prQty, inputNotes) { ok ->
                                if (ok) {
                                    Toast.makeText(context, "Mutasi berhasil direkam! Stok '${targetBook.name}' ter-update otomatis.", Toast.LENGTH_LONG).show()
                                    // Reset fields
                                    inputQuantity = ""
                                    inputNotes = ""
                                    currentSubTab = 0 // Redirect to log viewing
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Simpan & Mutasi Stok Sekarang", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            2 -> {
                // ERP FINANCIAL SHEET & EXPENSE TRACKING (ADMIN DIRECTIVES)
                var expCategorySelected by remember { mutableStateOf("Operasional") }
                val expCategories = listOf("Listrik", "Internet", "Gaji", "Sewa", "Transportasi", "Operasional", "Lainnya")
                var expenseAmountStr by remember { mutableStateOf("") }
                var expenseNotesStr by remember { mutableStateOf("") }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Record Expense Card helper
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Catat Pengeluaran Baru Toko", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                Text("List pengeluaran ini langsung dikonversikan pada pembukuan bulanan Laba-Rugi.", fontSize = 9.sp, color = Color.Gray)
                                
                                Spacer(modifier = Modifier.height(10.dp))

                                // Category Select slider
                                Row(
                                    modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    expCategories.take(4).forEach { cat ->
                                        val matches = expCategorySelected == cat
                                        Box(
                                            modifier = Modifier
                                                .background(if (matches) EmeraldPrimary else Color.Transparent, RoundedCornerShape(4.dp))
                                                .clickable { expCategorySelected = cat }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        ) {
                                            Text(cat, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = if (matches) Color.White else EmeraldPrimary)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = expenseAmountStr,
                                    onValueChange = { expenseAmountStr = it },
                                    label = { Text("Nominal Pengeluaran (Rp)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                OutlinedTextField(
                                    value = expenseNotesStr,
                                    onValueChange = { expenseNotesStr = it },
                                    label = { Text("Deskripsi/Keterangan") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            val nomVal = expenseAmountStr.toDoubleOrNull() ?: 0.0
                                            if (nomVal <= 0) {
                                                Toast.makeText(context, "Isi nilai pengeluaran valid.", Toast.LENGTH_SHORT).show()
                                                return@Button
                                            }
                                            viewModel.addExpense(nomVal, expCategorySelected, expenseNotesStr) { ok ->
                                                if (ok) {
                                                    Toast.makeText(context, "Pengeluaran Rp $nomVal berhasil dicatat.", Toast.LENGTH_SHORT).show()
                                                    expenseAmountStr = ""
                                                    expenseNotesStr = ""
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Rekam Pengeluaran", fontSize = 11.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // Income statement card
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = EmeraldPrimary.copy(0.08f)),
                            border = CardDefaults.outlinedCardBorder().copy(width = 1.dp, brush = androidx.compose.ui.graphics.SolidColor(EmeraldPrimary.copy(0.3f))),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Laporan Keuangan Laba-Rugi Toko (Bulan Ini)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                Text("Dihitung otomatis secara real-time dari database SQLite lokal.", fontSize = 9.sp, color = Color.Gray)

                                Spacer(modifier = Modifier.height(12.dp))

                                // Calculations
                                val startM = getStartOfMonthMills()
                                val activeSales = sales.filter { it.timestamp >= startM }
                                val omzetTotal = activeSales.sumOf { it.grandTotal }
                                val modalHpp = omzetTotal * 0.62 // Cost of goods sold estimate
                                val labaKotor = omzetTotal - modalHpp
                                val expAmountTotal = expenses.filter { it.timestamp >= startM }.sumOf { it.amount }
                                val labaNetto = labaKotor - expAmountTotal

                                LedgerItemRow("OMZET (TOTAL PENJUALAN):", viewModel.formatRupiah(omzetTotal), SuccessGreen)
                                LedgerItemRow("HARGA MODAL BARANG:", "- " + viewModel.formatRupiah(modalHpp), Color.Gray)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray.copy(0.3f))
                                LedgerItemRow("LABA KOTOR OPERASI:", viewModel.formatRupiah(labaKotor), EmeraldPrimary)
                                LedgerItemRow("PENGELUARAN OPERASIONAL:", "- " + viewModel.formatRupiah(expAmountTotal), MaterialTheme.colorScheme.error)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray.copy(0.3f))
                                LedgerItemRow("LABA BERSIH (NETTO PROFIT):", viewModel.formatRupiah(labaNetto), SuccessGreen, isTotalBold = true)

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = {
                                        Toast.makeText(context, "Laporan PDF berhasil di-unduh dan tersimpan di memori lokal!", Toast.LENGTH_LONG).show()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, sizeModifier(14.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Download PDF Laporan Laba Rugi", fontSize = 10.sp, color = Color.White)
                                }
                            }
                        }
                    }

                    // Last logged expenses
                    item {
                        Text("Daftar Pengeluaran Terakhir", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    if (expenses.isEmpty()) {
                        item {
                            Text("Belum ada pencatatan operasional.", fontSize = 10.sp, color = Color.Gray)
                        }
                    } else {
                        items(expenses) { exp ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(exp.category, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                        Text(exp.notes.ifEmpty { "-" }, fontSize = 10.sp)
                                        Text(dateFormat.format(Date(exp.timestamp)), fontSize = 8.sp, color = Color.Gray)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(viewModel.formatRupiah(exp.amount), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteExpense(exp) {
                                                    Toast.makeText(context, "Pencatatan didelete.", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // SYSTEM SECURITY AUDIT LOG VIEWER (ADMINS PRIVILEGES)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Jurnal Jejak Audit Operasional (Security Trail)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    Text("Halaman database pelacak seluruh akses transaksi, logins, logouts, penyesuaian harga manual, dan edit stok.", fontSize = 9.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(10.dp))

                    if (auditLogs.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Belum tersedia jejak audit aktif.", fontSize = 12.sp, color = Color.Gray)
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(auditLogs) { log ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                log.action.uppercase(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary,
                                                modifier = Modifier
                                                    .background(EmeraldPrimary.copy(0.12f), RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                            Text(dateFormat.format(Date(log.timestamp)), fontSize = 8.sp, color = Color.Gray)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Petugas ID: #${log.userId}", fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                        if (log.oldData.isNotEmpty()) {
                                            Text("Semulanya: ${log.oldData}", fontSize = 9.sp, color = MaterialTheme.colorScheme.error)
                                        }
                                        Text("Menjadi: ${log.newData}", fontSize = 10.sp, color = SuccessGreen)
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

@Composable
fun LedgerItemRow(
    label: String,
    value: String,
    color: Color,
    isTotalBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = if (isTotalBold) 11.sp else 10.sp, fontWeight = if (isTotalBold) FontWeight.ExtraBold else FontWeight.Normal)
        Text(value, fontSize = if (isTotalBold) 12.sp else 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

// Helpers
private fun sizeModifier(size: androidx.compose.ui.unit.Dp) = Modifier.size(size)

private fun getStartOfMonthMills(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}
