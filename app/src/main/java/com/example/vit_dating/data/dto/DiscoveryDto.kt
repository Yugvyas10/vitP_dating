package com.example.vit_dating.data.dto

import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.DiscoveryCandidate
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.ProfilePrompt
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.VitCampus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class DiscoveryCandidateDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    val age: Int,
    val gender: String,
    val campus: String,
    val branch: String,
    @SerialName("graduation_year") val graduationYear: Int,
    @SerialName("residence_type") val residenceType: String? = null,
    val bio: String = "",
    val intent: String = "figuring_out",
    val prompts: List<ProfilePrompt> = emptyList(),
    val interests: List<String> = emptyList(),
    @SerialName("photo_paths") val photoPaths: List<String> = emptyList()
)

@Serializable
data class RecordSwipeResultDto(
    @SerialName("is_match") val isMatch: Boolean,
    @SerialName("match_id") val matchId: String? = null,
    @SerialName("likes_remaining") val likesRemaining: Int,
    @SerialName("super_likes_remaining") val superLikesRemaining: Int,
    @SerialName("is_unlimited") val isUnlimited: Boolean
)

@Serializable
data class RecordSwipeParamsDto(
    @SerialName("p_target_id") val targetId: String,
    @SerialName("p_direction") val direction: String
)

@Serializable
data class BlockInsertDto(
    @SerialName("blocker_id") val blockerId: String,
    @SerialName("blocked_id") val blockedId: String
)

@Serializable
data class ReportInsertDto(
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("reported_id") val reportedId: String,
    val reason: String,
    val details: String
)

fun DiscoveryCandidateDto.toDomain(index: Int = 0): DiscoveryCandidate = DiscoveryCandidate(
    id = id,
    displayName = displayName,
    age = age,
    gender = Gender.entries.firstOrNull { it.dbValue == gender } ?: Gender.NON_BINARY,
    campus = VitCampus.entries.firstOrNull { it.name.equals(campus, ignoreCase = true) } ?: VitCampus.BIBWEWADI,
    branch = branch,
    graduationYear = graduationYear,
    residenceType = ResidenceType.entries.firstOrNull { it.dbValue == residenceType },
    bio = bio,
    intent = DatingIntent.entries.firstOrNull { it.dbValue == intent } ?: DatingIntent.FIGURING_OUT,
    prompts = prompts,
    interests = interests,
    photoUrls = photoPaths,
    accentPaletteIndex = index
)
