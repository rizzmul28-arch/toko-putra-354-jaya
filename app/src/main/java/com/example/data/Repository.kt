package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class AppRepository(private val db: AppDatabase) {

    val userDao = db.userDao()
    val categoryDao = db.categoryDao()
    val productDao = db.productDao()
    val stockMovementDao = db.stockMovementDao()
    val customerDao = db.customerDao()
    val saleDao = db.saleDao()
    val expenseDao = db.expenseDao()
    val auditLogDao = db.auditLogDao()
    val notificationDao = db.notificationDao()
    val settingDao = db.settingDao()

    // Seeds initial data if the database is newly created
    suspend fun seedInitialDataIfNeeded() {
        try {
            val existingUsers = userDao.getAllUsers()
            if (existingUsers.isEmpty()) {
                Log.d("AppRepository", "Starting initial seeding of bookstore data...")
                
                // 1. Roles & Users
                userDao.insertUser(User(id = 1, username = "admin", password = "admin", role = "Admin", name = "Ahmad (Admin)"))
                userDao.insertUser(User(id = 2, username = "kasir", password = "kasir", role = "Kasir", name = "Budi (Kasir)"))

                // 2. Initial Categories
                categoryDao.insertCategory(Category(id = 1, name = "Al-Quran"))
                categoryDao.insertCategory(Category(id = 2, name = "Hadist"))
                categoryDao.insertCategory(Category(id = 3, name = "Tafsir"))
                categoryDao.insertCategory(Category(id = 4, name = "Fiqih"))
                categoryDao.insertCategory(Category(id = 5, name = "Aqidah"))

                // 3. Initial Customers
                customerDao.insertCustomer(Customer(id = 1, name = "Customer Umum", whatsApp = "-", address = "-"))
                customerDao.insertCustomer(Customer(id = 2, name = "Toko At-Taqwa", whatsApp = "081234567890", address = "Jl. Sudirman No. 12", notes = "Pelanggan grosir buku"))
                customerDao.insertCustomer(Customer(id = 3, name = "Ponpes Al-Ihsan", whatsApp = "085799988811", address = "Sleman, Yogyakarta", notes = "Belanja kitab hadist rutin"))

                // 4. Initial Products
                val products = listOf(
                    Product(id = 1, sku = "AQ-001", name = "Al-Quran Al-Hafidz A5", categoryId = 1, hargaModal = 45000.0, hargaKonsumen = 75000.0, hargaPengecer = 65000.0, stok = 25, minStok = 5),
                    Product(id = 2, sku = "HD-001", name = "Kitab Riyadhus Shalihin", categoryId = 2, hargaModal = 110000.0, hargaKonsumen = 180000.0, hargaPengecer = 160000.0, stok = 12, minStok = 3),
                    Product(id = 3, sku = "TF-001", name = "Ringkasan Tafsir Ibnu Katsir", categoryId = 3, hargaModal = 350000.0, hargaKonsumen = 490000.0, hargaPengecer = 450000.0, stok = 5, minStok = 2),
                    Product(id = 4, sku = "FQ-001", name = "Fikih Sunnah Sayyid Sabiq", categoryId = 4, hargaModal = 85000.0, hargaKonsumen = 135000.0, hargaPengecer = 120000.0, stok = 18, minStok = 4),
                    Product(id = 5, sku = "AQ-002", name = "Al-Quran Tajwid Terjemah", categoryId = 1, hargaModal = 50000.0, hargaKonsumen = 85000.0, hargaPengecer = 75000.0, stok = 4, minStok = 5), // Warning: Menipis
                    Product(id = 6, sku = "HD-002", name = "Hadist Shahih Bukhari Juz 1", categoryId = 2, hargaModal = 65000.0, hargaKonsumen = 100000.0, hargaPengecer = 90000.0, stok = 0, minStok = 2) // Warning: Habis
                )
                products.forEach { productDao.insertProduct(it) }

                // 5. Initial setting
                settingDao.insertSetting(Setting(id = 1, "store_name", "Toko Buku Islami Berkah"))
                settingDao.insertSetting(Setting(id = 2, "store_address", "Jl. Sunan Kalijaga No. 45, Sleman"))
                settingDao.insertSetting(Setting(id = 3, "store_phone", "0812-3456-7890"))

                // 6. Record stocking events to movement ledger
                products.forEach { prod ->
                    if (prod.stok > 0) {
                        stockMovementDao.insertMovement(
                            StockMovement(
                                productId = prod.id,
                                movementType = "Stok Masuk",
                                qty = prod.stok,
                                notes = "Pemasukan stok awal tokomu",
                                userId = 1
                            )
                        )
                    }
                }

                // Seed some sample expenses to show on the ledger
                expenseDao.insertExpense(Expense(id = 1, amount = 150000.0, category = "Internet", notes = "Wi-Fi Toko Juni 2026", timestamp = System.currentTimeMillis() - 86400000))
                expenseDao.insertExpense(Expense(id = 2, amount = 300000.0, category = "Listrik", notes = "Puls Listrik Toko", timestamp = System.currentTimeMillis() - 43200000))

                // Log auditing
                auditLogDao.insertAuditLog(AuditLog(userId = 1, action = "Inisialisasi Sistem", oldData = "", newData = "Seeding data awal berhasil", timestamp = System.currentTimeMillis()))
                
                // Push default alert notifications
                notificationDao.insertNotification(NotificationDb(message = "Produk 'Al-Quran Tajwid Terjemah' menipis (Stok: 4, Min: 5).", level = "Warning"))
                notificationDao.insertNotification(NotificationDb(message = "Produk 'Hadist Shahih Bukhari Juz 1' habis (Stok: 0). Segera hubungi distributor.", level = "Danger"))
                
                Log.d("AppRepository", "Database seeded successfully.")
            }
        } catch (e: Exception) {
            Log.e("AppRepository", "Failed to seed database: ", e)
        }
    }

    // --- Audit Log Tracker Helper ---
    suspend fun logAction(userId: Int, action: String, oldVal: String = "", newVal: String = "") {
        auditLogDao.insertAuditLog(
            AuditLog(userId = userId, action = action, oldData = oldVal, newData = newVal, timestamp = System.currentTimeMillis())
        )
    }

    // --- Dynamic Stock Update Rules ---
    suspend fun insertStockMovementAndAdjust(movement: StockMovement) {
        val prod = productDao.getProductById(movement.productId) ?: return
        val delta = when (movement.movementType) {
            "Stok Masuk", "Retur" -> movement.qty
            "Penjualan", "Barang Rusak", "Barang Hilang", "Hadiah" -> -movement.qty
            "Penyesuaian Manual" -> movement.qty
            else -> 0
        }
        val newStok = maxOf(0, prod.stok + delta)
        val updatedProduct = prod.copy(stok = newStok)
        productDao.updateProduct(updatedProduct)
        stockMovementDao.insertMovement(movement)

        // Generate immediate alerts
        checkProductStockLevel(updatedProduct)
    }

    // Check stock level and inject warning notification
    suspend fun checkProductStockLevel(product: Product) {
        if (product.stok <= 0) {
            notificationDao.insertNotification(
                NotificationDb(
                    message = "Produk '${product.name}' habis (Stok: 0).",
                    level = "Danger"
                )
            )
        } else if (product.stok <= product.minStok) {
            notificationDao.insertNotification(
                NotificationDb(
                    message = "Stok '${product.name}' hampir habis (Stok: ${product.stok}, Min: ${product.minStok}).",
                    level = "Warning"
                )
            )
        }
    }

    // --- Record Sales Transaction ---
    suspend fun processPurchase(
        sale: Sale,
        items: List<SaleItem>,
        actorUserId: Int
    ): Long {
        // Record sale with transaction
        val saleId = saleDao.recordSaleTransaction(sale, items)
        
        // Adjust product stock levels and log movements
        items.forEach { item ->
            val p = productDao.getProductById(item.productId)
            if (p != null) {
                val newStok = maxOf(0, p.stok - item.qty)
                productDao.updateProduct(p.copy(stok = newStok))
                
                // Add Movement Record
                stockMovementDao.insertMovement(
                    StockMovement(
                        productId = item.productId,
                        movementType = "Penjualan",
                        qty = item.qty,
                        notes = "Melalui transaksi No. ${sale.invoiceNumber}",
                        userId = actorUserId,
                        timestamp = sale.timestamp
                    )
                )

                // Re-evaluate stock level warning
                checkProductStockLevel(p.copy(stok = newStok))
            }
        }

        // Record central audit log
        logAction(
            userId = actorUserId,
            action = "Transaksi",
            oldVal = "",
            newVal = "Transaksi Baru No. ${sale.invoiceNumber}, Grand Total: Rp ${sale.grandTotal}"
        )

        return saleId
    }
}
