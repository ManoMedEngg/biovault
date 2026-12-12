package com.example.biovault.data

data class UserProfile(
    val fullName: String = "",
    val email: String = "",
    val mobileNumber: String = "",
    val hospitalLocation: String = "Sholingur Hospital", // Sholingur Hospital or Thiruthani Hospital
    val role: String = "Junior Engineer" // Junior Engineer or Senior Engineer
)

data class EquipmentItem(
    val id: String = "",
    val department: String = "LABORATORY",
    val equipmentName: String = "",
    val make: String = "",
    val model: String = "",
    val serialNumber: String = "",
    val assetCode: String = "" // e.g. PHS/LAB/01/001
)

data class StockReceivedItem(
    val id: String = "",
    val vendor: String = "",
    val contactPerson: String = "",
    val contactNumber: String = "",
    val product: String = "",
    val quantity: Int = 1,
    val receivedDate: String = ""
)

data class StockGivenItem(
    val id: String = "",
    val equipment: String = "",
    val department: String = "",
    val quantity: Int = 1,
    val givenOn: String = "",
    val receivedBy: String = ""
)

data class StatusLogItem(
    val id: String = "",
    val logId: String = "",
    val dateTime: String = "",
    val activityType: String = "Breakdown", // Installation, General Check, PM, Calibration, Breakdown
    val department: String = "",
    val equipmentName: String = "",
    val assetCode: String = "",
    val serialNumber: String = "",
    val equipmentCondition: String = "Working", // Working, Under Observation, Down
    val issueOrWorkDone: String = "",
    val sparePartsUsed: String = "",
    val nextDueDate: String = "",
    val photoUrls: List<String> = emptyList(),
    val seniorComment: String = ""
)

data class ShippingToken(
    val id: String = "",
    val tokenNumber: String = "", // e.g. SHP-2026-001
    val direction: String = "Sholingur -> Thiruthani",
    val equipmentName: String = "",
    val serialNumber: String = "",
    val assetCode: String = "",
    val accessoriesIncluded: String = "",
    val senderNotes: String = "",
    val sentDateTime: String = "",
    val status: String = "IN-TRANSIT", // IN-TRANSIT, RECEIVED
    val receivedDateTime: String = "",
    val queriesOrDamage: String = ""
)

data class WorkLogEntry(
    val id: String = "",
    val dateTime: String = "",
    val date: String = "",
    val user: String = "",
    val role: String = "",
    val hospital: String = "",
    val actionType: String = "MANUAL_LOG",
    val details: String = "",
    val seniorReview: String = ""
)
