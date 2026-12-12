package com.example.biovault.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.biovault.data.StockGivenItem
import com.example.biovault.data.StockReceivedItem
import com.example.biovault.ui.components.exportToCsvIntent
import com.example.biovault.viewmodel.BioVaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockScreen(viewModel: BioVaultViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Materials Received", "Material Given", "Stock Maintenance")
    val context = LocalContext.current
    val user = viewModel.currentUser
    val isJunior = user?.role == "Junior Engineer"

    var showReceivedDialog by remember { mutableStateOf(false) }
    var showGivenDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stock Management") },
                actions = {
                    IconButton(onClick = {
                        val csv = when (selectedTab) {
                            0 -> buildString {
                                appendLine("Vendor,Contact Person,Contact Number,Product,Quantity,Received Date")
                                viewModel.stockReceived.forEach { appendLine("${it.vendor},${it.contactPerson},${it.contactNumber},${it.product},${it.quantity},${it.receivedDate}") }
                            }
                            1 -> buildString {
                                appendLine("Equipment,Department,Quantity,Given On,Received By")
                                viewModel.stockGiven.forEach { appendLine("${it.equipment},${it.department},${it.quantity},${it.givenOn},${it.receivedBy}") }
                            }
                            else -> buildString {
                                appendLine("Product Name,Total Received,Total Given,Balance Stock,Status")
                                // compute maintenance
                                val receivedMap = viewModel.stockReceived.groupBy { it.product }.mapValues { entry -> entry.value.sumOf { it.quantity } }
                                val givenMap = viewModel.stockGiven.groupBy { it.equipment }.mapValues { entry -> entry.value.sumOf { it.quantity } }
                                val allProducts = (receivedMap.keys + givenMap.keys).distinct()
                                allProducts.forEach { prod ->
                                    val rec = receivedMap[prod] ?: 0
                                    val giv = givenMap[prod] ?: 0
                                    val bal = rec - giv
                                    val status = if (bal > 2) "In Stock" else if (bal in 1..2) "Low Stock" else "Out of Stock"
                                    appendLine("$prod,$rec,$giv,$bal,$status")
                                }
                            }
                        }
                        exportToCsvIntent(context, tabs[selectedTab], csv)
                    }) {
                        Icon(Icons.Default.Download, contentDescription = "Export CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            if (isJunior && selectedTab != 2) {
                FloatingActionButton(onClick = {
                    if (selectedTab == 0) showReceivedDialog = true else showGivenDialog = true
                }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Stock Entry")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title, maxLines = 1) }
                    )
                }
            }

            when (selectedTab) {
                0 -> MaterialsReceivedList(viewModel.stockReceived)
                1 -> MaterialGivenList(viewModel.stockGiven)
                2 -> StockMaintenanceList(viewModel.stockReceived, viewModel.stockGiven)
            }
        }
    }

    if (showReceivedDialog) {
        AddReceivedDialog(onDismiss = { showReceivedDialog = false }, onSave = {
            viewModel.addStockReceived(it)
            showReceivedDialog = false
        })
    }

    if (showGivenDialog) {
        AddGivenDialog(onDismiss = { showGivenDialog = false }, onSave = {
            viewModel.addStockGiven(it)
            showGivenDialog = false
        })
    }
}

@Composable
fun MaterialsReceivedList(list: List<StockReceivedItem>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.product, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Qty: ${item.quantity}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Vendor: ${item.vendor} (${item.contactPerson} - ${item.contactNumber})")
                    Text("Received Date: ${item.receivedDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun MaterialGivenList(list: List<StockGivenItem>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(list) { item ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.equipment, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("Qty: ${item.quantity}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Department: ${item.department}")
                    Text("Given On: ${item.givenOn} | Received by: ${item.receivedBy}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun StockMaintenanceList(received: List<StockReceivedItem>, given: List<StockGivenItem>) {
    val receivedMap = received.groupBy { it.product }.mapValues { entry -> entry.value.sumOf { it.quantity } }
    val givenMap = given.groupBy { it.equipment }.mapValues { entry -> entry.value.sumOf { it.quantity } }
    val allProducts = (receivedMap.keys + givenMap.keys).distinct()

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(allProducts) { prod ->
            val rec = receivedMap[prod] ?: 0
            val giv = givenMap[prod] ?: 0
            val balance = rec - giv
            val (statusText, statusColor) = when {
                balance > 2 -> "In Stock" to Color(0xFF059669)
                balance in 1..2 -> "Low Stock" to Color(0xFFD97706)
                else -> "Out of Stock" to Color(0xFFDC2626)
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(prod, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Surface(
                            color = statusColor.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = statusText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total Received: $rec")
                        Text("Total Given: $giv")
                        Text("Balance: $balance", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddReceivedDialog(onDismiss: () -> Unit, onSave: (StockReceivedItem) -> Unit) {
    var vendor by remember { mutableStateOf("") }
    var person by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var product by remember { mutableStateOf("") }
    var qty by remember { mutableStateOf("10") }
    var date by remember { mutableStateOf("2026-03-10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Received Material") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = vendor, onValueChange = { vendor = it }, label = { Text("Vendor") })
                OutlinedTextField(value = person, onValueChange = { person = it }, label = { Text("Contact Person") })
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Number") })
                OutlinedTextField(value = product, onValueChange = { product = it }, label = { Text("Product Name") })
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") })
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Received Date (YYYY-MM-DD)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(StockReceivedItem("", vendor, person, contact, product, qty.toIntOrNull() ?: 1, date))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun AddGivenDialog(onDismiss: () -> Unit, onSave: (StockGivenItem) -> Unit) {
    var equipment by remember { mutableStateOf("") }
    var dept by remember { mutableStateOf("EMERGENCY ROOM") }
    var qty by remember { mutableStateOf("2") }
    var date by remember { mutableStateOf("2026-03-10") }
    var receiver by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Issue Material / Given") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = equipment, onValueChange = { equipment = it }, label = { Text("Equipment / Product Name") })
                OutlinedTextField(value = dept, onValueChange = { dept = it }, label = { Text("Department") })
                OutlinedTextField(value = qty, onValueChange = { qty = it }, label = { Text("Quantity") })
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Given On") })
                OutlinedTextField(value = receiver, onValueChange = { receiver = it }, label = { Text("Received By (Staff Name)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(StockGivenItem("", equipment, dept, qty.toIntOrNull() ?: 1, date, receiver))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
