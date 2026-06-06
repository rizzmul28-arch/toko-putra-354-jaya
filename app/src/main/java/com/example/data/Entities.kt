package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class User(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val username: String,
    val password: String, // Simple plain text or hashed string for local system
    val role: String, // "Admin" or "Kasir"
    val name: String
)

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sku: String,
    val name: String,
    val categoryId: Int,
    val description: String = "",
    val hargaModal: Double,
    val hargaKonsumen: Double,
    val hargaPengecer: Double,
    val stok: Int,
    val minStok: Int,
    val isActive: Boolean = true
)

@Entity(tableName = "stock_movements")
data class StockMovement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int,
    val movementType: String, // "Stok Masuk", "Penjualan", "Retur", "Barang Rusak", "Barang Hilang", "Hadiah", "Penyesuaian Manual"
    val qty: Int,
    val notes: String = "",
    val userId: Int,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val whatsApp: String = "",
    val address: String = "",
    val notes: String = ""
)

@Entity(tableName = "sales")
data class Sale(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val invoiceNumber: String,
    val timestamp: Long = System.currentTimeMillis(),
    val customerId: Int? = null, // null means Customer Umum
    val userId: Int,
    val total: Double,
    val discountProduct: Double = 0.0,
    val discountTotal: Double = 0.0,
    val tax: Double = 0.0,
    val grandTotal: Double,
    val paymentMethod: String, // "Tunai", "Transfer", "QRIS"
    val amountPaid: Double = 0.0,
    val change: Double = 0.0
)

@Entity(tableName = "sale_items")
data class SaleItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val saleId: Int,
    val productId: Int,
    val qty: Int,
    val price: Double, // Actual transaction price (can be altered manual)
    val defaultPrice: Double, // Standard price (konsumen / pengecer depending on choice)
    val subtotal: Double
)

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amount: Double,
    val category: String, // "Listrik", "Internet", "Gaji", "Sewa", "Transportasi", "Operasional", "Lainnya"
    val notes: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val userId: Int,
    val action: String, // "Login", "Logout", "Tambah Produk", "Edit Produk", "Hapus Produk", "Edit Harga", "Transaksi", "Edit Stok"
    val oldData: String = "",
    val newData: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationDb(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val message: String,
    val level: String, // "Warning", "Info"
    val isRead: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "settings")
data class Setting(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val key: String,
    val value: String
)
