package com.example.panitiahub.data.repository

import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.panitiahub.data.ExpenseItem
import com.example.panitiahub.data.supabase
import io.github.jan.supabase.auth.auth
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
    val receipt_path: String? = null,
    val receipt_file_name: String? = null,
    val created_by: String? = null
) {
    fun toDomain(): ExpenseItem {
        val dateString = try {
            val parsed = OffsetDateTime.parse(spent_at).atZoneSameInstant(ZoneId.systemDefault())
            parsed.toLocalDate().toString()
        } catch (_: Exception) {
            spent_at.take(10)
        }

        val fullDateString = try {
            val parsed = OffsetDateTime.parse(spent_at).atZoneSameInstant(ZoneId.systemDefault())
            parsed.format(DateTimeFormatter.ofPattern("dd MMMM yyyy · HH:mm", Locale.forLanguageTag("id-ID")))
        } catch (_: Exception) {
            spent_at
        }

        val hasValidReceipt = !receipt_path.isNullOrBlank() && !receipt_path.contains("no_receipt") && receipt_path != "none"

        return ExpenseItem(
            id = id,
            title = title,
            date = dateString,
            category = category,
            amount = amount,
            hasReceipt = hasValidReceipt,
            receiptFileName = receipt_file_name ?: if (hasValidReceipt) "nota_bukti.jpg" else null,
            dateTimeFull = fullDateString,
            picName = pic_name,
            note = description.orEmpty(),
            receiptPath = if (hasValidReceipt) receipt_path else "",
            ownerId = created_by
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
        if (path.isBlank() || path.contains("no_receipt") || path == "none") return ""
        return try {
            bucket.createSignedUrl(path, expiresIn = 5.minutes)
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun save(draft: ExpenseDraft): ExpenseItem {
        val original = draft.original
        require(draft.amount > 0 && draft.title.isNotBlank() && draft.category.isNotBlank()) {
            "Isi judul, kategori, dan nominal rupiah positif."
        }
        require(draft.picName.isNotBlank()) { "Isi nama PIC pengeluaran." }

        if (original == null) {
            val existing = table.select { filter { eq("id", draft.formId) } }.decodeSingleOrNull<ExpenseDto>()
            check(existing == null) {
                "Pengiriman sebelumnya sudah tersimpan. Kembali ke daftar untuk melihat atau mengubah pengeluaran tersebut."
            }
        }

        val userId = supabase.auth.currentSessionOrNull()?.user?.id
            ?: error("Sesi Supabase belum tersedia. Silakan masuk sebelum menyimpan pengeluaran.")
        val photo = draft.receipt
        var newPath: String? = null

        if (photo != null) {
            val extension = MimeTypeMap.getSingleton().getExtensionFromMimeType(photo.mimeType) ?: "jpg"
            val targetPath = "$userId/${UUID.randomUUID()}.$extension"
            try {
                withContext(Dispatchers.IO) {
                    bucket.upload(targetPath, photo.uri) { contentType = ContentType.parse(photo.mimeType) }
                }
                newPath = targetPath
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw IllegalStateException("Foto nota gagal diunggah ke Supabase Storage. Pengeluaran belum disimpan.", e)
            }
        }

        // Generate a UNIQUE path for every transaction to satisfy UNIQUE constraint 'event_expenses_receipt_path_key'
        val finalPath = newPath ?: original?.receiptPath ?: "$userId/no_receipt_${UUID.randomUUID()}.jpg"

        val saved = try {
            val values = buildJsonObject {
                put("title", draft.title.trim())
                put("category", draft.category)
                put("pic_name", draft.picName.trim())
                put("amount", draft.amount)
                put("description", draft.description.trim().ifEmpty { null })
                draft.spentAt?.let { put("spent_at", it) }
                put("receipt_path", finalPath)
                if (photo != null) {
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
                    }
                    select()
                }
            }

            result.decodeSingleOrNull<ExpenseDto>()?.toDomain()
                ?: run {
                    if (newPath != null) deleteUnusedReceipt(newPath)
                    error("Pengeluaran berhasil tersimpan tetapi gagal memuat ulang dari server.")
                }
        } catch (e: PostgrestRestException) {
            if (e.statusCode in 400..499 && newPath != null) deleteUnusedReceipt(newPath)
            throw e
        }

        val oldPath = original?.receiptPath
        if (newPath != null && !oldPath.isNullOrBlank() && !oldPath.contains("no_receipt") && oldPath != "none") {
            deleteUnusedReceipt(oldPath)
        }

        return saved
    }

    suspend fun deleteExpense(id: String) {
        val deleted = table.delete {
            filter { eq("id", id) }
            select()
        }.decodeSingleOrNull<ExpenseDto>() ?: error("Pengeluaran sudah dihapus atau tidak tersedia.")
        deleted.receipt_path?.let { if (!it.contains("no_receipt") && it != "none") deleteUnusedReceipt(it) }
    }

    private suspend fun deleteUnusedReceipt(path: String) {
        if (path.isBlank() || path.contains("no_receipt") || path == "none") return
        try {
            bucket.delete(path)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Cleanup error ignored safely
        }
    }
}
