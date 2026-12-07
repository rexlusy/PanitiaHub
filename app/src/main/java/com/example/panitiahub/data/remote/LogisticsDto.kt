package com.example.panitiahub.data.remote

import com.example.panitiahub.data.LogisticsItem
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LogisticsDto(
    @SerialName("id")
    val id: String,
    @SerialName("name")
    val name: String,
    @SerialName("code")
    val code: String? = null,
    @SerialName("borrower_name")
    val borrowerName: String,
    @SerialName("division")
    val division: String,
    @SerialName("contact_number")
    val contactNumber: String? = null,
    @SerialName("quantity")
    val quantity: Int,
    @SerialName("borrowed_at")
    val borrowedAt: String,
    @SerialName("due_at")
    val dueAt: String? = null,
    @SerialName("returned_at")
    val returnedAt: String? = null,
    @SerialName("is_returned")
    val isReturned: Boolean = false
) {
    fun toLogisticsItem(): LogisticsItem = LogisticsItem(
        id = id,
        name = name,
        code = code ?: "—",
        quantity = quantity,
        unitLabel = "unit",
        borrowerName = borrowerName,
        division = division,
        contactNumber = contactNumber ?: "—",
        borrowDateTime = formatDate(borrowedAt),
        returnDateTime = dueAt?.let(::formatDate) ?: "Belum ditentukan",
        isReturned = isReturned,
        iconType = when {
            name.contains("Kabel", true) -> "KABEL"
            name.contains("Pointer", true) -> "POINTER"
            else -> "HT"
        }
    )
}

private fun formatDate(value: String): String {
    val date = OffsetDateTime.parse(value).atZoneSameInstant(ZoneId.systemDefault())
    return date.format(DateTimeFormatter.ofPattern("dd MMM uuuu · HH.mm z", Locale.forLanguageTag("id-ID")))
}
