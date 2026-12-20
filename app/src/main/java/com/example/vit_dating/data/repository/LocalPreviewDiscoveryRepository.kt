package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.DiscoveryFilters
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.MatchSummary
import com.example.vit_dating.domain.model.ProfilePrompt
import com.example.vit_dating.domain.model.QuotaState
import com.example.vit_dating.domain.model.ReportReason
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.SwipeDirection
import com.example.vit_dating.domain.model.SwipeOutcome
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.repository.DiscoveryRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Debug-only local preview discovery repository with grounded VIT Pune sample profiles.
 * Never wired in release builds (see AppConfig.dataSourceMode).
 */
class LocalPreviewDiscoveryRepository : DiscoveryRepository {
    private val allCandidates: List<DiscoveryCandidate> = sampleVitPuneCandidates()
    private val swipedIds = mutableSetOf<String>()
    private val blockedIds = mutableSetOf<String>()
    private val swipeHistory = ArrayDeque<DiscoveryCandidate>()

    private var quotaState = QuotaState()

    // Certain sample profiles reciprocate likes in debug preview so match + chat flows are testable.
    private val reciprocalIds = setOf("cand_ananya", "cand_rohan", "cand_meera")

    private val _matches = MutableStateFlow<List<MatchSummary>>(
        listOf(
            MatchSummary(
                matchId = "preview-match-seed",
                otherUserId = "seed_ishita",
                otherName = "Ishita",
                otherCampus = VitCampus.BIBWEWADI,
                otherBranch = "Computer Engineering",
                otherYear = 2027,
                matchedAtEpochMs = System.currentTimeMillis() - 86_400_000L,
                lastMessagePreview = "Vohra chai after OS lab?",
                lastMessageAtEpochMs = System.currentTimeMillis() - 3_600_000L,
                unreadCount = 1,
                accentPaletteIndex = 3
            )
        )
    )
    override val matches: StateFlow<List<MatchSummary>> = _matches.asStateFlow()

    override suspend fun loadQuota(): AppResult<QuotaState> = AppResult.Success(quotaState)

    override suspend fun loadCandidates(
        filters: DiscoveryFilters,
        limit: Int
    ): AppResult<List<DiscoveryCandidate>> {
        delay(220)
        val filtered = allCandidates
            .filter { it.id !in swipedIds && it.id !in blockedIds }
            .filter { candidate ->
                candidate.campus in filters.campuses &&
                    candidate.age in filters.minAge..filters.maxAge &&
                    candidate.graduationYear in filters.minYear..filters.maxYear
            }
            .take(limit)
        return AppResult.Success(filtered)
    }

    override suspend fun recordSwipe(
        candidate: DiscoveryCandidate,
        direction: SwipeDirection
    ): AppResult<SwipeOutcome> {
        delay(120)
        if (direction == SwipeDirection.LIKE && !quotaState.isUnlimited && quotaState.likesRemaining <= 0) {
            return AppResult.Failure(UiError.RateLimited("Daily like limit reached. Upgrade to VIT+ for unlimited likes."))
        }
        if (direction == SwipeDirection.SUPER_LIKE && quotaState.superLikesRemaining <= 0) {
            return AppResult.Failure(UiError.RateLimited("You've used your daily Super Like. Try again tomorrow."))
        }

        swipedIds += candidate.id
        swipeHistory.addLast(candidate)

        quotaState = when (direction) {
            SwipeDirection.PASS -> quotaState
            SwipeDirection.LIKE -> if (quotaState.isUnlimited) quotaState else quotaState.copy(
                likesRemaining = (quotaState.likesRemaining - 1).coerceAtLeast(0)
            )
            SwipeDirection.SUPER_LIKE -> quotaState.copy(
                superLikesRemaining = (quotaState.superLikesRemaining - 1).coerceAtLeast(0)
            )
        }

        val isMatch = (direction == SwipeDirection.LIKE || direction == SwipeDirection.SUPER_LIKE) &&
            candidate.id in reciprocalIds
        val matchId = if (isMatch) "match-${UUID.randomUUID().toString().take(8)}" else null

        if (isMatch && matchId != null) {
            val newMatch = MatchSummary(
                matchId = matchId,
                otherUserId = candidate.id,
                otherName = candidate.displayName,
                otherCampus = candidate.campus,
                otherBranch = candidate.branch,
                otherYear = candidate.graduationYear,
                matchedAtEpochMs = System.currentTimeMillis(),
                accentPaletteIndex = candidate.accentPaletteIndex
            )
            _matches.value = listOf(newMatch) + _matches.value
        }

        return AppResult.Success(
            SwipeOutcome(
                isMatch = isMatch,
                matchId = matchId,
                matchedCandidate = if (isMatch) candidate else null,
                quotaState = quotaState
            )
        )
    }

    override suspend fun rewindLastSwipe(): AppResult<DiscoveryCandidate?> {
        // Rewind requires server-verified VIT+ entitlement in live builds.
        return AppResult.Failure(UiError.Forbidden("Rewind is included with VIT+."))
    }

    override suspend fun blockUser(targetUserId: String): AppResult<Unit> {
        blockedIds += targetUserId
        swipedIds += targetUserId
        _matches.value = _matches.value.filterNot { it.otherUserId == targetUserId }
        return AppResult.Success(Unit)
    }

    override suspend fun reportUser(
        targetUserId: String,
        reason: ReportReason,
        details: String
    ): AppResult<Unit> {
        delay(120)
        return AppResult.Success(Unit)
    }

    override suspend fun unmatch(matchId: String): AppResult<Unit> {
        _matches.value = _matches.value.filterNot { it.matchId == matchId }
        return AppResult.Success(Unit)
    }

    override suspend fun loadMatches(): AppResult<List<MatchSummary>> {
        delay(150)
        return AppResult.Success(_matches.value)
    }

    override fun clearMatches() {
        _matches.value = emptyList()
    }

    override fun markMatchReadLocally(matchId: String) {
        _matches.value = _matches.value.map { match ->
            if (match.matchId == matchId && match.unreadCount != 0) {
                match.copy(unreadCount = 0)
            } else {
                match
            }
        }
    }

    private fun sampleVitPuneCandidates(): List<DiscoveryCandidate> = listOf(
        DiscoveryCandidate(
            id = "cand_ananya",
            displayName = "Ananya",
            age = 21,
            gender = Gender.WOMAN,
            campus = VitCampus.BIBWEWADI,
            branch = "Computer Engineering",
            graduationYear = 2027,
            residenceType = ResidenceType.HOSTEL,
            bio = "Usually between Sharad Arena coffee runs and pretending to enjoy compiler design. Looking for someone who gets genuinely excited about indie films.",
            intent = DatingIntent.LONG_TERM,
            prompts = listOf(
                ProfilePrompt(
                    question = "My ideal evening around Bibwewadi / FC Road",
                    answer = "Filter coffee, a bookstore browse on FC Road, and debating movie endings way past dinner."
                )
            ),
            interests = listOf("fc_road_cafes", "cinema", "indie_music", "photography", "coffee"),
            accentPaletteIndex = 0
        ),
        DiscoveryCandidate(
            id = "cand_kabir",
            displayName = "Kabir",
            age = 22,
            gender = Gender.MAN,
            campus = VitCampus.KONDHWA,
            branch = "AI & Data Science",
            graduationYear = 2026,
            residenceType = ResidenceType.DAY_SCHOLAR,
            bio = "Morning runner, part-time guitarist, full-time Formula 1 overthinker. Will gladly drive up to Sinhagad at 5:30 AM.",
            intent = DatingIntent.OPEN_TO_SERIOUS,
            prompts = listOf(
                ProfilePrompt(
                    question = "My go-to spot near campus after lectures",
                    answer = "Quiet corner cafe with cold brew and zero deadline talk."
                )
            ),
            interests = listOf("sinhagad_treks", "f1", "running", "coffee", "street_food"),
            accentPaletteIndex = 1
        ),
        DiscoveryCandidate(
            id = "cand_meera",
            displayName = "Meera",
            age = 20,
            gender = Gender.WOMAN,
            campus = VitCampus.BIBWEWADI,
            branch = "Information Technology",
            graduationYear = 2028,
            residenceType = ResidenceType.PG,
            bio = "Design club regular, badminton skeptic turned addict, collecting good playlists and bad puns.",
            intent = DatingIntent.FIGURING_OUT,
            prompts = listOf(
                ProfilePrompt(
                    question = "A VIT fest memory I'll never forget",
                    answer = "Running backstage with duct tape and espresso 10 minutes before our stage cue."
                )
            ),
            interests = listOf("design", "badminton", "indie_music", "travel", "dance"),
            accentPaletteIndex = 2
        ),
        DiscoveryCandidate(
            id = "cand_rohan",
            displayName = "Rohan",
            age = 21,
            gender = Gender.MAN,
            campus = VitCampus.BIBWEWADI,
            branch = "Mechanical Engineering",
            graduationYear = 2027,
            residenceType = ResidenceType.HOSTEL,
            bio = "Half CAD, half weekend road trips. Strong opinions about misal pav hierarchy across Pune.",
            intent = DatingIntent.CASUAL,
            prompts = listOf(
                ProfilePrompt(
                    question = "You should swipe right if",
                    answer = "You have a favorite late-night chai spot or beat me at badminton."
                )
            ),
            interests = listOf("travel", "badminton", "street_food", "gym", "football"),
            accentPaletteIndex = 4
        ),
        DiscoveryCandidate(
            id = "cand_sanya",
            displayName = "Sanya",
            age = 21,
            gender = Gender.WOMAN,
            campus = VitCampus.KONDHWA,
            branch = "Electronics & Telecom",
            graduationYear = 2027,
            residenceType = ResidenceType.DAY_SCHOLAR,
            bio = "Analog film camera in my tote bag, sci-fi novel half finished, trying every sourdough bakery in Pune.",
            intent = DatingIntent.LONG_TERM,
            prompts = listOf(
                ProfilePrompt(
                    question = "Two truths and a lie",
                    answer = "I won a campus hackathon, I hate rain treks, I've read Dune three times."
                )
            ),
            interests = listOf("photography", "books", "hackathons", "coffee", "cinema"),
            accentPaletteIndex = 5
        )
    )
}
