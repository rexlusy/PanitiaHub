package com.example.panitiahub.data.repository

import com.example.panitiahub.data.NoticeDraft
import com.example.panitiahub.data.NoticeItem
import com.example.panitiahub.data.noticePriorities
import com.example.panitiahub.data.supabase
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class AnnouncementDto(
    val id: String,
    val title: String,
    val content: String,
    val priority: String,
    @SerialName("sender_name") val senderName: String,
    @SerialName("sender_role") val senderRole: String,
    @SerialName("published_at") val publishedAt: String
) {
    fun toDomain() = NoticeItem(id, title, content, senderName, senderRole, publishedAt, priority)
}

object AnnouncementRepository {
    private val table get() = supabase.from("event_announcements")

    suspend fun getAnnouncements(): List<NoticeItem> {
        return table.select {
            order("published_at", Order.DESCENDING)
        }.decodeList<AnnouncementDto>().map { it.toDomain() }
    }

    suspend fun saveAnnouncement(draft: NoticeDraft, editId: String?): NoticeItem {
        require(draft.title.isNotBlank() && draft.content.isNotBlank()) {
            "Judul dan isi pengumuman wajib diisi."
        }
        require(draft.senderName.isNotBlank() && draft.senderRole.isNotBlank()) {
            "Nama dan jabatan pengirim wajib diisi."
        }
        require(draft.priority in noticePriorities) { "Pilih prioritas pengumuman yang tersedia." }
        val row = buildJsonObject {
            if (editId == null) put("id", draft.id)
            put("title", draft.title.trim())
            put("content", draft.content.trim())
            put("priority", draft.priority)
            put("sender_name", draft.senderName.trim())
            put("sender_role", draft.senderRole.trim())
        }
        if (editId != null) {
            return table.update(row) {
                filter { eq("id", editId) }
                select()
            }.decodeSingleOrNull<AnnouncementDto>()?.toDomain()
                ?: error("Pengumuman tidak ditemukan atau perubahan ditolak.")
        }
        val saved = try {
            table.insert(row) { select() }.decodeSingle<AnnouncementDto>()
        } catch (error: PostgrestRestException) {
            if (error.code != "23505") throw error
            // The same form keeps its UUID when a publication response is lost.
            val existing = table.select { filter { eq("id", draft.id) } }.decodeSingle<AnnouncementDto>()
            check(existing.title == draft.title.trim() && existing.content == draft.content.trim() &&
                existing.priority == draft.priority && existing.senderName == draft.senderName.trim() &&
                existing.senderRole == draft.senderRole.trim()) {
                "Pengajuan sebelumnya sudah tersimpan. Periksa versinya di papan siaran."
            }
            existing
        }
        return saved.toDomain()
    }

    suspend fun deleteAnnouncement(id: String) {
        val removed = table.delete {
            filter { eq("id", id) }
            select()
        }.decodeSingleOrNull<AnnouncementDto>()
        check(removed?.id == id) { "Pengumuman tidak ditemukan atau penghapusan ditolak." }
    }
}
