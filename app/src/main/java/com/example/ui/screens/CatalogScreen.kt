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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainViewModel
import com.example.data.Category
import com.example.data.Product
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLeaf
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val userSession by viewModel.currentUser.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val products by viewModel.products.collectAsState()
    
    val isAdmin = userSession?.role == "Admin"

    // Component Screens
    var activeSubSection by remember { mutableStateOf(0) } // 0: Produk, 1: Kategori, 2: Bulk Importer

    // CRUD state holders
    var showProductFormDialog by remember { mutableStateOf<Product?>(null) } // if not null, editing. If dummy ID=0, adding.
    var showCategoryFormDialog by remember { mutableStateOf<Category?>(null) }

    // Add/Edit Product Input fields
    var pSku by remember { mutableStateOf("") }
    var pName by remember { mutableStateOf("") }
    var pCatId by remember { mutableStateOf(0) }
    var pDesc by remember { mutableStateOf("") }
    var pHargaModal by remember { mutableStateOf("") }
    var pHargaKonsumen by remember { mutableStateOf("") }
    var pHargaPengecer by remember { mutableStateOf("") }
    var pStok by remember { mutableStateOf("") }
    var pMinStok by remember { mutableStateOf("") }

    // Search and filters
    var searchKeyword by remember { mutableStateOf("") }
    var filterCategoryId by remember { mutableStateOf<Int?>(null) }
    var filterSoftDeleted by remember { mutableStateOf(false) } // show disabled products list

    val filteredProducts = remember(products, searchKeyword, filterCategoryId, filterSoftDeleted) {
        products.filter { prod ->
            val matchesActive = if (filterSoftDeleted) !prod.isActive else prod.isActive
            val matchesCategory = if (filterCategoryId == null) true else prod.categoryId == filterCategoryId
            val matchesSearch = if (searchKeyword.isEmpty()) true else (prod.name.contains(searchKeyword, true) || prod.sku.contains(searchKeyword, true))
            matchesActive && matchesCategory && matchesSearch
        }
    }

    // Excel import preview mock list
    val excelMockDataStaged = listOf(
        mapOf("sku" to "AQ-EXC-01", "name" to "Al-Quran Hafalan Tikrar B6", "categoryId" to "1", "cost" to "35000", "consumerPrice" to "60000", "resellerPrice" to "50000", "stock" to "30", "minStock" to "4"),
        mapOf("sku" to "HD-EXC-02", "name" to "Kitab Hadits Bulughul Maram", "categoryId" to "2", "cost" to "40000", "consumerPrice" to "70000", "resellerPrice" to "58000", "stock" to "15", "minStock" to "3"),
        mapOf("sku" to "TF-EXC-03", "name" to "Tafsir Al-Azhar Buya Hamka Set", "categoryId" to "3", "cost" to "950000", "consumerPrice" to "1350000", "resellerPrice" to "1200000", "stock" to "2", "minStock" to "1"),
        mapOf("sku" to "AQ-EXC-04", "name" to "Al-Quran Mushaf Al-Azhar A4", "categoryId" to "1", "cost" to "70000", "consumerPrice" to "110000", "resellerPrice" to "95000", "stock" to "10", "minStock" to "2")
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Horizontal Inner Tabs
        TabRow(
            selectedTabIndex = activeSubSection,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = EmeraldPrimary
        ) {
            Tab(selected = activeSubSection == 0, onClick = { activeSubSection = 0 }) {
                Text("Daftar Produk Buku", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = activeSubSection == 1, onClick = { activeSubSection = 1 }) {
                Text("Kategori Dinamis", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = activeSubSection == 2, onClick = { activeSubSection = 2 }) {
                Text("Simulasi Excel", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (activeSubSection) {
            0 -> {
                // PRODUK VIEW LISTING
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchKeyword,
                        onValueChange = { searchKeyword = it },
                        placeholder = { Text("Cari sku / nama kitab...", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, Modifier.size(16.dp)) },
                        modifier = Modifier.weight(1.5f),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = textFieldColors()
                    )

                    // Add product trigger
                    Button(
                        onClick = {
                            // Seed empty fields for Addition
                            pSku = ""
                            pName = ""
                            pCatId = categories.firstOrNull()?.id ?: 1
                            pDesc = ""
                            pHargaModal = ""
                            pHargaKonsumen = ""
                            pHargaPengecer = ""
                            pStok = ""
                            pMinStok = ""
                            showProductFormDialog = Product(id = 0, sku = "", name = "", categoryId = 1, hargaModal = 0.0, hargaKonsumen = 0.0, hargaPengecer = 0.0, stok = 0, minStok = 0)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Produk", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Custom Active Filters toggles row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { filterSoftDeleted = !filterSoftDeleted },
                        colors = ButtonDefaults.textButtonColors(contentColor = if (filterSoftDeleted) MaterialTheme.colorScheme.error else EmeraldPrimary)
                    ) {
                        Icon(if (filterSoftDeleted) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null, Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (filterSoftDeleted) "Tampilkan Produk Non-Aktif" else "Tampilkan Produk Aktif", fontSize = 10.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Scrollable listings
                if (filteredProducts.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Tidak ada buku yang terdaftar di database.", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredProducts) { item ->
                            val catName = categories.find { it.id == item.categoryId }?.name ?: "Tanpa Kategori"
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth().testTag("catalog_item_${item.sku}"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.name, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                                        Text("SKU: ${item.sku} | Kat: $catName", fontSize = 10.sp, color = Color.Gray)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("Mdl: ${viewModel.formatRupiah(item.hargaModal)}", fontSize = 10.sp)
                                            Text("Ksm: ${viewModel.formatRupiah(item.hargaKonsumen)}", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            Text("Gcr: ${viewModel.formatRupiah(item.hargaPengecer)}", fontSize = 10.sp)
                                        }
                                        Text("Keterangan: ${item.description.ifEmpty { "-" }}", fontSize = 9.sp, color = Color.Gray)
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Stok: ${item.stok}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (item.stok <= item.minStok) MaterialTheme.colorScheme.error else SuccessGreen)
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    // Prepare fields for editing
                                                    pSku = item.sku
                                                    pName = item.name
                                                    pCatId = item.categoryId
                                                    pDesc = item.description
                                                    pHargaModal = item.hargaModal.toInt().toString()
                                                    pHargaKonsumen = item.hargaKonsumen.toInt().toString()
                                                    pHargaPengecer = item.hargaPengecer.toInt().toString()
                                                    pMinStok = item.minStok.toString()
                                                    showProductFormDialog = item
                                                },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(16.dp), tint = GoldLeaf)
                                            }

                                            if (isAdmin && item.isActive) {
                                                IconButton(
                                                    onClick = {
                                                        viewModel.softDeleteProduct(item) {
                                                            Toast.makeText(context, "Produk '${item.name}' dinonaktifkan.", Toast.LENGTH_SHORT).show()
                                                        }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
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

            1 -> {
                // DINAMIS KATEGORI LAYOUT
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    var newCatName by remember { mutableStateOf("") }
                    OutlinedTextField(
                        value = newCatName,
                        onValueChange = { newCatName = it },
                        placeholder = { Text("Nama Kategori Baru...", fontSize = 12.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        singleLine = true,
                        colors = textFieldColors()
                    )
                    Button(
                        onClick = {
                            viewModel.addCategory(newCatName) { ok ->
                                if (ok) {
                                    Toast.makeText(context, "Kategori ditambahkan.", Toast.LENGTH_SHORT).show()
                                    newCatName = ""
                                } else {
                                    Toast.makeText(context, "Gagal menambahkan kategori.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Tambah", fontSize = 11.sp, color = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories) { cat ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(cat.name, fontSize = 13.sp, fontWeight = FontWeight.Bold)

                                Row {
                                    IconButton(
                                        onClick = { showCategoryFormDialog = cat },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, Modifier.size(16.dp), tint = GoldLeaf)
                                    }

                                    if (isAdmin) {
                                        IconButton(
                                            onClick = {
                                                viewModel.deleteCategory(cat) { ok ->
                                                    if (ok) {
                                                        Toast.makeText(context, "Kategori '${cat.name}' dihapus.", Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // BULK IMPORTER LAB SHEETS
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GridOn, contentDescription = null, tint = SuccessGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Daftar Simulasi Excel Worksheet (*.xlsx)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                        }
                        Text("Berkas simulasi ini menampung baris buku baru yang siap di-import dalam satu kali ketukan tombol.", fontSize = 10.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(12.dp))

                        // Table header mock
                        Row(
                            modifier = Modifier.fillMaxWidth().background(EmeraldPrimary.copy(alpha=0.1f)).padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("SKU", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary, modifier = Modifier.weight(1f))
                            Text("Nama Kitab", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary, modifier = Modifier.weight(2.5f))
                            Text("Harga (Ksm)", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary, modifier = Modifier.weight(1.5f))
                            Text("Stok", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary, modifier = Modifier.weight(0.8f))
                        }

                        LazyColumn(
                            modifier = Modifier.height(140.dp)
                        ) {
                            items(excelMockDataStaged) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(row["sku"] ?: "", fontSize = 9.sp, modifier = Modifier.weight(1f))
                                    Text(row["name"] ?: "", fontSize = 9.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(2.5f))
                                    Text(viewModel.formatRupiah((row["consumerPrice"] ?: "0").toDouble()), fontSize = 9.sp, modifier = Modifier.weight(1.5f))
                                    Text(row["stock"] ?: "0", fontSize = 9.sp, modifier = Modifier.weight(0.8f))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Actions triggers
                        Button(
                            onClick = {
                                viewModel.bulkImportSimulatedProducts(excelMockDataStaged, { _ -> }) { added ->
                                    Toast.makeText(context, "$added produk berhasil di-import dari Excel Worksheet!", Toast.LENGTH_LONG).show()
                                    activeSubSection = 0 // Redirect back to active catalogs
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Validasi & Jalankan Impor Massal Tokomu", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // --- Dynamic Create / Update Product Form Dialog Modal ---
    if (showProductFormDialog != null) {
        val targetPr = showProductFormDialog!!
        val isEditing = targetPr.id != 0

        AlertDialog(
            onDismissRequest = { showProductFormDialog = null },
            title = { Text(if (isEditing) "Edit Kitab Islami" else "Tambah Kitab Islami Baru", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)
                ) {
                    item {
                        // SKU - Not editable if editing
                        OutlinedTextField(
                            value = pSku,
                            onValueChange = { pSku = it },
                            label = { Text("SKU Produk (cth: AQ-003)") },
                            enabled = !isEditing,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = pName,
                            onValueChange = { pName = it },
                            label = { Text("Nama Lengkap Kitab") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        // Category dropdown selection list simulator
                        Text("Pilih Kategori:", fontSize = 10.sp, color = Color.Gray)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            categories.forEach { cat ->
                                val sel = pCatId == cat.id
                                FilterChip(
                                    selected = sel,
                                    onClick = { pCatId = cat.id },
                                    label = { Text(cat.name, fontSize = 9.sp) }
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = pDesc,
                            onValueChange = { pDesc = it },
                            label = { Text("Deskripsi Singkat") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = pHargaModal,
                            onValueChange = { pHargaModal = it },
                            label = { Text("Harga Modal Belinya (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = pHargaKonsumen,
                            onValueChange = { pHargaKonsumen = it },
                            label = { Text("Harga Retail Konsumen (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = pHargaPengecer,
                            onValueChange = { pHargaPengecer = it },
                            label = { Text("Harga Grosir Pengecer (Rp)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!isEditing) {
                        item {
                            OutlinedTextField(
                                value = pStok,
                                onValueChange = { pStok = it },
                                label = { Text("Jumlah Stok Awalnya") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = pMinStok,
                            onValueChange = { pMinStok = it },
                            label = { Text("Batas Limit Minimum Stok") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cost = pHargaModal.toDoubleOrNull() ?: 0.0
                        val valKsm = pHargaKonsumen.toDoubleOrNull() ?: 0.0
                        val valPng = pHargaPengecer.toDoubleOrNull() ?: 0.0
                        val minStockVal = pMinStok.toIntOrNull() ?: 2

                        if (isEditing) {
                            viewModel.editProduct(
                                prod = targetPr,
                                name = pName,
                                categoryId = pCatId,
                                desc = pDesc,
                                cost = cost,
                                consumerPrice = valKsm,
                                resellerPrice = valPng,
                                minQty = minStockVal
                            ) { ok, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (ok) showProductFormDialog = null
                            }
                        } else {
                            val initStok = pStok.toIntOrNull() ?: 0
                            viewModel.addProduct(
                                sku = pSku,
                                name = pName,
                                categoryId = pCatId,
                                desc = pDesc,
                                cost = cost,
                                consumerPrice = valKsm,
                                resellerPrice = valPng,
                                stock = initStok,
                                minQty = minStockVal
                            ) { ok, msg ->
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                if (ok) showProductFormDialog = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProductFormDialog = null }) {
                    Text("Batal")
                }
            }
        )
    }

    // --- Dynamic Create / Update Category Form Dialog Modal ---
    if (showCategoryFormDialog != null) {
        val targetCat = showCategoryFormDialog!!
        var catNameInput by remember { mutableStateOf(targetCat.name) }

        AlertDialog(
            onDismissRequest = { showCategoryFormDialog = null },
            title = { Text("Edit Nama Kategori", fontSize = 14.sp) },
            text = {
                OutlinedTextField(
                    value = catNameInput,
                    onValueChange = { catNameInput = it },
                    label = { Text("Nama Kategori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.editCategory(targetCat, catNameInput) { ok ->
                            if (ok) {
                                Toast.makeText(context, "Kategori disimpan.", Toast.LENGTH_SHORT).show()
                                showCategoryFormDialog = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCategoryFormDialog = null }) {
                    Text("Batal")
                }
            }
        )
    }
}
