package com.example.vit_dating.domain.model

enum class SwipeDirection(val dbValue: String) {
    PASS("pass"),
    LIKE("like"),
    SUPER_LIKE("super_like")
}

enum class ReportReason(val displayName: String, val dbValue: String) {
    HARASSMENT("Harassment or disrespect", "harassment"),
    SPAM_OR_SCAM("Spam or scam", "spam_or_scam"),
    IMPERSONATION("Impersonation / fake profile", "impersonation"),
    INAPPROPRIATE_CONTENT("Inappropriate photos or bio", "inappropriate_content"),
    UNDERAGE("Suspected underage user", "underage"),
    OTHER("Something else", "other")
}

data class DiscoveryCandidate(
    val id: String,
    val displayName: String,
    val age: Int,
    val gender: Gender,
    val campus: VitCampus,
    val branch: String,
    val graduationYear: Int,
    val residenceType: ResidenceType? = null,
    val bio: String = "",
    val intent: DatingIntent = DatingIntent.FIGURING_OUT,
    val prompts: List<ProfilePrompt> = emptyList(),
    val interests: List<String> = emptyList(),
    val photoUrls: List<String> = emptyList(),
    val accentPaletteIndex: Int = 0
)

data class DiscoveryFilters(
    val campuses: Set<VitCampus> = VitCampus.entries.toSet(),
    val minAge: Int = 18,
    val maxAge: Int = 25,
    val minYear: Int = 2026,
    val maxYear: Int = 2031
)

data class QuotaState(
    val likesRemaining: Int = FREE_DAILY_LIKE_LIMIT,
    val likeLimit: Int = FREE_DAILY_LIKE_LIMIT,
    val superLikesRemaining: Int = FREE_DAILY_SUPER_LIKE_LIMIT,
    val superLikeLimit: Int = FREE_DAILY_SUPER_LIKE_LIMIT,
    val isUnlimited: Boolean = false
) {
    companion object {
        const val FREE_DAILY_LIKE_LIMIT = 25
        const val FREE_DAILY_SUPER_LIKE_LIMIT = 1
        const val PLUS_DAILY_SUPER_LIKE_LIMIT = 5
    }
}

data class SwipeOutcome(
    val isMatch: Boolean,
    val matchId: String?,
    val matchedCandidate: DiscoveryCandidate?,
    val quotaState: QuotaState
)

data class MatchSummary(
    val matchId: String,
    val otherUserId: String,
    val otherName: String,
    val otherCampus: VitCampus,
    val otherBranch: String,
    val otherYear: Int,
    val matchedAtEpochMs: Long,
    val lastMessagePreview: String? = null,
    val lastMessageAtEpochMs: Long? = null,
    val unreadCount: Int = 0,
    val accentPaletteIndex: Int = 0,
    val otherPhotoPath: String? = null
)
