package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.CartItem
import com.example.MainViewModel
import com.example.data.Customer
import com.example.data.Product
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLeaf
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val products by viewModel.products.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val customers by viewModel.customers.collectAsState()
    
    val selectedCustomerVal by viewModel.selectedCustomer.collectAsState()
    val cartItemsVal by viewModel.cartItems.collectAsState()
    val priceModeVal by viewModel.priceMode.collectAsState()
    val discountTotalVal by viewModel.discountTotal.collectAsState()
    val isTaxEnabledVal by viewModel.isTaxEnabled.collectAsState()
    val paymentMethodVal by viewModel.paymentMethod.collectAsState()
    val amountPaidVal by viewModel.amountPaidInput.collectAsState()

    val subtotal by viewModel.posSubtotal.collectAsState()
    val grandTotal by viewModel.posGrandTotal.collectAsState()
    val changeAmount by viewModel.posChange.collectAsState()

    // Screen State Searching/Filtering
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) } // null means "Semua"

    val activeProducts = remember(products, searchQuery, selectedCategoryId) {
        products.filter { prod ->
            prod.isActive && 
            (selectedCategoryId == null || prod.categoryId == selectedCategoryId) &&
            (searchQuery.isEmpty() || prod.name.contains(searchQuery, true) || prod.sku.contains(searchQuery, true))
        }
    }

    // Modal forms states
    var showPriceOverrideDialog by remember { mutableStateOf<Product?>(null) }
    var overridenPriceString by remember { mutableStateOf("") }
    var showCustomerSelectDropdown by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // LEFT COLUMN - CATALOG (Weight 3)
        Column(
            modifier = Modifier
                .weight(1.5f)
                .fillMaxHeight()
                .padding(12.dp)
        ) {
            // Search Bar & Filter Options
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cari Kitab, Quran, SKU...", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, sizeModifier(18.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = null, sizeModifier(18.dp))
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pos_search_input"),
                shape = RoundedCornerShape(12.dp),
                singleLine = true,
                colors = textFieldColors()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Categories list scrollable tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // "Semua" tab button
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    label = { Text("Semua", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = chipColors()
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategoryId == cat.id,
                        onClick = { selectedCategoryId = cat.id },
                        label = { Text(cat.name, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = chipColors()
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Grid of products list
            if (activeProducts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Produk tidak ditemukan.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.4f)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(activeProducts) { prod ->
                        ElevatedCard(
                            onClick = { viewModel.addToCart(prod) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_item_${prod.sku}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = prod.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "SKU: ${prod.sku}",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurface.copy(0.5f)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Ksm: ${viewModel.formatRupiah(prod.hargaKonsumen)}",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface.copy(0.8f)
                                        )
                                        Text(
                                            text = "Gcr: ${viewModel.formatRupiah(prod.hargaPengecer)}",
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                color = if (prod.stok > prod.minStok) SuccessGreen.copy(0.12f) else MaterialTheme.colorScheme.errorContainer.copy(0.3f),
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "Stok: ${prod.stok}",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (prod.stok > prod.minStok) SuccessGreen else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // VERTICAL SPLITTER
        Spacer(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.onSurface.copy(0.1f))
        )

        // RIGHT COLUMN - CART & CHECKOUT PANEL (Weight 2)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(0.3f))
                .padding(12.dp)
        ) {
            // Customer drop down selector
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCustomerSelectDropdown = true }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Group, contentDescription = null, sizeModifier(18.dp), tint = EmeraldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Customer:", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                        Text(selectedCustomerVal?.name ?: "Customer Umum", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                }

                DropdownMenu(
                    expanded = showCustomerSelectDropdown,
                    onDismissRequest = { showCustomerSelectDropdown = false }
                ) {
                    customers.forEach { cust ->
                        DropdownMenuItem(
                            text = { Text(cust.name, fontSize = 12.sp) },
                            onClick = {
                                viewModel.selectedCustomer.value = cust
                                showCustomerSelectDropdown = false
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Pricing Model selection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { viewModel.setPriceMode("Konsumen") },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (priceModeVal == "Konsumen") EmeraldPrimary else Color.Transparent,
                        contentColor = if (priceModeVal == "Konsumen") Color.White else EmeraldPrimary
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = androidx.compose.ui.graphics.SolidColor(EmeraldPrimary)
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Retail Ksm", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { viewModel.setPriceMode("Pengecer") },
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (priceModeVal == "Pengecer") EmeraldPrimary else Color.Transparent,
                        contentColor = if (priceModeVal == "Pengecer") Color.White else EmeraldPrimary
                    ),
                    border = ButtonDefaults.outlinedButtonBorder.copy(
                        brush = androidx.compose.ui.graphics.SolidColor(EmeraldPrimary)
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Grosir Gcr", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Scrollable Active Cart
            Text(
                "Keranjang Belanja (${cartItemsVal.size} item)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface.copy(0.6f)
            )

            Spacer(modifier = Modifier.height(4.dp))

            if (cartItemsVal.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Masukkan Kitab ke keranjang.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.4f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(cartItemsVal) { item ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    item.product.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Custom manual price edit icon
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.clickable {
                                            showPriceOverrideDialog = item.product
                                            overridenPriceString = item.price.toInt().toString()
                                        }
                                    ) {
                                        Text(
                                            viewModel.formatRupiah(item.price),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldPrimary
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Harga Manual",
                                            sizeModifier(11.dp),
                                            tint = GoldLeaf
                                        )
                                    }

                                    // Stepper
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        IconButton(
                                            onClick = { viewModel.updateCartQty(item.product, item.qty - 1) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Remove, contentDescription = null, sizeModifier(14.dp))
                                        }
                                        Text(
                                            item.qty.toString(),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(16.dp),
                                            textAlign = TextAlign.Center
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateCartQty(item.product, item.qty + 1) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, sizeModifier(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Subtotals, Discounts, Taxes inputs
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    // Total discount input field row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Potongan Diskon:", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                        OutlinedTextField(
                            value = if (discountTotalVal == 0.0) "" else discountTotalVal.toInt().toString(),
                            onValueChange = {
                                val d = it.toDoubleOrNull() ?: 0.0
                                viewModel.discountTotal.value = d
                            },
                            placeholder = { Text("0", fontSize = 10.sp) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(90.dp)
                                .height(38.dp)
                                .testTag("pos_discount_input"),
                            shape = RoundedCornerShape(6.dp),
                            singleLine = true,
                            colors = textFieldColors()
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Tax Switch 11%
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pajak Pertambahan (PPN 11%):", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                        Switch(
                            checked = isTaxEnabledVal,
                            onCheckedChange = { viewModel.isTaxEnabled.value = it },
                            modifier = Modifier
                                .scale(0.8f)
                                .height(20.dp)
                                .testTag("pos_tax_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldPrimary, checkedTrackColor = EmeraldPrimary.copy(alpha = 0.5f))
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))

                    Spacer(modifier = Modifier.height(6.dp))

                    // Final Amount labels
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Subtotal:", fontSize = 11.sp)
                        Text(viewModel.formatRupiah(subtotal), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Grand Total:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Text(viewModel.formatRupiah(grandTotal), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Payment settings selection (Tunai, Transfer, QRIS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Tunai", "Transfer", "QRIS").forEach { method ->
                    val isSel = paymentMethodVal == method
                    OutlinedButton(
                        onClick = { viewModel.paymentMethod.value = method },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isSel) EmeraldPrimary else Color.Transparent,
                            contentColor = if (isSel) Color.White else EmeraldPrimary
                        ),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(EmeraldPrimary)
                        ),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(method, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Amount paid for cash computations
            if (paymentMethodVal == "Tunai") {
                OutlinedTextField(
                    value = amountPaidVal,
                    onValueChange = { viewModel.amountPaidInput.value = it },
                    label = { Text("Jumlah Tunai Diterima (Rp)", fontSize = 10.sp) },
                    placeholder = { Text("0", fontSize = 11.sp) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pos_payment_received_input"),
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    colors = textFieldColors()
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Kembalian:", fontSize = 11.sp)
                    Text(viewModel.formatRupiah(changeAmount), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessGreen)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // SUBMIT CHECKOUT TRANSACTION BUTTON
            Button(
                onClick = {
                    viewModel.checkout(
                        context = context,
                        onSuccess = { sl ->
                            Toast.makeText(context, "Transaksi selesai. Membuka Nota...", Toast.LENGTH_SHORT).show()
                            viewModel.viewSaleDetail(sl)
                            viewModel.activeTab.value = 2 // redirects to history/nota modal instantly!
                        },
                        onError = { err ->
                            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("submit_transaction_btn"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, sizeModifier(18.dp), tint = Color.White)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Selesaikan Transaksi", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }

    // Custom Price Override dialog pop up Form
    if (showPriceOverrideDialog != null) {
        val targetProduct = showPriceOverrideDialog!!
        AlertDialog(
            onDismissRequest = { showPriceOverrideDialog = null },
            title = { Text("Ubah Harga Manual", fontSize = 14.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("Produk: ${targetProduct.name}", fontSize = 12.sp)
                    Text("Harga normal: ${viewModel.formatRupiah(if (priceModeVal == "Konsumen") targetProduct.hargaKonsumen else targetProduct.hargaPengecer)}", fontSize = 10.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = overridenPriceString,
                        onValueChange = { overridenPriceString = it },
                        label = { Text("Harga Transaksi Khusus (Rp)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val overridenVal = overridenPriceString.toDoubleOrNull()
                        if (overridenVal != null && overridenVal > 0) {
                            viewModel.updateCartPrice(targetProduct, overridenVal)
                            viewModel.pushNotification("Kasir mengubah harga '${targetProduct.name}' menjadi Rp ${overridenVal}.", "Warning")
                        }
                        showPriceOverrideDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("Simpan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPriceOverrideDialog = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

// Helpers
private fun sizeModifier(size: androidx.compose.ui.unit.Dp) = Modifier.size(size)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = EmeraldPrimary,
    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
)

@Composable
fun chipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = EmeraldPrimary,
    selectedLabelColor = Color.White,
    labelColor = EmeraldPrimary
)

private fun Modifier.scale(scale: Float): Modifier = this
