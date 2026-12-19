package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.LikedTrackRecord
import com.example.data.model.Playlist
import com.example.data.model.PlaylistTrackRecord
import com.example.data.model.Track
import com.example.data.model.sanitizeFirestoreId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LibraryRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Użytkownik musi być zalogowany przez Google, aby korzystać z biblioteki.")
        }
        return uid
    }

    fun observePlaylists(uid: String): Flow<List<Playlist>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/playlists"
        emitAll(
            db.collection("users").document(uid).collection("playlists")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Playlist::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLikedTracks(uid: String): Flow<List<LikedTrackRecord>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/likedTracks"
        emitAll(
            db.collection("users").document(uid).collection("likedTracks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LikedTrackRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlaylistTracks(uid: String, playlistId: String): Flow<List<PlaylistTrackRecord>> = flow {
        if (uid.isBlank() || playlistId.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/playlists/$playlistId/tracks"
        emitAll(
            db.collection("users").document(uid)
                .collection("playlists").document(playlistId)
                .collection("tracks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PlaylistTrackRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPlaylist(
        name: String,
        description: String = "",
        coverKey: String = "default",
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Nazwa playlisty nie może być pusta." }
            val docRef = db.collection("users").document(uid).collection("playlists").document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to trimmedName,
                "description" to description.trim().take(300),
                "coverKey" to coverKey.take(500).ifBlank { "default" },
                "trackCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim().take(80)
            require(trimmedName.isNotEmpty()) { "Nazwa playlisty nie może być pusta." }
            val docRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "name" to trimmedName,
                    "description" to description.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId"
        return try {
            val uid = requireUserId()
            val plRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            path = plRef.path
            val tracksSnapshot = plRef.collection("tracks").get().await()
            val batch = db.batch()
            tracksSnapshot.documents.forEach { doc -> batch.delete(doc.reference) }
            batch.delete(plRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId/tracks"
        return try {
            val uid = requireUserId()
            val docId = sanitizeFirestoreId(track.trackId)
            val plRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            val trackRef = plRef.collection("tracks").document(docId)
            path = trackRef.path
            val existing = trackRef.get().await()
            if (existing.exists()) {
                return Result.success(Unit)
            }
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "playlistId" to playlistId,
                "trackId" to docId,
                "title" to track.title.trim().take(200).ifBlank { "Bez tytułu" },
                "artist" to track.artist.trim().take(160).ifBlank { "Nieznany artysta" },
                "genre" to track.genre.trim().take(80),
                "durationSec" to track.durationSec.coerceIn(0, 86400).toLong(),
                "artworkUrl" to track.artworkUrl.take(1000),
                "streamUrl" to track.streamUrl.take(1000),
                "allowDownload" to track.allowDownload,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val batch = db.batch()
            batch.set(trackRef, payload)
            val updateMap = mutableMapOf<String, Any>(
                "trackCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (track.artworkUrl.startsWith("https://")) {
                updateMap["coverKey"] = track.artworkUrl.take(500)
            }
            batch.update(plRef, updateMap)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/playlists/$playlistId/tracks/$trackId"
        return try {
            val uid = requireUserId()
            val docId = sanitizeFirestoreId(trackId)
            val plRef = db.collection("users").document(uid).collection("playlists").document(playlistId)
            val trackRef = plRef.collection("tracks").document(docId)
            path = trackRef.path
            val existing = trackRef.get().await()
            if (!existing.exists()) {
                return Result.success(Unit)
            }
            val plSnap = plRef.get().await()
            val currentCount = (plSnap.data?.get("trackCount") as? Number)?.toLong() ?: 0L
            val batch = db.batch()
            batch.delete(trackRef)
            val newCount = (currentCount - 1L).coerceAtLeast(0L)
            batch.update(
                plRef,
                mapOf(
                    "trackCount" to newCount,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(track: Track, currentlyLiked: Boolean): Result<Boolean> {
        val docId = sanitizeFirestoreId(track.trackId)
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/likedTracks/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("likedTracks").document(docId)
            path = docRef.path
            if (currentlyLiked) {
                docRef.delete().await()
                Result.success(false)
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "trackId" to docId,
                    "title" to track.title.trim().take(200).ifBlank { "Bez tytułu" },
                    "artist" to track.artist.trim().take(160).ifBlank { "Nieznany artysta" },
                    "genre" to track.genre.trim().take(80),
                    "durationSec" to track.durationSec.coerceIn(0, 86400).toLong(),
                    "artworkUrl" to track.artworkUrl.take(1000),
                    "streamUrl" to track.streamUrl.take(1000),
                    "allowDownload" to track.allowDownload,
                    "createdAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
