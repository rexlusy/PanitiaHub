package com.example.panitiahub.data.repository

import com.example.panitiahub.data.TaskItem
import com.example.panitiahub.data.supabase
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class TaskDto(
    val id: String,
    val title: String,
    val division: String,
    @SerialName("pic_name") val picName: String,
    @SerialName("due_date") val dueDate: String,
    @SerialName("is_completed") val isCompleted: Boolean,
    val description: String? = null
) {
    fun toDomain() = TaskItem(
        id = id,
        title = title,
        division = division,
        picName = picName,
        dueDate = dueDate,
        isCompleted = isCompleted,
        description = description.orEmpty()
    )
}

object TaskRepository {
    private val table get() = supabase.from("event_tasks")

    suspend fun getTasks(): List<TaskItem> = table
        .select { order("created_at", Order.DESCENDING) }
        .decodeList<TaskDto>()
        .map(TaskDto::toDomain)

    suspend fun saveTask(task: TaskItem): TaskItem {
        val values = buildJsonObject {
            put("id", task.id)
            put("title", task.title.trim())
            put("division", task.division.trim())
            put("pic_name", task.picName.trim())
            put("due_date", task.dueDate.trim())
            put("is_completed", task.isCompleted)
            put("description", task.description.trim())
        }
        return table.insert(values) { select() }.decodeSingle<TaskDto>().toDomain()
    }

    suspend fun updateTask(task: TaskItem): TaskItem {
        val values = buildJsonObject {
            put("title", task.title.trim())
            put("division", task.division.trim())
            put("pic_name", task.picName.trim())
            put("due_date", task.dueDate.trim())
            put("is_completed", task.isCompleted)
            put("description", task.description.trim())
        }
        return table.update(values) {
            filter { eq("id", task.id) }
            select()
        }.decodeSingleOrNull<TaskDto>()?.toDomain()
            ?: error("Tugas tidak ditemukan atau perubahan ditolak.")
    }

    suspend fun deleteTask(id: String) {
        val removed = table.delete {
            filter { eq("id", id) }
            select()
        }.decodeSingleOrNull<TaskDto>()
        check(removed?.id == id) { "Tugas tidak ditemukan atau penghapusan ditolak." }
    }
}
