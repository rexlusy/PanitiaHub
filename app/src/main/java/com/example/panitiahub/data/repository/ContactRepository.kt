package com.example.panitiahub.data.repository

import com.example.panitiahub.data.ContactItem
import com.example.panitiahub.data.remote.ContactDto
import com.example.panitiahub.data.remote.supabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ContactRepository {
    private val client = supabaseClient

    suspend fun getContacts(): List<ContactItem> = withContext(Dispatchers.IO) {
        client.from("event_contacts").select {
            order(column = "created_at", order = Order.DESCENDING)
        }.decodeList<ContactDto>().map { it.toContactItem() }
    }

    suspend fun insertContact(contact: ContactItem): Boolean = withContext(Dispatchers.IO) {
        val dto = ContactDto.fromContactItem(contact)
        client.from("event_contacts").insert(dto) { select() }
        true
    }

    suspend fun updateContact(contact: ContactItem): Boolean = withContext(Dispatchers.IO) {
        val dto = ContactDto.fromContactItem(contact)
        client.from("event_contacts").update(dto) {
            filter { eq("id", dto.id) }
            select()
        }
        true
    }

    suspend fun deleteContact(id: String): Boolean = withContext(Dispatchers.IO) {
        client.from("event_contacts").delete {
            filter { eq("id", id) }
            select()
        }
        true
    }
}
