package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val activePathwayId: String = "",
    val selectedPathwayIds: List<String> = emptyList(),
    val currentStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val lastActivityDate: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PathwayProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pathwayId: String = "",
    val completedLevelIds: List<String> = emptyList(),
    val unlockedLevelNumber: Long = 1L,
    val completedUnitIds: List<String> = emptyList(),
    val totalCompletedSessions: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LearningHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pathwayId: String = "",
    val levelId: String = "",
    val unitId: String = "",
    val lessonTitle: String = "",
    val correctCount: Long = 0L,
    val totalCount: Long = 1L,
    val activityDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
