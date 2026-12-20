package com.example.vit_dating.domain.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    val currentProfile: Flow<UserProfile?>

    suspend fun fetchMyProfile(userId: String): AppResult<UserProfile?>

    suspend fun saveProfile(profile: UserProfile): AppResult<UserProfile>

    suspend fun uploadProfilePhoto(
        userId: String,
        localUriString: String,
        sortOrder: Int
    ): AppResult<ProfilePhoto>
}
