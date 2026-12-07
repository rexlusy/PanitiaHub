package com.example.panitiahub.data.repository

import com.example.panitiahub.data.LogisticsItem
import com.example.panitiahub.data.remote.LogisticsDto
import com.example.panitiahub.data.supabase
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.OffsetDateTime

@Serializable
data class LoanDraft(
    val id: String,
    val name: String,
    val code: String?,
    @SerialName("borrower_name") val borrowerName: String,
    val division: String,
    val quantity: Int,
    @SerialName("contact_number") val contactNumber: String?,
    @SerialName("borrowed_at") val borrowedAt: String,
    @SerialName("due_at") val dueAt: String?
)

object LogisticsRepository {
    private val loans get() = supabase.from("event_logistics")

    suspend fun getLogisticsItems(): List<LogisticsItem> {
        return loans.select { order("borrowed_at", Order.DESCENDING) }
            .decodeList<LogisticsDto>().map { it.toLogisticsItem() }
    }

    suspend fun loadDraft(id: String): LoanDraft {
        val row = loans.select { filter { eq("id", id) } }.decodeSingleOrNull<LogisticsDto>()
            ?: error("Catatan peminjaman tidak ditemukan.")
        return LoanDraft(row.id, row.name, row.code, row.borrowerName, row.division, row.quantity,
            row.contactNumber, row.borrowedAt, row.dueAt)
    }

    suspend fun insertLogistics(draft: LoanDraft): LogisticsItem {
        require(draft.quantity > 0) { "Jumlah unit harus lebih dari nol." }
        // The form keeps its UUID across retries if the network loses a write response.
        val row = try {
            loans.insert(draft) { select() }.decodeSingle<LogisticsDto>()
        } catch (e: PostgrestRestException) {
            if (e.code != "23505") throw e
            val existing = loans.select { filter { eq("id", draft.id) } }
                .decodeList<LogisticsDto>().singleOrNull() ?: throw e
            val sameFields = existing.name == draft.name && existing.code == draft.code &&
                existing.borrowerName == draft.borrowerName && existing.division == draft.division &&
                existing.quantity == draft.quantity && existing.contactNumber == draft.contactNumber &&
                OffsetDateTime.parse(existing.borrowedAt).toInstant() == Instant.parse(draft.borrowedAt) &&
                existing.dueAt?.let { OffsetDateTime.parse(it).toInstant() } == draft.dueAt?.let(Instant::parse)
            check(sameFields) { "Pengiriman sebelumnya sudah tercatat. Buka daftar untuk melihat datanya." }
            existing
        }
        return row.toLogisticsItem()
    }

    suspend fun updateLogistics(draft: LoanDraft): LogisticsItem {
        require(draft.quantity > 0) { "Jumlah unit harus lebih dari nol." }
        val fields = buildJsonObject {
            put("name", draft.name)
            put("code", draft.code)
            put("borrower_name", draft.borrowerName)
            put("division", draft.division)
            put("quantity", draft.quantity)
            put("contact_number", draft.contactNumber)
            put("borrowed_at", draft.borrowedAt)
            put("due_at", draft.dueAt)
        }
        return loans.update(fields) {
            filter { eq("id", draft.id) }
            select()
        }.decodeSingleOrNull<LogisticsDto>()?.toLogisticsItem()
            ?: error("Catatan peminjaman tidak ditemukan atau perubahan ditolak.")
    }

    suspend fun markAsReturned(id: String): LogisticsItem {
        val row = loans.update(mapOf("returned_at" to Instant.now().toString())) {
            filter {
                eq("id", id)
                eq("is_returned", false)
            }
            select()
        }.decodeList<LogisticsDto>().singleOrNull()
        check(row != null && row.id == id && row.isReturned) {
            "Pengembalian belum terkonfirmasi. Muat ulang daftar untuk memeriksa status pinjaman."
        }
        return row.toLogisticsItem()
    }

    suspend fun deleteLogistics(id: String) {
        val deleted = loans.delete {
            filter { eq("id", id) }
            select()
        }.decodeList<LogisticsDto>().singleOrNull()
        check(deleted?.id == id) { "Catatan tidak ditemukan atau akun ini tidak memiliki izin menghapusnya." }
    }
}
