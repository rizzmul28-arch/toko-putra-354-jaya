package com.example.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainViewModel
import com.example.data.*
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLeaf
import com.example.ui.theme.SuccessGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currUser by viewModel.currentUser.collectAsState()
    val isAdmin = currUser?.role == "Admin"

    val customers by viewModel.customers.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    val unreadNotifs by viewModel.unreadNotifications.collectAsState()

    var activeSubPane by remember { mutableStateOf(0) } // 0: Pengaturan Toko, 1: Pelanggan/Customer, 2: Pusat Notifikasi

    // Settings fields
    var txtStoreName by remember { mutableStateOf(viewModel.getSetting("store_name", "Toko Buku Islami Berkah")) }
    var txtStoreAddress by remember { mutableStateOf(viewModel.getSetting("store_address", "Jl. Sunan Kalijaga No. 45")) }
    var txtStorePhone by remember { mutableStateOf(viewModel.getSetting("store_phone", "0812-3456-7890")) }

    // Customer additions
    var cName by remember { mutableStateOf("") }
    var cWhatsApp by remember { mutableStateOf("") }
    var cAddress by remember { mutableStateOf("") }
    var cNotes by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(16.dp)
    ) {
        // Tab Headers
        TabRow(
            selectedTabIndex = activeSubPane,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = EmeraldPrimary
        ) {
            Tab(selected = activeSubPane == 0, onClick = { activeSubPane = 0 }) {
                Text("Profil Toko", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = activeSubPane == 1, onClick = { activeSubPane = 1 }) {
                Text("Registrasi Customer", fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(12.dp))
            }
            Tab(selected = activeSubPane == 2, onClick = { activeSubPane = 2 }) {
                Text(
                    text = "Notifikasi " + if (unreadNotifs.isNotEmpty()) "(${unreadNotifs.size})" else "",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (activeSubPane) {
            0 -> {
                // STORE SETTINGS CONTROLS
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text("Pengaturan Toko Terintegrasi", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Text("Konfigurasi identitas toko, kop print nota, nomor telepon, dan data operasional utama.", fontSize = 10.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(16.dp))

                        OutlinedTextField(
                            value = txtStoreName,
                            onValueChange = { if (isAdmin) txtStoreName = it },
                            label = { Text("Nama Toko Buku Islami") },
                            enabled = isAdmin,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setting_store_name"),
                            colors = textFieldColors()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = txtStoreAddress,
                            onValueChange = { if (isAdmin) txtStoreAddress = it },
                            label = { Text("Alamat Toko Lengkap") },
                            enabled = isAdmin,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setting_store_address"),
                            colors = textFieldColors()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        OutlinedTextField(
                            value = txtStorePhone,
                            onValueChange = { if (isAdmin) txtStorePhone = it },
                            label = { Text("Nomor Kontak WhatsApp Toko") },
                            enabled = isAdmin,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("setting_store_phone"),
                            colors = textFieldColors()
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        if (isAdmin) {
                            Button(
                                onClick = {
                                    viewModel.updateSetting("store_name", txtStoreName)
                                    viewModel.updateSetting("store_address", txtStoreAddress)
                                    viewModel.updateSetting("store_phone", txtStorePhone)
                                    Toast.makeText(context, "ID Toko Berhasil Dikunci!", Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Simpan Konfigurasi Toko", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Kasir dilarang mengubah pengaturan sistem.", fontSize = 10.sp, color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // CUSTOMER REGISTER & LIST
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Registrasi Customer Baru", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Text("Daftarkan profile customer umum / grosir untuk penyesuaian khusus harga ksm/pengecer.", fontSize = 9.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = cName,
                            onValueChange = { cName = it },
                            label = { Text("Nama Lengkap") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = cWhatsApp,
                            onValueChange = { cWhatsApp = it },
                            label = { Text("Nomor WhatsApp") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = cAddress,
                            onValueChange = { cAddress = it },
                            label = { Text("Alamat Tinggal") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        OutlinedTextField(
                            value = cNotes,
                            onValueChange = { cNotes = it },
                            label = { Text("Catatan Tambahan (Msh, Ponpes, dsb)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Button(
                            onClick = {
                                if (cName.trim().isEmpty()) {
                                    Toast.makeText(context, "Nama Customer tidak boleh kosong.", Toast.LENGTH_SHORT).show()
                                    return@Button
                                }
                                viewModel.addCustomer(cName, cWhatsApp, cAddress, cNotes) { ok ->
                                    if (ok) {
                                        Toast.makeText(context, "Pelanggan '${cName}' berhasil terdaftar!", Toast.LENGTH_SHORT).show()
                                        cName = ""
                                        cWhatsApp = ""
                                        cAddress = ""
                                        cNotes = ""
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Daftarkan Pelanggan Saat Ini", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text("Daftar Pelanggan Terdaftar (${customers.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                
                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(customers) { c ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AccountCircle, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(36.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(c.name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("WhatsApp: ${c.whatsApp.ifEmpty { "-" }}", fontSize = 10.sp)
                                    Text("Alamat: ${c.address.ifEmpty { "-" }}", fontSize = 10.sp)
                                    if (c.notes.isNotEmpty()) {
                                        Text("Memo: ${c.notes}", fontSize = 9.sp, color = GoldLeaf, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // NOTIFICATIONS ALERTS DRAWER FOR INVENTORY TRAPS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pemberitahuan & Alert Stok Sederhana", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                        Text("Tandai Semua Selesai", fontSize = 10.sp, color = EmeraldPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (notifications.isEmpty()) {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Pemberitahuan kosong.", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(notifications) { n ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = if (n.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(0.3f) else MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(
                                                color = if (n.isRead) Color.Transparent else if (n.level == "Danger") MaterialTheme.colorScheme.error else GoldLeaf,
                                                shape = RoundedCornerShape(4.dp)
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.message, fontSize = 11.sp, fontWeight = if (n.isRead) FontWeight.Normal else FontWeight.Bold)
                                        Text("Alert Level: ${n.level}", fontSize = 8.sp, color = Color.Gray)
                                    }
                                    if (!n.isRead) {
                                        IconButton(
                                            onClick = { viewModel.markNotificationAsRead(n.id) },
                                            modifier = Modifier.size(24.dp)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, Modifier.size(16.dp), tint = SuccessGreen)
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
}
