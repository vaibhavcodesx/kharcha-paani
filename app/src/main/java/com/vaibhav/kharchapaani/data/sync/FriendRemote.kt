package com.vaibhav.kharchapaani.data.sync

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Someone added by QR or friend link: a real account, so they can be put straight into a group. */
@Serializable
data class LinkedFriend(
    @SerialName("profile_id") val profileId: String,
    @SerialName("display_name") val displayName: String? = null,
)

@Serializable
data class FriendCode(val code: String)

/** Online only, like group membership (supabase/migrations/20261222000000_friend_links.sql). */
interface FriendRemote {
    suspend fun myCode(): String

    /** Null for an unknown or expired code, or your own. */
    suspend fun addFriend(code: String): LinkedFriend?

    suspend fun friends(): List<LinkedFriend>

    suspend fun removeFriend(profileId: String)

    suspend fun addToGroup(groupRemoteId: String, profileId: String)
}

class SupabaseFriendRemote(private val supabase: SupabaseClient) : FriendRemote {

    override suspend fun myCode(): String =
        supabase.postgrest.rpc("my_friend_code").decodeList<FriendCode>().first().code

    override suspend fun addFriend(code: String): LinkedFriend? =
        supabase.postgrest.rpc("add_friend", buildJsonObject { put("p_code", code) })
            .decodeList<LinkedFriend>().firstOrNull()

    override suspend fun friends(): List<LinkedFriend> =
        supabase.postgrest.rpc("my_friends").decodeList<LinkedFriend>()

    override suspend fun removeFriend(profileId: String) {
        supabase.postgrest.rpc("remove_friend", buildJsonObject { put("p_profile_id", profileId) })
    }

    override suspend fun addToGroup(groupRemoteId: String, profileId: String) {
        supabase.postgrest.rpc(
            "add_friend_to_group",
            buildJsonObject {
                put("p_group_id", groupRemoteId)
                put("p_profile_id", profileId)
            },
        )
    }
}
