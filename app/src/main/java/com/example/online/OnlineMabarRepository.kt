package com.example.online

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.GameId
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class OnlineMabarRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db: FirebaseFirestore =
        FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))

    suspend fun upsertUserProfile(uid: String, displayName: String, avatarIndex: Int): Result<Unit> {
        val path = "users/$uid"
        return try {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "uid" to uid,
                    "displayName" to displayName.trim().ifBlank { "Pemain" }.take(40),
                    "avatarIndex" to avatarIndex.coerceIn(0, 5),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                val update = mapOf(
                    "displayName" to displayName.trim().ifBlank { "Pemain" }.take(40),
                    "avatarIndex" to avatarIndex.coerceIn(0, 5),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun createRoom(
        hostUid: String,
        hostName: String,
        hostAvatar: Int,
        micEnabled: Boolean,
        gameId: GameId,
        maxPlayers: Int
    ): Result<OnlineRoom> {
        val code = generateRoomCode()
        val path = "rooms/$code"
        return try {
            val hostEntry = OnlinePlayerEntry(
                uid = hostUid,
                name = hostName.trim().ifBlank { "Host" }.take(24),
                avatarIndex = hostAvatar.coerceIn(0, 5),
                micEnabled = micEnabled
            )
            val clampedMax = maxPlayers.coerceIn(2, if (gameId == GameId.CHESS) 2 else 8)
            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to hostUid,
                "gameId" to gameId.routeKey,
                "status" to "waiting",
                "maxPlayers" to clampedMax,
                "memberUids" to listOf(hostUid),
                "players" to listOf(hostEntry.toMap()),
                "gameStateJson" to "{}",
                "turnUid" to hostUid,
                "version" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            val room = OnlineRoom(
                id = code,
                roomCode = code,
                hostUid = hostUid,
                gameId = gameId.routeKey,
                status = "waiting",
                maxPlayers = clampedMax,
                memberUids = listOf(hostUid),
                players = listOf(hostEntry),
                gameStateJson = "{}",
                turnUid = hostUid,
                version = 0L
            )
            Result.success(room)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(
        rawCode: String,
        uid: String,
        playerName: String,
        avatarIndex: Int,
        micEnabled: Boolean
    ): Result<OnlineRoom> {
        val code = rawCode.trim().uppercase()
        if (code.length < 6 || code.length > 8) {
            return Result.failure(IllegalArgumentException("Kode ruang harus 6–8 karakter."))
        }
        val path = "rooms/$code"
        return try {
            val docRef = db.document(path)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Ruang dengan kode '$code' tidak ditemukan."))
            }
            val room = snap.toOnlineRoomOrNull()
                ?: return Result.failure(IllegalStateException("Data ruang tidak valid."))

            if (uid in room.memberUids) {
                // Already in room -> update profile/mic and rejoin
                val updatedPlayers = room.players.map {
                    if (it.uid == uid) {
                        it.copy(
                            name = playerName.trim().ifBlank { it.name }.take(24),
                            avatarIndex = avatarIndex.coerceIn(0, 5),
                            micEnabled = micEnabled
                        )
                    } else it
                }
                docRef.update(
                    mapOf(
                        "players" to updatedPlayers.map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                return Result.success(room.copy(players = updatedPlayers))
            }

            if (room.status != "waiting") {
                return Result.failure(IllegalStateException("Permainan di ruang '$code' sudah dimulai atau selesai."))
            }
            if (room.memberUids.size >= room.maxPlayers) {
                return Result.failure(IllegalStateException("Ruang '$code' sudah penuh (${room.maxPlayers}/${room.maxPlayers})."))
            }

            val newEntry = OnlinePlayerEntry(
                uid = uid,
                name = playerName.trim().ifBlank { "Pemain" }.take(24),
                avatarIndex = avatarIndex.coerceIn(0, 5),
                micEnabled = micEnabled
            )
            val nextMembers = room.memberUids + uid
            val nextPlayers = room.players + newEntry
            docRef.update(
                mapOf(
                    "memberUids" to nextMembers,
                    "players" to nextPlayers.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(room.copy(memberUids = nextMembers, players = nextPlayers))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRoom(roomCode: String): Flow<Result<OnlineRoom?>> = callbackFlow {
        val code = roomCode.trim().uppercase()
        val path = "rooms/$code"
        val reg = db.document(path)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, path)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(Result.success(null))
                } else {
                    trySend(Result.success(snap.toOnlineRoomOrNull()))
                }
            }
        awaitClose { reg.remove() }
    }

    fun observeMyRooms(uid: String): Flow<Result<List<OnlineRoom>>> = callbackFlow {
        val path = "rooms"
        val reg = db.collection(path)
            .whereArrayContains("memberUids", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, path)
                    trySend(Result.failure(error))
                    return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { it.toOnlineRoomOrNull() }
                    ?.sortedByDescending { it.updatedAt?.seconds ?: 0L }
                    .orEmpty()
                trySend(Result.success(list))
            }
        awaitClose { reg.remove() }
    }

    suspend fun updateMicStatus(roomCode: String, uid: String, micEnabled: Boolean): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val snap = db.document(path).get().await()
            val room = snap.toOnlineRoomOrNull() ?: return Result.success(Unit)
            if (uid !in room.memberUids) return Result.success(Unit)
            val updatedPlayers = room.players.map {
                if (it.uid == uid) it.copy(micEnabled = micEnabled) else it
            }
            db.document(path).update(
                mapOf(
                    "players" to updatedPlayers.map { it.toMap() },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGameState(
        roomCode: String,
        status: String,
        gameStateJson: String,
        turnUid: String,
        nextVersion: Long
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to status,
                    "gameStateJson" to gameStateJson,
                    "turnUid" to turnUid,
                    "version" to nextVersion,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveOrDeleteRoom(roomCode: String, uid: String): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val snap = db.document(path).get().await()
            val room = snap.toOnlineRoomOrNull() ?: return Result.success(Unit)
            if (room.hostUid == uid || room.memberUids.size <= 1) {
                db.document(path).delete().await()
            } else {
                val remainingMembers = room.memberUids.filterNot { it == uid }
                val remainingPlayers = room.players.filterNot { it.uid == uid }
                db.document(path).update(
                    mapOf(
                        "memberUids" to remainingMembers,
                        "players" to remainingPlayers.map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toOnlineRoomOrNull(): OnlineRoom? {
        if (!exists()) return null
        val code = getString("roomCode") ?: id
        val hostUid = getString("hostUid") ?: return null
        val gameId = getString("gameId") ?: "chess"
        val status = getString("status") ?: "waiting"
        val maxPlayers = (getLong("maxPlayers") ?: 2L).toInt().coerceIn(2, 8)
        @Suppress("UNCHECKED_CAST")
        val memberUids = (get("memberUids") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val rawPlayers = (get("players") as? List<*>)?.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            OnlinePlayerEntry(
                uid = m["uid"] as? String ?: "",
                name = m["name"] as? String ?: "Pemain",
                avatarIndex = ((m["avatarIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 5),
                micEnabled = m["micEnabled"] as? Boolean ?: false
            )
        }.orEmpty()
        val gameStateJson = getString("gameStateJson") ?: "{}"
        val turnUid = getString("turnUid") ?: hostUid
        val version = getLong("version") ?: 0L
        val createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)

        return OnlineRoom(
            id = id,
            roomCode = code,
            hostUid = hostUid,
            gameId = gameId,
            status = status,
            maxPlayers = maxPlayers,
            memberUids = memberUids,
            players = rawPlayers,
            gameStateJson = gameStateJson,
            turnUid = turnUid,
            version = version,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) {
                append(alphabet[Random.nextInt(alphabet.length)])
            }
        }
    }
}
