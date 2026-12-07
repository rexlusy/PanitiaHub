package com.example.panitiahub.data.repository

import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.panitiahub.data.ExpenseItem
import com.example.panitiahub.data.supabase
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.storage.upload
import io.ktor.http.ContentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlin.time.Duration.Companion.minutes

data class ReceiptSelection(val uri: Uri, val name: String, val mimeType: String)

data class ExpenseDraft(
    val formId: String,
    val original: ExpenseItem?,
    val title: String,
    val category: String,
    val picName: String,
    val amount: Long,
    val description: String,
    val spentAt: String?,
    val receipt: ReceiptSelection?
)

@Serializable
private data class ExpenseDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val category: String,
    val amount: Long,
    val pic_name: String,
    val spent_at: String,
    val receipt_path: String,
    val receipt_file_name: String? = null,
    val created_by: String? = null
) {
    fun toDomain(): ExpenseItem {
        val time = OffsetDateTime.parse(spent_at).atZoneSameInstant(ZoneId.systemDefault())
        return ExpenseItem(
            id = id, title = title, date = time.toLocalDate().toString(), category = category,
            amount = amount, hasReceipt = true, receiptFileName = receipt_file_name,
            dateTimeFull = time.format(DateTimeFormatter.ofPattern("dd MMMM yyyy · HH:mm", Locale.forLanguageTag("id-ID"))),
            picName = pic_name, note = description.orEmpty(), receiptPath = receipt_path, ownerId = created_by
        )
    }
}

object ExpenseRepository {
    private val bucket get() = supabase.storage.from("receipt-photos")
    private val table get() = supabase.from("event_expenses")

    suspend fun getExpenses(): List<ExpenseItem> {
        return table.select { order("spent_at", Order.DESCENDING) }.decodeList<ExpenseDto>().map { it.toDomain() }
    }

    suspend fun signedUrl(path: String): String {
        return bucket.createSignedUrl(path, expiresIn = 5.minutes)
    }

    suspend fun save(draft: ExpenseDraft): ExpenseItem {
        val original = draft.original
        require(draft.amount > 0 && draft.title.isNotBlank() && draft.category.isNotBlank()) {
            "Isi judul, kategori, dan nominal rupiah positif."
        }
        require(draft.picName.isNotBlank()) { "Isi nama PIC pengeluaran." }
        // The previous request may have committed before the response was lost.
        // A retry can contain different fields or a new photo.
        if (original == null) {
            val existing = table.select { filter { eq("id", draft.formId) } }.decodeSingleOrNull<ExpenseDto>()
            check(existing == null) {
                "Pengiriman sebelumnya sudah tersimpan. Kembali ke daftar untuk melihat atau mengubah pengeluaran tersebut."
            }
        }
        val photo = draft.receipt
        val newPath = photo?.let {
            require(it.mimeType.startsWith("image/")) { "Pilih file foto nota." }
            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(it.mimeType) ?: "img"
            "tamu/${UUID.randomUUID()}.$extension"
        }
        require(newPath != null || original?.receiptPath != null) { "Pilih atau ambil foto nota terlebih dahulu." }
        if (newPath != null) {
            try {
                withContext(Dispatchers.IO) {
                    bucket.upload(newPath, photo.uri) { contentType = ContentType.parse(photo.mimeType) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                deleteUnusedReceipt(newPath)
                throw e
            }
        }
        val saved = try {
            val values = buildJsonObject {
                put("title", draft.title.trim())
                put("category", draft.category)
                put("pic_name", draft.picName.trim())
                put("amount", draft.amount)
                put("description", draft.description.trim().ifEmpty { null })
                draft.spentAt?.let { put("spent_at", it) }
                if (newPath != null) {
                    put("receipt_path", newPath)
                    put("receipt_file_name", photo.name)
                }
                if (original == null) {
                    put("id", draft.formId)
                    put("reimbursement_status", "diajukan")
                }
            }
            val result = if (original == null) {
                table.insert(values) { select() }
            } else {
                table.update(values) {
                    filter {
                        eq("id", original.id)
                        if (newPath != null && original.receiptPath != null) {
                            eq("receipt_path", original.receiptPath)
                        }
                    }
                    select()
                }
            }
            result.decodeSingleOrNull<ExpenseDto>()?.toDomain()
                ?: run {
                    if (newPath != null) deleteUnusedReceipt(newPath)
                    error("Pengeluaran atau notanya sudah berubah. Buka kembali dari daftar.")
                }
        } catch (e: PostgrestRestException) {
            // Remove a rejected write's upload. A lost response can still mean a committed row.
            if (e.statusCode in 400..499 && newPath != null) deleteUnusedReceipt(newPath)
            throw e
        }
        if (newPath != null && original?.receiptPath != null) deleteUnusedReceipt(original.receiptPath)
        return saved
    }

    suspend fun deleteExpense(id: String) {
        val deleted = table.delete {
            filter { eq("id", id) }
            select()
        }.decodeSingleOrNull<ExpenseDto>() ?: error("Pengeluaran sudah dihapus atau tidak tersedia.")
        deleteUnusedReceipt(deleted.receipt_path)
    }

    private suspend fun deleteUnusedReceipt(path: String) {
        try {
            bucket.delete(path)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The receipt may still be in use or cleanup may be unavailable.
        }
    }
}

