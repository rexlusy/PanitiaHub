package com.example.panitiahub.data.repository

import com.example.panitiahub.data.NoticeDraft
import com.example.panitiahub.data.NoticeItem
import com.example.panitiahub.data.noticePriorities
import com.example.panitiahub.data.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.exception.PostgrestRestException
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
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

    private fun JsonObject?.text(key: String) =
        (this?.get(key) as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    suspend fun getAnnouncements(): List<NoticeItem> {
        return table.select {
            order("published_at", Order.DESCENDING)
        }.decodeList<AnnouncementDto>().map { it.toDomain() }
    }

    suspend fun saveAnnouncement(draft: NoticeDraft, editId: String?): NoticeItem {
        require(draft.title.isNotBlank() && draft.content.isNotBlank()) {
            "Judul dan isi pengumuman wajib diisi."
        }
        require(draft.priority in noticePriorities) { "Pilih prioritas pengumuman yang tersedia." }
        val activeUser = supabase.auth.currentUserOrNull()
            ?: error("Sesi Supabase belum tersedia. Silakan masuk sebelum menerbitkan pengumuman.")
        val senderName = activeUser.userMetadata.text("display_name")
            ?: activeUser.userMetadata.text("full_name")
            ?: activeUser.userMetadata.text("name")
            ?: activeUser.email
            ?: draft.senderName.trim()
        val senderRole = activeUser.appMetadata.text("panitiahub_role") ?: draft.senderRole.trim()
        require(senderName.isNotBlank() && senderRole.isNotBlank()) {
            "Identitas akun pengirim belum tersedia. Lengkapi profil sebelum menerbitkan."
        }
        val row = buildJsonObject {
            if (editId == null) put("id", draft.id)
            put("title", draft.title.trim())
            put("content", draft.content.trim())
            put("priority", draft.priority)
            put("sender_name", senderName)
            put("sender_role", senderRole)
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
                existing.priority == draft.priority && existing.senderName == senderName &&
                existing.senderRole == senderRole) {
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
