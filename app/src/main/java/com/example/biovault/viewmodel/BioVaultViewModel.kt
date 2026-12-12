package com.example.biovault.viewmodel

import android.app.Application
import android.util.Base64
import android.util.Log
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.biovault.data.*
import com.example.biovault.ui.theme.AppThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.text.SimpleDateFormat
import java.util.*

class BioVaultViewModel(application: Application) : AndroidViewModel(application) {

    // Theme mode
    var themeMode by mutableStateOf(AppThemeMode.CLINICAL_TEAL)
        private set

    fun updateThemeMode(mode: AppThemeMode) {
        themeMode = mode
    }

    // Sync status: "Live Synced", "Syncing...", "Queued"
    var syncStatus by mutableStateOf("Live Synced")
        private set

    // Current User Profile (defaults to logged in junior or unauthenticated login screen)
    var currentUser by mutableStateOf<UserProfile?>(
        UserProfile(
            fullName = "Rajesh Kumar",
            email = "rajesh.biomed@sholingur.hospital",
            mobileNumber = "9840123456",
            hospitalLocation = "Sholingur Hospital",
            role = "Junior Engineer"
        )
    )
        private set

    fun login(profile: UserProfile) {
        currentUser = profile
        addWorkLog("USER_LOGIN", "Logged in as ${profile.fullName} (${profile.role}) at ${profile.hospitalLocation}")
    }

    fun logout() {
        currentUser = null
    }

    // --- Data Lists ---
    private val _equipmentList = mutableStateOf(
        listOf(
            EquipmentItem("1", "LABORATORY", "Heamatology Analyser", "Nihon Kohden", "Celtac α", "NK-99281", "PHS/LAB/01/001"),
            EquipmentItem("2", "EMERGENCY ROOM", "Defibrillator", "Nihon Kohden", "Cardiolife", "NK-55410", "PHS/ER/01/018"),
            EquipmentItem("3", "INTENSIVE CARE UNIT", "Ventilator", "Dragger", "Savina 300", "DR-88102", "PHS/ICU/01/051"),
            EquipmentItem("4", "DIALYSIS", "Haemo Dialyzer Machine", "Fresenius", "4008s", "FR-33019", "PHS/DIAL/01/031"),
            EquipmentItem("5", "OPERATION THETER", "Anesthesia Workstation", "Dragger", "Fabius+", "DR-90211", "PHS/OT/01/085")
        )
    )
    val equipmentList: List<EquipmentItem> get() = _equipmentList.value

    private val _stockReceived = mutableStateOf(
        listOf(
            StockReceivedItem("1", "MedTech Supplies", "Mr. Ramesh", "9443123456", "ECG Leads Adult", 25, "2026-03-01"),
            StockReceivedItem("2", "Global Biomed", "Ms. Priya", "9841098765", "Pulse Oximeter Probe", 15, "2026-03-05")
        )
    )
    val stockReceived: List<StockReceivedItem> get() = _stockReceived.value

    private val _stockGiven = mutableStateOf(
        listOf(
            StockGivenItem("1", "ECG Leads Adult", "EMERGENCY ROOM", 5, "2026-03-02", "Dr. Anand"),
            StockGivenItem("2", "Pulse Oximeter Probe", "INTENSIVE CARE UNIT", 3, "2026-03-06", "Nurse Mary")
        )
    )
    val stockGiven: List<StockGivenItem> get() = _stockGiven.value

    private val _statusLogs = mutableStateOf(
        listOf(
            StatusLogItem(
                id = "1",
                logId = "LOG-2026-001",
                dateTime = "2026-03-10 10:30",
                activityType = "Breakdown",
                department = "LABORATORY",
                equipmentName = "Heamatology Analyser",
                assetCode = "PHS/LAB/01/001",
                serialNumber = "NK-99281",
                equipmentCondition = "Down",
                issueOrWorkDone = "Sample needle clog reported. Cleaned fluidics and replaced aspiration tubing.",
                sparePartsUsed = "Aspiration Tubing Kit #4",
                nextDueDate = "2026-04-10",
                photoUrls = listOf("https://images.unsplash.com/photo-1579165466741-7f35e4755660?auto=format&fit=crop&w=600&q=80"),
                seniorComment = "Verified calibration results. Good work."
            )
        )
    )
    val statusLogs: List<StatusLogItem> get() = _statusLogs.value

    private val _shippingTokens = mutableStateOf(
        listOf(
            ShippingToken(
                id = "1",
                tokenNumber = "SHP-2026-001",
                direction = "Sholingur -> Thiruthani",
                equipmentName = "Infusion Pump",
                serialNumber = "INF-4401",
                assetCode = "PHS/IP/01/004",
                accessoriesIncluded = "Power Cord, Pole Clamp",
                senderNotes = "Sent for preventive calibration check at central workshop.",
                sentDateTime = "2026-03-08 14:15",
                status = "IN-TRANSIT",
                receivedDateTime = "",
                queriesOrDamage = ""
            )
        )
    )
    val shippingTokens: List<ShippingToken> get() = _shippingTokens.value

    private val _workLogs = mutableStateOf(
        listOf(
            WorkLogEntry(
                id = "1",
                dateTime = "2026-03-10 09:00",
                date = "2026-03-10",
                user = "Rajesh Kumar",
                role = "Junior Engineer",
                hospital = "Sholingur Hospital",
                actionType = "STARTUP",
                details = "Daily biomedical systems startup checklist completed. All ICU and OT units operational.",
                seniorReview = "Approved by Senior Engineer."
            )
        )
    )
    val workLogs: List<WorkLogEntry> get() = _workLogs.value

    // --- Actions with Google Apps Script Sync ---

    fun addEquipment(item: EquipmentItem) {
        val newItem = item.copy(id = UUID.randomUUID().toString())
        _equipmentList.value = _equipmentList.value + newItem
        addWorkLog("ADD_EQUIPMENT", "Added equipment: ${newItem.equipmentName} (${newItem.assetCode})")
        triggerSync("ADD_EQUIPMENT", mapOf("assetCode" to newItem.assetCode, "name" to newItem.equipmentName))
    }

    fun deleteEquipment(id: String) {
        val item = _equipmentList.value.find { it.id == id }
        _equipmentList.value = _equipmentList.value.filter { it.id != id }
        if (item != null) {
            addWorkLog("DELETE_EQUIPMENT", "Deleted equipment ${item.assetCode}")
            triggerSync("DELETE_EQUIPMENT", mapOf("assetCode" to item.assetCode))
        }
    }

    fun addStockReceived(item: StockReceivedItem) {
        val newItem = item.copy(id = UUID.randomUUID().toString())
        _stockReceived.value = _stockReceived.value + newItem
        addWorkLog("ADD_STOCK_RECEIVED", "Received ${newItem.quantity}x ${newItem.product} from ${newItem.vendor}")
        triggerSync("ADD_STOCK_RECEIVED", mapOf("product" to newItem.product, "qty" to newItem.quantity))
    }

    fun addStockGiven(item: StockGivenItem) {
        val newItem = item.copy(id = UUID.randomUUID().toString())
        _stockGiven.value = _stockGiven.value + newItem
        addWorkLog("ADD_STOCK_GIVEN", "Issued ${newItem.quantity}x ${newItem.equipment} to ${newItem.department}")
        triggerSync("ADD_STOCK_GIVEN", mapOf("equipment" to newItem.equipment, "qty" to newItem.quantity))
    }

    fun addStatusLog(log: StatusLogItem) {
        val newLog = log.copy(id = UUID.randomUUID().toString(), logId = "LOG-2026-${String.format("%03d", _statusLogs.value.size + 1)}")
        _statusLogs.value = listOf(newLog) + _statusLogs.value
        addWorkLog("ADD_STATUS_LOG", "${newLog.activityType} logged for ${newLog.equipmentName} (${newLog.assetCode}) - Condition: ${newLog.equipmentCondition}")
        triggerSync("ADD_STATUS_LOG", mapOf("logId" to newLog.logId, "assetCode" to newLog.assetCode, "condition" to newLog.equipmentCondition))
    }

    fun addSeniorComment(logId: String, comment: String) {
        _statusLogs.value = _statusLogs.value.map {
            if (it.logId == logId || it.id == logId) it.copy(seniorComment = comment) else it
        }
        addWorkLog("SENIOR_COMMENT", "Senior comment added to log $logId: $comment")
        triggerSync("SENIOR_COMMENT", mapOf("logId" to logId, "comment" to comment))
    }

    fun addShippingToken(token: ShippingToken) {
        val newToken = token.copy(
            id = UUID.randomUUID().toString(),
            tokenNumber = "SHP-2026-${String.format("%03d", _shippingTokens.value.size + 1)}",
            sentDateTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        )
        _shippingTokens.value = listOf(newToken) + _shippingTokens.value
        addWorkLog("SHIPPING_DISPATCH", "Dispatched token ${newToken.tokenNumber}: ${newToken.equipmentName} (${newToken.direction})")
        triggerSync("SHIPPING_DISPATCH", mapOf("token" to newToken.tokenNumber, "direction" to newToken.direction))
    }

    fun receiveShippingToken(tokenId: String, queries: String) {
        val timeNow = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        _shippingTokens.value = _shippingTokens.value.map {
            if (it.id == tokenId || it.tokenNumber == tokenId) {
                it.copy(status = "RECEIVED", receivedDateTime = timeNow, queriesOrDamage = queries)
            } else it
        }
        addWorkLog("SHIPPING_RECEIVE", "Marked shipping token $tokenId as RECEIVED with queries: $queries")
        triggerSync("SHIPPING_RECEIVE", mapOf("token" to tokenId, "queries" to queries))
    }

    fun addManualLog(details: String) {
        addWorkLog("MANUAL_LOG", details)
        triggerSync("MANUAL_LOG", mapOf("details" to details))
    }

    private fun addWorkLog(actionType: String, details: String) {
        val user = currentUser ?: UserProfile("System", "system@biovault", "", "Sholingur Hospital", "System")
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val timeStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date())
        val entry = WorkLogEntry(
            id = UUID.randomUUID().toString(),
            dateTime = timeStr,
            date = dateStr,
            user = user.fullName,
            role = user.role,
            hospital = user.hospitalLocation,
            actionType = actionType,
            details = details,
            seniorReview = if (user.role == "Senior Engineer") "Reviewed by Senior" else "Pending Review"
        )
        _workLogs.value = listOf(entry) + _workLogs.value
    }

    private fun triggerSync(action: String, payload: Map<String, Any>) {
        val user = currentUser ?: return
        viewModelScope.launch {
            syncStatus = "Syncing..."
            val success = AppsScriptService.syncToWorkspace(action, payload, user)
            syncStatus = if (success) "Live Synced" else "Queued"
        }
    }

    suspend fun uploadImageAndGetUrl(inputStream: InputStream, fileName: String, mimeType: String): String? {
        return withContext(Dispatchers.IO) {
            try {
                val bytes = inputStream.readBytes()
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                val user = currentUser ?: UserProfile("Engineer", "eng@biovault.app", "", "Sholingur Hospital", "Junior Engineer")
                syncStatus = "Syncing..."
                val url = AppsScriptService.uploadPhoto(fileName, mimeType, base64, user)
                syncStatus = if (url != null) "Live Synced" else "Queued"
                url
            } catch (e: Exception) {
                Log.e("BioVaultVM", "Image upload conversion failed", e)
                syncStatus = "Queued"
                null
            }
        }
    }
}
