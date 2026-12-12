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
import com.example.biovault.data.ShippingToken
import com.example.biovault.ui.components.exportToCsvIntent
import com.example.biovault.viewmodel.BioVaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShippingScreen(viewModel: BioVaultViewModel) {
    val context = LocalContext.current
    var showDispatchDialog by remember { mutableStateOf(false) }
    var receiveDialogTokenId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Inter-Hospital Shipping Tokens") },
                actions = {
                    IconButton(onClick = {
                        val csv = buildString {
                            appendLine("Token Number,Direction,Equipment Name,Serial Number,Asset Code,Accessories,Sender Notes,Sent Date,Status,Received Date,Queries")
                            viewModel.shippingTokens.forEach {
                                appendLine("${it.tokenNumber},${it.direction},${it.equipmentName},${it.serialNumber},${it.assetCode},\"${it.accessoriesIncluded}\",\"${it.senderNotes}\",${it.sentDateTime},${it.status},${it.receivedDateTime},\"${it.queriesOrDamage}\"")
                            }
                        }
                        exportToCsvIntent(context, "Shipping_Tokens", csv)
                    }) {
                        Icon(Icons.Default.Download, contentDescription = "Export CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showDispatchDialog = true }) {
                Icon(Icons.Default.LocalShipping, contentDescription = "Dispatch Equipment")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(viewModel.shippingTokens) { token ->
                val isInTransit = token.status == "IN-TRANSIT"
                val statusColor = if (isInTransit) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(token.tokenNumber, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Surface(
                                color = statusColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = token.status,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text("Direction: ${token.direction}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                        Text("Equipment: ${token.equipmentName} (${token.assetCode})", style = MaterialTheme.typography.bodyMedium)
                        Text("Accessories: ${token.accessoriesIncluded}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Notes: ${token.senderNotes}", style = MaterialTheme.typography.bodySmall)

                        if (!isInTransit) {
                            Text("Received At: ${token.receivedDateTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            if (token.queriesOrDamage.isNotBlank()) {
                                Text("Queries / Damage: ${token.queriesOrDamage}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Sent: ${token.sentDateTime}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (isInTransit) {
                                Button(onClick = { receiveDialogTokenId = token.tokenNumber }) {
                                    Text("Mark as Received")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDispatchDialog) {
        DispatchTokenDialog(
            onDismiss = { showDispatchDialog = false },
            onSave = { token ->
                viewModel.addShippingToken(token)
                showDispatchDialog = false
            }
        )
    }

    if (receiveDialogTokenId != null) {
        var queriesText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { receiveDialogTokenId = null },
            title = { Text("Receive Token $receiveDialogTokenId") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Any Queries / Physical Damage / Missing Accessories?")
                    OutlinedTextField(
                        value = queriesText,
                        onValueChange = { queriesText = it },
                        label = { Text("Queries / Remarks (Optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (receiveDialogTokenId != null) {
                        viewModel.receiveShippingToken(receiveDialogTokenId!!, queriesText)
                        receiveDialogTokenId = null
                    }
                }) { Text("Confirm Received") }
            },
            dismissButton = { TextButton(onClick = { receiveDialogTokenId = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun DispatchTokenDialog(onDismiss: () -> Unit, onSave: (ShippingToken) -> Unit) {
    var direction by remember { mutableStateOf("Sholingur -> Thiruthani") }
    var eqName by remember { mutableStateOf("") }
    var serial by remember { mutableStateOf("") }
    var assetCode by remember { mutableStateOf("") }
    var accessories by remember { mutableStateOf("Power Cord, Manual") }
    var notes by remember { mutableStateOf("") }

    val directions = listOf("Sholingur -> Thiruthani", "Thiruthani -> Sholingur")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dispatch Shipping Token") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Direction", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    directions.forEach { dir ->
                        FilterChip(selected = direction == dir, onClick = { direction = dir }, label = { Text(dir) })
                    }
                }
                OutlinedTextField(value = eqName, onValueChange = { eqName = it }, label = { Text("Equipment Name") })
                OutlinedTextField(value = serial, onValueChange = { serial = it }, label = { Text("Serial Number") })
                OutlinedTextField(value = assetCode, onValueChange = { assetCode = it }, label = { Text("Asset Code") })
                OutlinedTextField(value = accessories, onValueChange = { accessories = it }, label = { Text("Accessories Included") })
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Sender Notes") })
            }
        },
        confirmButton = {
            Button(onClick = {
                if (eqName.isNotBlank() && assetCode.isNotBlank()) {
                    onSave(
                        ShippingToken(
                            id = "",
                            tokenNumber = "",
                            direction = direction,
                            equipmentName = eqName,
                            serialNumber = serial,
                            assetCode = assetCode,
                            accessoriesIncluded = accessories,
                            senderNotes = notes,
                            sentDateTime = "",
                            status = "IN-TRANSIT",
                            receivedDateTime = "",
                            queriesOrDamage = ""
                        )
                    )
                }
            }) { Text("Generate Token") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
