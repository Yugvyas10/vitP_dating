package com.example.vit_dating.data.dto

import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.VitCampus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MatchRowDto(
    val id: String,
    @SerialName("user_a_id") val userAId: String,
    @SerialName("user_b_id") val userBId: String,
    @SerialName("matched_at") val matchedAt: String,
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("last_message_preview") val lastMessagePreview: String? = null,
    @SerialName("unmatched_at") val unmatchedAt: String? = null
)

/**
 * Intentionally contains ONLY non-private display fields allowed for active matches.
 * Never request birth_date, preferred_* filters, or account metadata for another user.
 */
@Serializable
data class MatchProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val campus: String,
    val branch: String,
    @SerialName("graduation_year") val graduationYear: Int
)

@Serializable
data class MatchPhotoDto(
    @SerialName("user_id") val userId: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("sort_order") val sortOrder: Int
)

@Serializable
data class UnreadMessageMatchDto(
    @SerialName("match_id") val matchId: String
)

/**
 * Maps active match rows into [MatchSummary] objects sorted by most recent activity.
 * Defensively excludes unmatched rows, non-participant rows, and missing/blocked profiles.
 */
fun mapActiveMatches(
    currentUserId: String,
    matchRows: List<MatchRowDto>,
    profilesById: Map<String, MatchProfileDto>,
    photosByUserId: Map<String, List<MatchPhotoDto>>,
    unreadCountsByMatchId: Map<String, Int> = emptyMap(),
    timestampParser: (String) -> Long = ::parseIsoTimestampMillis
): List<MatchSummary> {
    if (currentUserId.isBlank()) return emptyList()

    return matchRows
        .asSequence()
        .filter { it.unmatchedAt == null }
        .filter { it.userAId == currentUserId || it.userBId == currentUserId }
        .mapNotNull { row ->
            val otherUserId = if (row.userAId == currentUserId) row.userBId else row.userAId
            if (otherUserId == currentUserId) return@mapNotNull null

            val otherProfile = profilesById[otherUserId] ?: return@mapNotNull null
            val primaryPhotoPath = photosByUserId[otherUserId]
                ?.minByOrNull { it.sortOrder }
                ?.storagePath
                ?.takeIf { it.isNotBlank() }

            val matchedAtMs = timestampParser(row.matchedAt)
            val lastMessageAtMs = row.lastMessageAt?.let(timestampParser)
            val campus = VitCampus.entries.firstOrNull {
                it.name.equals(otherProfile.campus, ignoreCase = true)
            } ?: VitCampus.BIBWEWADI

            MatchSummary(
                matchId = row.id,
                otherUserId = otherUserId,
                otherName = otherProfile.displayName,
                otherCampus = campus,
                otherBranch = otherProfile.branch,
                otherYear = otherProfile.graduationYear,
                matchedAtEpochMs = matchedAtMs,
                lastMessagePreview = row.lastMessagePreview,
                lastMessageAtEpochMs = lastMessageAtMs,
                unreadCount = (unreadCountsByMatchId[row.id] ?: 0).coerceAtLeast(0),
                accentPaletteIndex = (otherUserId.hashCode() and Int.MAX_VALUE) % 6,
                otherPhotoPath = primaryPhotoPath
            )
        }
        .sortedByDescending { it.lastMessageAtEpochMs ?: it.matchedAtEpochMs }
        .toList()
}
