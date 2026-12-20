package com.example.vit_dating.data.dto

import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.ProfilePrompt
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.model.VitCampus
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("birth_date") val birthDate: String,
    val gender: String,
    val campus: String,
    val branch: String,
    @SerialName("graduation_year") val graduationYear: Int,
    @SerialName("residence_type") val residenceType: String? = null,
    val bio: String = "",
    val intent: String = "figuring_out",
    val prompts: List<ProfilePrompt> = emptyList(),
    val interests: List<String> = emptyList(),
    @SerialName("is_onboarding_complete") val isOnboardingComplete: Boolean = false,
    @SerialName("is_discoverable") val isDiscoverable: Boolean = true,
    @SerialName("is_incognito") val isIncognito: Boolean = false,
    @SerialName("preferred_campuses") val preferredCampuses: List<String> = listOf("bibwewadi", "kondhwa"),
    @SerialName("preferred_genders") val preferredGenders: List<String> = listOf("woman", "man", "non_binary"),
    @SerialName("preferred_min_age") val preferredMinAge: Int = 18,
    @SerialName("preferred_max_age") val preferredMaxAge: Int = 25,
    @SerialName("preferred_min_year") val preferredMinYear: Int = 2025,
    @SerialName("preferred_max_year") val preferredMaxYear: Int = 2032
)

@Serializable
data class ProfilePhotoDto(
    val id: String? = null,
    @SerialName("user_id") val userId: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("sort_order") val sortOrder: Int
)

fun UserProfile.toDto(): ProfileDto = ProfileDto(
    id = id,
    displayName = displayName,
    birthDate = birthDateIso,
    gender = gender.dbValue,
    campus = campus.name.lowercase(),
    branch = branch,
    graduationYear = graduationYear,
    residenceType = residenceType?.dbValue,
    bio = bio,
    intent = intent.dbValue,
    prompts = prompts,
    interests = interests,
    isOnboardingComplete = isOnboardingComplete,
    isDiscoverable = isDiscoverable,
    isIncognito = isIncognito,
    preferredCampuses = preferredCampuses.map { it.name.lowercase() },
    preferredGenders = preferredGenders.map { it.dbValue },
    preferredMinAge = preferredMinAge,
    preferredMaxAge = preferredMaxAge,
    preferredMinYear = preferredMinYear,
    preferredMaxYear = preferredMaxYear
)

fun ProfileDto.toDomain(photos: List<ProfilePhoto> = emptyList()): UserProfile = UserProfile(
    id = id,
    displayName = displayName,
    birthDateIso = birthDate,
    gender = Gender.entries.firstOrNull { it.dbValue == gender } ?: Gender.NON_BINARY,
    campus = VitCampus.entries.firstOrNull { it.name.equals(campus, ignoreCase = true) } ?: VitCampus.BIBWEWADI,
    branch = branch,
    graduationYear = graduationYear,
    residenceType = ResidenceType.entries.firstOrNull { it.dbValue == residenceType },
    bio = bio,
    intent = DatingIntent.entries.firstOrNull { it.dbValue == intent } ?: DatingIntent.FIGURING_OUT,
    prompts = prompts,
    interests = interests,
    photos = photos,
    isOnboardingComplete = isOnboardingComplete,
    isDiscoverable = isDiscoverable,
    isIncognito = isIncognito,
    preferredCampuses = preferredCampuses.mapNotNull { raw ->
        VitCampus.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
    }.toSet().ifEmpty { VitCampus.entries.toSet() },
    preferredGenders = preferredGenders.mapNotNull { raw ->
        Gender.entries.firstOrNull { it.dbValue == raw }
    }.toSet().ifEmpty { Gender.entries.toSet() },
    preferredMinAge = preferredMinAge,
    preferredMaxAge = preferredMaxAge,
    preferredMinYear = preferredMinYear,
    preferredMaxYear = preferredMaxYear
)
