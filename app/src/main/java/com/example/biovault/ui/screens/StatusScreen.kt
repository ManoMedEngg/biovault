package com.example.biovault.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import java.io.InputStream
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.biovault.data.StatusLogItem
import com.example.biovault.ui.components.PhotoLightbox
import com.example.biovault.ui.components.exportToCsvIntent
import com.example.biovault.viewmodel.BioVaultViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusScreen(viewModel: BioVaultViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val user = viewModel.currentUser
    val isJunior = user?.role == "Junior Engineer"

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedLightboxUrl by remember { mutableStateOf<String?>(null) }
    var commentDialogLogId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Equipment Status & Breakdowns") },
                actions = {
                    IconButton(onClick = {
                        val csv = buildString {
                            appendLine("Log ID,Date Time,Activity Type,Department,Equipment Name,Asset Code,Condition,Issue / Work Done,Spare Parts,Next Due Date")
                            viewModel.statusLogs.forEach {
                                appendLine("${it.logId},${it.dateTime},${it.activityType},${it.department},${it.equipmentName},${it.assetCode},${it.equipmentCondition},\"${it.issueOrWorkDone}\",${it.sparePartsUsed},${it.nextDueDate}")
                            }
                        }
                        exportToCsvIntent(context, "Equipment_Status_Logs", csv)
                    }) {
                        Icon(Icons.Default.Download, contentDescription = "Export CSV")
                    }
                }
            )
        },
        floatingActionButton = {
            if (isJunior) {
                FloatingActionButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Log Status / Breakdown")
                }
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
            items(viewModel.statusLogs) { log ->
                val conditionColor = when (log.equipmentCondition) {
                    "Working" -> Color(0xFF059669)
                    "Under Observation" -> Color(0xFFD97706)
                    else -> Color(0xFFDC2626)
                }

                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.logId, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Surface(
                                color = conditionColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = log.equipmentCondition,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = conditionColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Text("${log.activityType} - ${log.equipmentName}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Asset Code: ${log.assetCode} | Dept: ${log.department}", style = MaterialTheme.typography.bodyMedium)
                        Text("Issue / Work Done: ${log.issueOrWorkDone}", style = MaterialTheme.typography.bodyMedium)

                        if (log.sparePartsUsed.isNotBlank()) {
                            Text("Spare Parts Used: ${log.sparePartsUsed}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        if (log.photoUrls.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                log.photoUrls.forEach { url ->
                                    AsyncImage(
                                        model = url,
                                        contentDescription = "Attachment",
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedLightboxUrl = url },
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }

                        if (log.seniorComment.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text("Senior Engineer Review:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    Text(log.seniorComment, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(log.dateTime, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (!isJunior && log.seniorComment.isBlank()) {
                                TextButton(onClick = { commentDialogLogId = log.logId }) {
                                    Text("Add Instruction / Review")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddStatusLogDialog(
            equipmentList = viewModel.equipmentList,
            onDismiss = { showAddDialog = false },
            onSave = { log, inputStream, fileName, mimeType ->
                scope.launch {
                    var uploadedUrl: String? = null
                    if (inputStream != null && fileName != null && mimeType != null) {
                        uploadedUrl = viewModel.uploadImageAndGetUrl(inputStream, fileName, mimeType)
                    }
                    val finalLog = if (uploadedUrl != null) log.copy(photoUrls = listOf(uploadedUrl)) else log
                    viewModel.addStatusLog(finalLog)
                    showAddDialog = false
                }
            }
        )
    }

    if (commentDialogLogId != null) {
        var commentText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { commentDialogLogId = null },
            title = { Text("Senior Engineer Comment") },
            text = {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    label = { Text("Review / Instructions") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (commentText.isNotBlank() && commentDialogLogId != null) {
                        viewModel.addSeniorComment(commentDialogLogId!!, commentText)
                        commentDialogLogId = null
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { commentDialogLogId = null }) { Text("Cancel") } }
        )
    }

    selectedLightboxUrl?.let { url ->
        PhotoLightbox(imageUrl = url, onDismiss = { selectedLightboxUrl = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStatusLogDialog(
    equipmentList: List<com.example.biovault.data.EquipmentItem>,
    onDismiss: () -> Unit,
    onSave: (StatusLogItem, InputStream?, String?, String?) -> Unit
) {
    val context = LocalContext.current
    var activityType by remember { mutableStateOf("Breakdown") }
    var condition by remember { mutableStateOf("Down") }
    var selectedEqIndex by remember { mutableIntStateOf(0) }
    var issue by remember { mutableStateOf("") }
    var parts by remember { mutableStateOf("") }
    var nextDue by remember { mutableStateOf("2026-04-10") }

    var attachedUri by remember { mutableStateOf<Uri?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> attachedUri = uri }
    )

    val activities = listOf("Installation", "General Check", "PM", "Calibration", "Breakdown")
    val conditions = listOf("Working", "Under Observation", "Down")

    val currentEq = if (equipmentList.isNotEmpty()) equipmentList[selectedEqIndex] else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Equipment Status") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(400.dp)) {
                item {
                    Text("Activity Type", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        activities.take(3).forEach { act ->
                            FilterChip(selected = activityType == act, onClick = { activityType = act }, label = { Text(act) })
                        }
                    }
                }

                item {
                    Text("Select Equipment Asset", style = MaterialTheme.typography.labelMedium)
                    if (equipmentList.isNotEmpty()) {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                            OutlinedTextField(
                                value = currentEq?.let { "${it.equipmentName} (${it.assetCode})" } ?: "Select",
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor()
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                equipmentList.forEachIndexed { idx, eq ->
                                    DropdownMenuItem(
                                        text = { Text("${eq.equipmentName} (${eq.assetCode})") },
                                        onClick = {
                                            selectedEqIndex = idx
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text("Equipment Condition", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        conditions.forEach { cond ->
                            FilterChip(selected = condition == cond, onClick = { condition = cond }, label = { Text(cond) })
                        }
                    }
                }

                item {
                    OutlinedTextField(value = issue, onValueChange = { issue = it }, label = { Text("Issue / Work Done") }, modifier = Modifier.fillMaxWidth())
                }

                item {
                    OutlinedTextField(value = parts, onValueChange = { parts = it }, label = { Text("Spare Parts Used (Optional)") }, modifier = Modifier.fillMaxWidth())
                }

                item {
                    OutlinedTextField(value = nextDue, onValueChange = { nextDue = it }, label = { Text("Next Due Date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
                }

                item {
                    Button(onClick = {
                        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (attachedUri == null) "Attach Photo (Camera / Gallery)" else "Photo Attached Successfully")
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val eq = currentEq
                if (eq != null && issue.isNotBlank()) {
                    val timeStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
                    val log = StatusLogItem(
                        id = "",
                        logId = "",
                        dateTime = timeStr,
                        activityType = activityType,
                        department = eq.department,
                        equipmentName = eq.equipmentName,
                        assetCode = eq.assetCode,
                        serialNumber = eq.serialNumber,
                        equipmentCondition = condition,
                        issueOrWorkDone = issue,
                        sparePartsUsed = parts,
                        nextDueDate = nextDue,
                        photoUrls = emptyList(),
                        seniorComment = ""
                    )

                    var inputStream: InputStream? = null
                    var fileName: String? = null
                    var mimeType: String? = null

                    if (attachedUri != null) {
                        try {
                            inputStream = context.contentResolver.openInputStream(attachedUri!!)
                            fileName = "biovault_${System.currentTimeMillis()}.jpg"
                            mimeType = "image/jpeg"
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }

                    onSave(log, inputStream, fileName, mimeType)
                }
            }) { Text("Submit Log") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
