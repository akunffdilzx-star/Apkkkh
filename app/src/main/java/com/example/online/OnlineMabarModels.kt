package com.example.online

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class OnlinePlayerEntry(
    val uid: String = "",
    val name: String = "",
    val avatarIndex: Int = 0,
    val micEnabled: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "name" to name.take(24),
        "avatarIndex" to avatarIndex.coerceIn(0, 5),
        "micEnabled" to micEnabled
    )
}

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val gameId: String = "chess",
    val status: String = "waiting",
    val maxPlayers: Int = 2,
    val memberUids: List<String> = emptyList(),
    val players: List<OnlinePlayerEntry> = emptyList(),
    val gameStateJson: String = "{}",
    val turnUid: String = "",
    val version: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
