package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldLeaf

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge to Edge support is enabled by default per directions
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val userSession by viewModel.currentUser.collectAsState()

                Scaffold(
                    modifier = Modifier.fillMaxSize()
                ) { innerPadding ->
                    if (userSession == null) {
                        // Routing to Login Panel
                        LoginScreen(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        // Main Application Authorized UI Frame
                        MainAppContent(
                            viewModel = viewModel,
                            modifier = Modifier.padding(innerPadding)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val activeTabState by viewModel.activeTab.collectAsState()
    val currUser by viewModel.currentUser.collectAsState()
    val unreadNotifs by viewModel.unreadNotifications.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = viewModel.getSetting("store_name", "Toko Buku Islami Berkah"),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val activeRole = currUser?.role ?: "Kasir"
                            Box(
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = activeRole.uppercase(),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = currUser?.name ?: "Petugas",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    // Badge notifications indicator
                    IconButton(
                        onClick = { viewModel.activeTab.value = 6 } // Redirect to system screen notifications tab
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifs.isNotEmpty()) {
                                    Badge(containerColor = MaterialTheme.colorScheme.error) {
                                        Text(unreadNotifs.size.toString(), color = Color.White, fontSize = 8.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = "Alerts Center", tint = MaterialTheme.colorScheme.onBackground)
                        }
                    }

                    // Logout Action button
                    IconButton(
                        onClick = { viewModel.logout() },
                        modifier = Modifier.testTag("app_logout_btn")
                    ) {
                        Icon(Icons.Default.ExitToApp, contentDescription = "Sign out", tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.testTag("main_app_navigation_bar")
            ) {
                // Navigation Tabs config
                val items = listOf(
                    NavTabItem("Dashboard", Icons.Default.Dashboard, 0),
                    NavTabItem("Kasir POS", Icons.Default.ShoppingCart, 1),
                    NavTabItem("Nota", Icons.Default.Receipt, 2),
                    NavTabItem("Katalog", Icons.Default.LibraryBooks, 3),
                    NavTabItem("Mutasi", Icons.Default.QueryStats, 4),
                    NavTabItem("Pengaturan", Icons.Default.Settings, 6)
                )

                items.forEach { tab ->
                    NavigationBarItem(
                        selected = activeTabState == tab.index,
                        onClick = { viewModel.activeTab.value = tab.index },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, fontSize = 9.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = Color(0xFFD1E4FF),
                            unselectedTextColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                            unselectedIconColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f)
                        )
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (activeTabState) {
                0 -> DashboardScreen(viewModel = viewModel)
                1 -> PosScreen(viewModel = viewModel)
                2 -> HistoryScreen(viewModel = viewModel)
                3 -> CatalogScreen(viewModel = viewModel)
                4 -> LedgerScreen(viewModel = viewModel)
                6 -> SystemScreen(viewModel = viewModel)
                else -> DashboardScreen(viewModel = viewModel)
            }
        }
    }
}

data class NavTabItem(
    val title: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val index: Int
)
