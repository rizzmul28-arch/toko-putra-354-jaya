package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// CART ITEM STATE MODEL
data class CartItem(
    val product: Product,
    val qty: Int,
    val price: Double, // Custom price selected (defaulted to konsumen/pengecer but can be manual)
    val priceType: String, // "Konsumen" or "Pengecer" or "Manaul"
    val defaultPrice: Double // Base price selected
) {
    val subtotal: Double get() = price * qty
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = AppRepository(db)

    // Current Session State
    val currentUser = MutableStateFlow<User?>(null)
    val activeTab = MutableStateFlow(0) // 0: Dashboard, 1: POS, 2: Transaksi, 3: Produk, 4: Stok Ledger, 5: Keuangan, 6: Log/Settings

    // State flows from Room
    val categories = repository.categoryDao.getAllCategoriesFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val products = repository.productDao.getAllProductsFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val stockMovements = repository.stockMovementDao.getAllMovementsFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val customers = repository.customerDao.getAllCustomersFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val sales = repository.saleDao.getAllSalesFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val expenses = repository.expenseDao.getAllExpensesFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val auditLogs = repository.auditLogDao.getAllAuditLogsFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val notifications = repository.notificationDao.getAllNotificationsFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val unreadNotifications = repository.notificationDao.getUnreadNotificationsFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val users = db.userDao().getAllUsersFlow()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val settings = MutableStateFlow<Map<String, String>>(emptyMap())

    // --- POS State Variables ---
    val selectedCustomer = MutableStateFlow<Customer?>(null)
    val cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val priceMode = MutableStateFlow("Konsumen") // "Konsumen" or "Pengecer"
    val discountTotal = MutableStateFlow(0.0)
    val isTaxEnabled = MutableStateFlow(false)
    val paymentMethod = MutableStateFlow("Tunai") // "Tunai", "Transfer", "QRIS"
    val amountPaidInput = MutableStateFlow("") // amount of money given by user

    // Dynamic POS calculation flows
    val posSubtotal = cartItems.map { list -> list.sumOf { it.subtotal } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val posGrandTotal = combine(posSubtotal, discountTotal, isTaxEnabled) { sub, discTotal, taxOn ->
        val afterDisc = maxOf(0.0, sub - discTotal)
        val taxAmount = if (taxOn) afterDisc * 0.11 else 0.0
        afterDisc + taxAmount
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val posChange = combine(posGrandTotal, amountPaidInput) { grand, paidStr ->
        val paid = paidStr.toDoubleOrNull() ?: 0.0
        if (paid >= grand) paid - grand else 0.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Current Focused (Opened) Invoice Nota State for Detail Modal
    val selectedSaleForDetail = MutableStateFlow<Sale?>(null)
    val selectedSaleItems = MutableStateFlow<List<SaleItem>>(emptyList())

    init {
        viewModelScope.launch {
            repository.seedInitialDataIfNeeded()
            loadSettings()
            
            // Default selected customer to Customer Umum (ID 1)
            val allCust = repository.customerDao.getAllCustomers()
            if (allCust.isNotEmpty()) {
                selectedCustomer.value = allCust.firstOrNull { it.name.contains("Umum", true) } ?: allCust.first()
            }
        }
    }

    private suspend fun loadSettings() {
        val list = repository.settingDao.getAllSettings()
        val map = list.associate { it.key to it.value }
        settings.value = map
    }

    fun getSetting(key: String, default: String): String {
        return settings.value[key] ?: default
    }

    fun updateSetting(key: String, value: String) {
        viewModelScope.launch {
            val dbSet = repository.settingDao.getAllSettings().find { it.key == key }
            if (dbSet != null) {
                repository.settingDao.insertSetting(dbSet.copy(value = value))
            } else {
                repository.settingDao.insertSetting(Setting(key = key, value = value))
            }
            loadSettings()
            repository.logAction(
                currentUser.value?.id ?: 1,
                "Mengubah Pengaturan",
                oldVal = "$key: ${settings.value[key]}",
                newVal = "$key: $value"
            )
        }
    }

    // --- Authentication ---
    fun login(usernameInput: String, passwordInput: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val user = repository.userDao.getUserByUsername(usernameInput.trim())
            if (user == null) {
                onResult(false, "Username tidak ditemukan.")
            } else if (user.password != passwordInput) {
                onResult(false, "Password salah.")
            } else {
                currentUser.value = user
                repository.logAction(user.id, "Login", "", "User ${user.name} masuk ke sistem")
                onResult(true, "Selamat Datang, ${user.name}!")
            }
        }
    }

    fun logout() {
        val user = currentUser.value
        if (user != null) {
            viewModelScope.launch {
                repository.logAction(user.id, "Logout", "", "User ${user.name} keluar sistem")
                currentUser.value = null
                activeTab.value = 0
                clearPOS()
            }
        }
    }

    // --- POS Cart Manipulation ---
    fun setPriceMode(mode: String) {
        priceMode.value = mode
        // Re-price currently in card if mode shifts
        cartItems.value = cartItems.value.map { item ->
            val basePrice = if (mode == "Konsumen") item.product.hargaKonsumen else item.product.hargaPengecer
            item.copy(price = basePrice, priceType = mode, defaultPrice = basePrice)
        }
    }

    fun addToCart(product: Product) {
        if (product.stok <= 0) {
            pushNotification("Gagal menambahkan '${product.name}', stok habis!", "Danger")
            return
        }
        val currentList = cartItems.value.toMutableList()
        val index = currentList.indexOfFirst { it.product.id == product.id }
        
        val basePrice = if (priceMode.value == "Konsumen") product.hargaKonsumen else product.hargaPengecer
        
        if (index >= 0) {
            val existing = currentList[index]
            if (existing.qty + 1 > product.stok) {
                pushNotification("Stok '${product.name}' tidak mencukupi!", "Warning")
                return
            }
            currentList[index] = existing.copy(qty = existing.qty + 1)
        } else {
            currentList.add(CartItem(product, 1, basePrice, priceMode.value, basePrice))
        }
        cartItems.value = currentList
    }

    fun updateCartPrice(product: Product, priceArg: Double) {
        cartItems.value = cartItems.value.map { item ->
            if (item.product.id == product.id) {
                item.copy(price = priceArg, priceType = "Manual")
            } else item
        }
    }

    fun updateCartQty(product: Product, newQty: Int) {
        if (newQty <= 0) {
            removeFromCart(product)
            return
        }
        if (newQty > product.stok) {
            pushNotification("Gagal mengubah jumlah, stok '${product.name}' tidak mencukupi!", "Warning")
            return
        }
        cartItems.value = cartItems.value.map { item ->
            if (item.product.id == product.id) {
                item.copy(qty = newQty)
            } else item
        }
    }

    fun removeFromCart(product: Product) {
        cartItems.value = cartItems.value.filterNot { it.product.id == product.id }
    }

    fun clearPOS() {
        cartItems.value = emptyList()
        discountTotal.value = 0.0
        isTaxEnabled.value = false
        paymentMethod.value = "Tunai"
        amountPaidInput.value = ""
        viewModelScope.launch {
            val allCust = repository.customerDao.getAllCustomers()
            selectedCustomer.value = allCust.firstOrNull { it.name.contains("Umum", true) } ?: allCust.firstOrNull()
        }
    }

    fun checkout(context: Context, onSuccess: (Sale) -> Unit, onError: (String) -> Unit) {
        val user = currentUser.value
        val items = cartItems.value
        if (user == null) {
            onError("Sesi login berakhir. Silakan login kembali.")
            return
        }
        if (items.isEmpty()) {
            onError("Keranjang belanja masih kosong.")
            return
        }

        val pricePaid = amountPaidInput.value.toDoubleOrNull() ?: 0.0
        val grand = posGrandTotal.value
        if (paymentMethod.value == "Tunai" && pricePaid < grand) {
            onError("Uang pembayaran (Rp ${pricePaid}) kurang dari Total Belanja (Rp ${grand}).")
            return
        }

        viewModelScope.launch {
            try {
                // Generate Invoice Number: TRX-YYYYMMDD-XXXX
                val dateStr = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
                val countSales = repository.saleDao.getAllSales().size + 1
                val invoice = "TRX-$dateStr-${String.format("%04d", countSales)}"

                val finalTax = if (isTaxEnabled.value) posSubtotal.value * 0.11 else 0.0
                val activeCustomer = selectedCustomer.value

                val saleRecord = Sale(
                    invoiceNumber = invoice,
                    timestamp = System.currentTimeMillis(),
                    customerId = activeCustomer?.id,
                    userId = user.id,
                    total = posSubtotal.value,
                    discountTotal = discountTotal.value,
                    tax = finalTax,
                    grandTotal = grand,
                    paymentMethod = paymentMethod.value,
                    amountPaid = if (paymentMethod.value == "Tunai") pricePaid else grand,
                    change = if (paymentMethod.value == "Tunai") maxOf(0.0, pricePaid - grand) else 0.0
                )

                val saleItemRecords = items.map { cart ->
                    SaleItem(
                        saleId = 0, // Assigned by repository transaction wrapper
                        productId = cart.product.id,
                        qty = cart.qty,
                        price = cart.price,
                        defaultPrice = cart.defaultPrice,
                        subtotal = cart.subtotal
                    )
                }

                val dbSaleId = repository.processPurchase(saleRecord, saleItemRecords, user.id)
                val finalizedSale = saleRecord.copy(id = dbSaleId.toInt())

                pushNotification("Transaksi ${invoice} berhasil diselesaikan!", "Info")
                onSuccess(finalizedSale)
                clearPOS()
            } catch (e: Exception) {
                onError("Gagal merekam transaksi ke database: ${e.message}")
            }
        }
    }

    // Opens a sale detail in local cache view
    fun viewSaleDetail(sale: Sale) {
        viewModelScope.launch {
            selectedSaleForDetail.value = sale
            selectedSaleItems.value = repository.saleDao.getSaleItemsBySaleId(sale.id)
        }
    }

    // --- Dynamic Alerts Counter ---
    fun pushNotification(message: String, level: String) {
        viewModelScope.launch {
            repository.notificationDao.insertNotification(
                NotificationDb(message = message, level = level)
            )
        }
    }

    fun markNotificationAsRead(id: Int) {
        viewModelScope.launch {
            repository.notificationDao.markAsRead(id)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            repository.notificationDao.markAllAsRead()
        }
    }

    // --- Categories CRUD ---
    fun addCategory(name: String, onDone: (Boolean) -> Unit) {
        if (name.trim().isEmpty()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            val catId = repository.categoryDao.insertCategory(Category(name = name.trim()))
            repository.logAction(user, "Tambah Kategori", "", "Kategori baru: $name (ID $catId)")
            onDone(true)
        }
    }

    fun editCategory(cat: Category, newName: String, onDone: (Boolean) -> Unit) {
        if (newName.trim().isEmpty()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            repository.categoryDao.updateCategory(cat.copy(name = newName.trim()))
            repository.logAction(user, "Edit Kategori", cat.name, newName.trim())
            onDone(true)
        }
    }

    fun deleteCategory(cat: Category, onDone: (Boolean) -> Unit) {
        if (currentUser.value?.role != "Admin") {
            pushNotification("Kasir dilarang menghapus data kategori!", "Danger")
            onDone(false)
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            // Check if any product is using this category
            val hasProducts = products.value.any { it.categoryId == cat.id }
            if (hasProducts) {
                pushNotification("Gagal: Kategori '${cat.name}' masih digunakan oleh produk aktif.", "Danger")
                onDone(false)
            } else {
                repository.categoryDao.deleteCategory(cat)
                repository.logAction(user, "Hapus Kategori", cat.name, "Dihapus permanen")
                onDone(true)
            }
        }
    }

    // --- Products CRUD ---
    fun addProduct(
        sku: String,
        name: String,
        categoryId: Int,
        desc: String,
        cost: Double,
        consumerPrice: Double,
        resellerPrice: Double,
        stock: Int,
        minQty: Int,
        onDone: (Boolean, String) -> Unit
    ) {
        // Validation
        if (sku.trim().isEmpty() || name.trim().isEmpty() || cost <= 0 || consumerPrice <= 0 || resellerPrice <= 0) {
            onDone(false, "Mohon lengkapi seluruh field dengan nilai positif yang valid.")
            return
        }

        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            // Check SKU uniqueness
            val existing = repository.productDao.getProductBySku(sku.trim())
            if (existing != null) {
                onDone(false, "SKU '${sku}' sudah digunakan oleh produk '${existing.name}'.")
                return@launch
            }

            val prod = Product(
                sku = sku.trim(),
                name = name.trim(),
                categoryId = categoryId,
                description = desc.trim(),
                hargaModal = cost,
                hargaKonsumen = consumerPrice,
                hargaPengecer = resellerPrice,
                stok = stock,
                minStok = minQty,
                isActive = true
            )
            val pId = repository.productDao.insertProduct(prod)
            repository.logAction(user, "Tambah Produk", "", "Produk baru: ${prod.name} (SKU: ${prod.sku}, ID: $pId)")
            
            // Log Stock movement record
            if (stock > 0) {
                repository.stockMovementDao.insertMovement(
                    StockMovement(
                        productId = pId.toInt(),
                        movementType = "Stok Masuk",
                        qty = stock,
                        notes = "Stok awal saat pendaftaran produk baru",
                        userId = user
                    )
                )
            }
            // Trigger alerts
            repository.checkProductStockLevel(prod.copy(id = pId.toInt()))
            onDone(true, "Produk berhasil ditambahkan.")
        }
    }

    fun editProduct(
        prod: Product,
        name: String,
        categoryId: Int,
        desc: String,
        cost: Double,
        consumerPrice: Double,
        resellerPrice: Double,
        minQty: Int,
        onDone: (Boolean, String) -> Unit
    ) {
        if (name.trim().isEmpty() || cost <= 0 || consumerPrice <= 0 || resellerPrice <= 0) {
            onDone(false, "Mohon lengkapi seluruh field harga dan nama yang valid.")
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            val updated = prod.copy(
                name = name.trim(),
                categoryId = categoryId,
                description = desc.trim(),
                hargaModal = cost,
                hargaKonsumen = consumerPrice,
                hargaPengecer = resellerPrice,
                minStok = minQty
            )
            repository.productDao.updateProduct(updated)
            repository.logAction(user, "Edit Produk", "Nama: ${prod.name}, Modal: ${prod.hargaModal}", "Nama: ${updated.name}, Modal: ${updated.hargaModal}")
            repository.checkProductStockLevel(updated)
            onDone(true, "Produk berhasil diperbarui.")
        }
    }

    fun softDeleteProduct(prod: Product, onDone: (Boolean) -> Unit) {
        if (currentUser.value?.role != "Admin") {
            pushNotification("Kasir dilarang menghapus produk!", "Danger")
            onDone(false)
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            // Instead of deleting from DB which breaks historical transaction constraints, flag as inactive!
            val softDeleted = prod.copy(isActive = false)
            repository.productDao.updateProduct(softDeleted)
            repository.logAction(user, "Hapus Produk", "Produk: ${prod.name} (Active)", "Soft Delete (Inactive)")
            onDone(true)
        }
    }

    // --- Inventory Adjustment Movements ---
    fun addManualStockMovement(productId: Int, type: String, qty: Int, notes: String, onDone: (Boolean) -> Unit) {
        if (qty <= 0) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            val movement = StockMovement(
                productId = productId,
                movementType = type,
                qty = qty,
                notes = notes,
                userId = user
            )
            repository.insertStockMovementAndAdjust(movement)
            repository.logAction(user, "Edit Stok", "Penyesuaian: $type", "ProdukID: $productId, Qty: $qty, Keterangan: $notes")
            onDone(true)
        }
    }

    // --- Customer Operations ---
    fun addCustomer(name: String, whatsApp: String, address: String, notes: String, onDone: (Boolean) -> Unit) {
        if (name.trim().isEmpty()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val cust = Customer(
                name = name.trim(),
                whatsApp = whatsApp.trim(),
                address = address.trim(),
                notes = notes.trim()
            )
            val cId = repository.customerDao.insertCustomer(cust)
            val user = currentUser.value?.id ?: 1
            repository.logAction(user, "Tambah Customer", "", "Customer: ${cust.name} (ID: $cId)")
            onDone(true)
        }
    }

    // --- Expenses Management ---
    fun addExpense(amount: Double, category: String, notes: String, onDone: (Boolean) -> Unit) {
        if (amount <= 0 || category.trim().isEmpty()) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            val exp = Expense(
                amount = amount,
                category = category.trim(),
                notes = notes.trim(),
                timestamp = System.currentTimeMillis()
            )
            val expId = repository.expenseDao.insertExpense(exp)
            val user = currentUser.value?.id ?: 1
            repository.logAction(user, "Tambah Pengeluaran", "", "Kategori: $category, Nominal: Rp $amount (ID $expId)")
            onDone(true)
        }
    }

    fun deleteExpense(expense: Expense, onDone: (Boolean) -> Unit) {
        if (currentUser.value?.role != "Admin") {
            pushNotification("Kasir dilarang menghapus pengeluaran!", "Danger")
            onDone(false)
            return
        }
        viewModelScope.launch {
            val user = currentUser.value?.id ?: 1
            repository.expenseDao.deleteExpense(expense)
            repository.logAction(user, "Hapus Pengeluaran", "Nominal: Rp ${expense.amount}", "Dihapus")
            onDone(true)
        }
    }


    // --- Excel Importer Simulator ---
    fun bulkImportSimulatedProducts(
        importedRows: List<Map<String, String>>,
        onProgress: (String) -> Unit,
        onComplete: (Int) -> Unit
    ) {
        viewModelScope.launch {
            var counter = 0
            val user = currentUser.value?.id ?: 1
            importedRows.forEach { row ->
                val sku = row["sku"] ?: ""
                val name = row["name"] ?: ""
                val catIdStr = row["categoryId"] ?: "1"
                val costStr = row["cost"] ?: "10000"
                val consStr = row["consumerPrice"] ?: "15000"
                val reslStr = row["resellerPrice"] ?: "14000"
                val stockStr = row["stock"] ?: "10"
                val minStr = row["minStock"] ?: "2"

                val isSkuUsed = repository.productDao.getProductBySku(sku) != null
                if (sku.isNotEmpty() && name.isNotEmpty() && !isSkuUsed) {
                    val pId = repository.productDao.insertProduct(
                        Product(
                            sku = sku,
                            name = name,
                            categoryId = catIdStr.toIntOrNull() ?: 1,
                            hargaModal = costStr.toDoubleOrNull() ?: 10000.0,
                            hargaKonsumen = consStr.toDoubleOrNull() ?: 15000.0,
                            hargaPengecer = reslStr.toDoubleOrNull() ?: 14000.0,
                            stok = stockStr.toIntOrNull() ?: 10,
                            minStok = minStr.toIntOrNull() ?: 2
                        )
                    )
                    // Movement log
                    val qtyVal = stockStr.toIntOrNull() ?: 10
                    if (qtyVal > 0) {
                        repository.stockMovementDao.insertMovement(
                            StockMovement(
                                productId = pId.toInt(),
                                movementType = "Stok Masuk",
                                qty = qtyVal,
                                notes = "Import via Excel Simulator",
                                userId = user
                            )
                        )
                    }
                    counter++
                }
            }
            if (counter > 0) {
                repository.logAction(user, "Excel Import", "", "Import Buku Islam sebanyak $counter produk")
            }
            onComplete(counter)
        }
    }

    // Helper formatting function
    fun formatRupiah(value: Double): String {
        return "Rp " + String.format("%,.0f", value).replace(',', '.')
    }
}
