package com.example.data.repository

import com.example.data.model.LibraryEntry
import com.example.data.model.MediaAddon
import com.example.data.model.MediaItem
import com.example.data.model.PlaybackRequest
import com.example.data.model.UserProfile
import com.example.data.model.WatchProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class NarhRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : NarhDataSource {
    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .trim('_')
            .ifBlank { UUID.randomUUID().toString().replace("-", "_") }
            .take(120)
    }

    override fun observeProfiles(userId: String): Flow<List<UserProfile>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/profiles"
        emitAll(
            db.collection("users").document(uid).collection("profiles")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    override fun observeLibrary(userId: String, profileId: String): Flow<List<LibraryEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/library"
        emitAll(
            db.collection("users").document(uid).collection("library")
                .whereEqualTo("profileId", profileId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LibraryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    override fun observeWatchProgress(userId: String, profileId: String): Flow<List<WatchProgress>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .whereEqualTo("profileId", profileId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    override fun observeAddons(userId: String): Flow<List<MediaAddon>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/addons"
        emitAll(
            db.collection("users").document(uid).collection("addons")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MediaAddon::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    override suspend fun ensureDefaultProfile(userId: String, displayName: String?): Result<String> {
        val path = "users/$userId/profiles"
        return try {
            val uid = requireUserId(userId)
            val profilesRef = db.collection("users").document(uid).collection("profiles")
            val existing = profilesRef.get().await()
            if (!existing.isEmpty) {
                return Result.success(existing.documents.first().id)
            }
            val safeName = (displayName?.trim()?.takeIf { it.isNotBlank() } ?: "Cinema")
                .take(30)
            val docId = "main_profile"
            val payload = mapOf(
                "userId" to uid,
                "name" to safeName,
                "avatarColor" to "#FF4D6D",
                "avatarIcon" to "movie",
                "kidsMode" to false,
                "preferredQuality" to "1080p",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            profilesRef.document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun createProfile(
        userId: String,
        name: String,
        avatarColor: String,
        avatarIcon: String,
        kidsMode: Boolean,
        preferredQuality: String
    ): Result<String> {
        val cleanName = name.trim().take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Profile name is required"))
        val profileId = sanitizeDocId("prof_${System.currentTimeMillis()}_${cleanName.lowercase()}")
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId(userId)
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "avatarColor" to avatarColor.take(16).ifBlank { "#FF4D6D" },
                "avatarIcon" to avatarIcon.take(30).ifBlank { "movie" },
                "kidsMode" to kidsMode,
                "preferredQuality" to preferredQuality.take(16).ifBlank { "1080p" },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("profiles")
                .document(profileId).set(payload).await()
            Result.success(profileId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    override suspend fun updateProfile(
        userId: String,
        profileId: String,
        name: String,
        avatarColor: String,
        kidsMode: Boolean,
        preferredQuality: String
    ): Result<Unit> {
        val cleanName = name.trim().take(30)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("Profile name is required"))
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("profiles").document(profileId)
                .update(
                    mapOf(
                        "name" to cleanName,
                        "avatarColor" to avatarColor.take(16),
                        "kidsMode" to kidsMode,
                        "preferredQuality" to preferredQuality.take(16),
                        "updatedAt" to FieldValue.serverTimestamp()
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

    override suspend fun deleteProfile(userId: String, profileId: String): Result<Unit> {
        val path = "users/$userId/profiles/$profileId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("profiles").document(profileId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun upsertLibraryEntry(
        userId: String,
        profileId: String,
        media: MediaItem,
        status: String
    ): Result<Unit> {
        val safeMediaId = sanitizeDocId(media.id)
        val docId = sanitizeDocId("${profileId}_$safeMediaId")
        val path = "users/$userId/library/$docId"
        val normalizedType = if (media.mediaType in listOf("movie", "series", "stream")) media.mediaType else "movie"
        val normalizedStatus = if (status in listOf("watchlist", "completed")) status else "watchlist"

        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("library").document(docId)
            val snapshot = docRef.get().await()
            val streamUrl = media.streams.firstOrNull()?.url
                ?: media.episodes.firstOrNull()?.streamUrl
                ?: ""

            if (snapshot.exists()) {
                docRef.update(
                    mapOf(
                        "title" to media.title.take(200).ifBlank { "Untitled" },
                        "mediaType" to normalizedType,
                        "posterUrl" to media.posterUrl.take(1000),
                        "backdropUrl" to media.backdropUrl.take(1000),
                        "year" to media.year.take(16),
                        "rating" to media.rating.take(16),
                        "streamUrl" to streamUrl.take(1000),
                        "status" to normalizedStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "profileId" to profileId.take(128),
                        "mediaId" to media.id.take(128),
                        "title" to media.title.take(200).ifBlank { "Untitled" },
                        "mediaType" to normalizedType,
                        "posterUrl" to media.posterUrl.take(1000),
                        "backdropUrl" to media.backdropUrl.take(1000),
                        "year" to media.year.take(16),
                        "rating" to media.rating.take(16),
                        "streamUrl" to streamUrl.take(1000),
                        "status" to normalizedStatus,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeLibraryEntry(userId: String, docId: String): Result<Unit> {
        val path = "users/$userId/library/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("library").document(docId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveWatchProgress(
        userId: String,
        profileId: String,
        request: PlaybackRequest,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val safeMediaId = sanitizeDocId(request.mediaId)
        val docId = sanitizeDocId("${profileId}_$safeMediaId")
        val path = "users/$userId/progress/$docId"
        val normalizedType = if (request.mediaType in listOf("movie", "series", "stream")) request.mediaType else "movie"
        val safeDuration = durationMs.coerceAtLeast(0L)
        val safePos = positionMs.coerceAtLeast(0L)
        val isCompleted = safeDuration > 0L && safePos >= (safeDuration * 0.92).toLong()

        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("progress").document(docId)
            val snapshot = docRef.get().await()

            if (snapshot.exists()) {
                val updates = mutableMapOf<String, Any?>(
                    "title" to request.title.take(200).ifBlank { "Untitled" },
                    "mediaType" to normalizedType,
                    "posterUrl" to request.posterUrl.take(1000),
                    "backdropUrl" to request.backdropUrl.take(1000),
                    "streamUrl" to request.streamUrl.take(1000),
                    "episodeId" to request.episodeId?.take(128),
                    "episodeTitle" to request.episodeTitle?.take(200),
                    "seasonNumber" to request.seasonNumber.coerceIn(0, 1000),
                    "episodeNumber" to request.episodeNumber.coerceIn(0, 10000),
                    "positionMs" to safePos,
                    "durationMs" to safeDuration,
                    "completed" to isCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "profileId" to profileId.take(128),
                    "mediaId" to request.mediaId.take(128),
                    "title" to request.title.take(200).ifBlank { "Untitled" },
                    "mediaType" to normalizedType,
                    "posterUrl" to request.posterUrl.take(1000),
                    "backdropUrl" to request.backdropUrl.take(1000),
                    "streamUrl" to request.streamUrl.take(1000),
                    "episodeId" to request.episodeId?.take(128),
                    "episodeTitle" to request.episodeTitle?.take(200),
                    "seasonNumber" to request.seasonNumber.coerceIn(0, 1000),
                    "episodeNumber" to request.episodeNumber.coerceIn(0, 10000),
                    "positionMs" to safePos,
                    "durationMs" to safeDuration,
                    "completed" to isCompleted,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun removeWatchProgress(userId: String, docId: String): Result<Unit> {
        val path = "users/$userId/progress/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("progress").document(docId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveAddon(
        userId: String,
        addonId: String,
        name: String,
        manifestUrl: String,
        description: String,
        version: String,
        supportsCatalog: Boolean,
        supportsStream: Boolean,
        supportsSubtitles: Boolean,
        types: List<String>
    ): Result<Unit> {
        val docId = sanitizeDocId(addonId)
        val path = "users/$userId/addons/$docId"
        val boundedTypes = types.map { it.take(30) }.filter { it.isNotBlank() }.take(10)

        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid).collection("addons").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "name" to name.take(100).ifBlank { "Add-on" },
                        "manifestUrl" to manifestUrl.take(1000),
                        "description" to description.take(500),
                        "version" to version.take(32).ifBlank { "1.0.0" },
                        "enabled" to true,
                        "supportsCatalog" to supportsCatalog,
                        "supportsStream" to supportsStream,
                        "supportsSubtitles" to supportsSubtitles,
                        "types" to boundedTypes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "addonId" to addonId.take(128).ifBlank { docId },
                        "name" to name.take(100).ifBlank { "Add-on" },
                        "manifestUrl" to manifestUrl.take(1000),
                        "description" to description.take(500),
                        "version" to version.take(32).ifBlank { "1.0.0" },
                        "enabled" to true,
                        "supportsCatalog" to supportsCatalog,
                        "supportsStream" to supportsStream,
                        "supportsSubtitles" to supportsSubtitles,
                        "types" to boundedTypes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun toggleAddon(userId: String, docId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId/addons/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("addons").document(docId)
                .update(
                    mapOf(
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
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

    override suspend fun deleteAddon(userId: String, docId: String): Result<Unit> {
        val path = "users/$userId/addons/$docId"
        return try {
            val uid = requireUserId(userId)
            db.collection("users").document(uid).collection("addons").document(docId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }
}
