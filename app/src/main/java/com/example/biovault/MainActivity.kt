package com.example.biovault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.biovault.ui.components.SyncStatusPill
import com.example.biovault.ui.components.ThemePickerDialog
import com.example.biovault.ui.screens.*
import com.example.biovault.ui.theme.BioVaultTheme
import com.example.biovault.viewmodel.BioVaultViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: BioVaultViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BioVaultTheme(themeMode = viewModel.themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val user = viewModel.currentUser
                    if (user == null) {
                        LoginScreen(onLogin = { profile -> viewModel.login(profile) })
                    } else {
                        BioVaultMainApp(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

sealed class NavTab(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavTab("dashboard", "Dashboard", Icons.Default.Dashboard)
    object Equipment : NavTab("equipment", "Equipment", Icons.Default.Devices)
    object Stock : NavTab("stock", "Stock", Icons.Default.Inventory)
    object Status : NavTab("status", "Status", Icons.Default.Build)
    object Shipping : NavTab("shipping", "Shipping", Icons.Default.LocalShipping)
    object Log : NavTab("log", "Daily Log", Icons.Default.ReceiptLong)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BioVaultMainApp(viewModel: BioVaultViewModel) {
    var currentRoute by remember { mutableStateOf("dashboard") }
    var showThemeDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        NavTab.Dashboard,
        NavTab.Equipment,
        NavTab.Stock,
        NavTab.Status,
        NavTab.Shipping,
        NavTab.Log
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("BioVault", fontWeight = FontWeight.Bold)
                        val user = viewModel.currentUser
                        if (user != null) {
                            Text("${user.hospitalLocation} • ${user.role}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                actions = {
                    SyncStatusPill(status = viewModel.syncStatus)

                    IconButton(onClick = { showThemeDialog = true }) {
                        Icon(Icons.Default.Palette, contentDescription = "Switch Theme")
                    }

                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Sign Out")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoute == tab.route,
                        onClick = { currentRoute = tab.route },
                        icon = { Icon(tab.icon, contentDescription = tab.title) },
                        label = { Text(tab.title, maxLines = 1) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentRoute) {
                "dashboard" -> DashboardScreen(viewModel = viewModel, onNavigate = { currentRoute = it })
                "equipment" -> EquipmentScreen(viewModel = viewModel)
                "stock" -> StockScreen(viewModel = viewModel)
                "status" -> StatusScreen(viewModel = viewModel)
                "shipping" -> ShippingScreen(viewModel = viewModel)
                "log" -> LogScreen(viewModel = viewModel)
            }
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            currentTheme = viewModel.themeMode,
            onThemeSelected = { viewModel.updateThemeMode(it) },
            onDismiss = { showThemeDialog = false }
        )
    }
}
