package com.example.biovault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.example.biovault.data.EquipmentItem
import com.example.biovault.ui.components.exportToCsvIntent
import com.example.biovault.viewmodel.BioVaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EquipmentScreen(viewModel: BioVaultViewModel) {
    val context = LocalContext.current
    val user = viewModel.currentUser
    val isJunior = user?.role == "Junior Engineer"

    var searchQuery by remember { mutableStateOf("") }
    var selectedDept by remember { mutableStateOf("Consolidated Equipment List") }
    var showAddDialog by remember { mutableStateOf(false) }

    val departments = listOf(
        "Consolidated Equipment List",
        "LABORATORY",
        "RADIOLOGY",
        "EMERGENCY ROOM",
        "DIALYSIS",
        "PHYSIOTHERAPY",
        "CARDIOLOGY",
        "INTENSIVE CARE UNIT",
        "LABOUR,DELIVERY & RECOVERY",
        "NEONATAL INTENSIVE CARE UNIT",
        "OPERATION THETER",
        "OPERATION THETER RECOVERY",
        "CENTRAL STERILE & SUPPLY DEPARTMENT",
        "GENERAL WARD"
    )

    val filteredList = viewModel.equipmentList.filter {
        val matchesDept = selectedDept == "Consolidated Equipment List" || it.department.equals(selectedDept, ignoreCase = true)
        val matchesSearch = it.equipmentName.contains(searchQuery, ignoreCase = true) ||
                it.assetCode.contains(searchQuery, ignoreCase = true) ||
                it.serialNumber.contains(searchQuery, ignoreCase = true)
        matchesDept && matchesSearch
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Equipment Master (${filteredList.size})") },
                actions = {
                    IconButton(onClick = {
                        val csv = buildString {
                            appendLine("S.No,Department,Equipment Name,Make,Model,Serial Number,Asset Code")
                            filteredList.forEachIndexed { idx, eq ->
                                appendLine("${idx + 1},${eq.department},${eq.equipmentName},${eq.make},${eq.model},${eq.serialNumber},${eq.assetCode}")
                            }
                        }
                        exportToCsvIntent(context, "Equipment_Master", csv)
                    }) {
                        Icon(Icons.Default.Download, contentDescription = "Export CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            if (isJunior) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Equipment")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search by Asset Code, Serial or Name") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            // Department Filter Pills
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                departments.forEach { dept ->
                    FilterChip(
                        selected = selectedDept == dept,
                        onClick = { selectedDept = dept },
                        label = { Text(dept) }
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredList) { eq ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(eq.equipmentName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = eq.assetCode,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Department: ${eq.department}", style = MaterialTheme.typography.bodyMedium)
                            Text("Make / Model: ${eq.make} - ${eq.model}", style = MaterialTheme.typography.bodyMedium)
                            Text("Serial No: ${eq.serialNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            if (isJunior) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { viewModel.deleteEquipment(eq.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Delete", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEquipmentDialog(
            departments = departments.filter { it != "Consolidated Equipment List" },
            onDismiss = { showAddDialog = false },
            onSave = { eq ->
                viewModel.addEquipment(eq)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddEquipmentDialog(departments: List<String>, onDismiss: () -> Unit, onSave: (EquipmentItem) -> Unit) {
    var dept by remember { mutableStateOf(departments.first()) }
    var name by remember { mutableStateOf("") }
    var make by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var assetCode by remember { mutableStateOf("PHS/LAB/01/100") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Equipment Item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Equipment Name") })
                OutlinedTextField(value = make, onValueChange = { make = it }, label = { Text("Make") })
                OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") })
                OutlinedTextField(value = serial, onValueChange = { serial = it }, label = { Text("Serial Number") })
                OutlinedTextField(value = assetCode, onValueChange = { assetCode = it }, label = { Text("Asset Code (e.g. PHS/LAB/01/100)") })
            }
        },
        confirmButton = {
            Button(onClick = {
                if (name.isNotBlank() && assetCode.isNotBlank()) {
                    onSave(EquipmentItem("", dept, name, make, model, serial, assetCode))
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
