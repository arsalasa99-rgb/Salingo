package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.LearningHistoryItem
import com.example.data.model.PathwayProgressState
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

/**
 * Authenticated Firestore synchronization layer targeting strictly the provisioned named database
 * from R.string.firestore_database_id. Never called when unauthenticated; all writes fail-fast
 * on requireUserId() and return Result<Unit> for crash-safe operation.
 */
class FirestoreSyncRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        require(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfileDoc?> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePathwayProgress(userId: String): Flow<List<PathwayProgressDoc>> = flow {
        if (userId.isBlank() || auth.currentUser?.uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/pathwayProgress"
        emitAll(
            db.collection("users").document(userId).collection("pathwayProgress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PathwayProgressDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == userId) {
                        handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        activePathwayId: String,
        selectedPathwayIds: Set<String>,
        currentStreak: Int,
        longestStreak: Int,
        lastActivityDate: String?
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val safeName = displayName.trim().ifBlank { "Pembelajar Sasak" }.take(80)
            val safeActive = activePathwayId.trim().ifBlank { "ngeno_ngene" }.take(64)
            val safeSelected = (selectedPathwayIds + safeActive).take(10)
            val safeCurrent = currentStreak.coerceIn(0, 10000)
            val safeLongest = maxOf(safeCurrent, longestStreak).coerceIn(0, 10000)
            val safeDate = lastActivityDate?.trim()?.takeIf { it.length in 8..20 }

            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val updateMap = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "activePathwayId" to safeActive,
                    "selectedPathwayIds" to safeSelected,
                    "currentStreak" to safeCurrent,
                    "longestStreak" to safeLongest,
                    "lastActivityDate" to safeDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                @Suppress("UNCHECKED_CAST")
                docRef.update(updateMap as Map<String, Any>).await()
            } else {
                val createMap = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "activePathwayId" to safeActive,
                    "selectedPathwayIds" to safeSelected,
                    "currentStreak" to safeCurrent,
                    "longestStreak" to safeLongest,
                    "lastActivityDate" to safeDate,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertPathwayProgress(progress: PathwayProgressState): Result<Unit> {
        var path = "users/unauthenticated/pathwayProgress/${progress.pathwayId}"
        return try {
            val uid = requireUserId()
            val safePathwayId = progress.pathwayId.trim().take(64)
            require(safePathwayId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid pathway ID" }
            path = "users/$uid/pathwayProgress/$safePathwayId"

            val docRef = db.collection("users").document(uid)
                .collection("pathwayProgress").document(safePathwayId)
            val existingSnap = docRef.get().await()

            val completedLevels = progress.completedLevelIds.take(100)
            val unlocked = progress.unlockedLevelNumber.coerceIn(1, 48)
            val completedUnits = progress.completedUnitIds.take(20)
            val sessions = progress.totalCompletedSessions.coerceIn(0, 100000)

            if (existingSnap.exists()) {
                val updatePayload = mapOf(
                    "completedLevelIds" to completedLevels,
                    "unlockedLevelNumber" to unlocked,
                    "completedUnitIds" to completedUnits,
                    "totalCompletedSessions" to sessions,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            } else {
                val createPayload = mapOf(
                    "userId" to uid,
                    "pathwayId" to safePathwayId,
                    "completedLevelIds" to completedLevels,
                    "unlockedLevelNumber" to unlocked,
                    "completedUnitIds" to completedUnits,
                    "totalCompletedSessions" to sessions,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addLearningHistory(item: LearningHistoryItem): Result<Unit> {
        var path = "users/unauthenticated/learningHistory/${item.id}"
        return try {
            val uid = requireUserId()
            val safeId = item.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
            path = "users/$uid/learningHistory/$safeId"
            val total = item.totalCount.coerceIn(1, 100)
            val correct = item.correctCount.coerceIn(0, total)
            val payload = mapOf(
                "userId" to uid,
                "pathwayId" to item.pathwayId.take(64),
                "levelId" to item.levelId.take(64),
                "unitId" to item.unitId.take(64),
                "lessonTitle" to item.lessonTitle.trim().ifBlank { "Pelajaran" }.take(120),
                "correctCount" to correct,
                "totalCount" to total,
                "activityDate" to item.activityDate.take(20),
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid)
                .collection("learningHistory").document(safeId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
