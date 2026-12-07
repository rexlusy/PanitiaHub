package com.example.panitiahub.data

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage

val supabase = createSupabaseClient(
    supabaseUrl = "https://jxfyrciiokzehqzvywal.supabase.co",
    supabaseKey = "sb_publishable_g1zh_x5EwSB2GTOeMzwwRw_fkYX4xe-"
) {
    install(Postgrest)
    install(Storage)
    install(Realtime)
    install(Auth)
}
