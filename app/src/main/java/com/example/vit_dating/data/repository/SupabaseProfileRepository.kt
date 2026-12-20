package com.example.vit_dating.data.repository

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.media.PhotoProcessor
import com.example.vit_dating.core.security.SafeLogger
import com.example.vit_dating.data.dto.ProfileDto
import com.example.vit_dating.data.dto.ProfilePhotoDto
import com.example.vit_dating.data.dto.toDomain
import com.example.vit_dating.data.dto.toDto
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.repository.ProfileRepository
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class SupabaseProfileRepository(
    private val client: SupabaseClient,
    private val photoProcessor: PhotoProcessor
) : ProfileRepository {

    private val _currentProfile = MutableStateFlow<UserProfile?>(null)
    override val currentProfile: Flow<UserProfile?> = _currentProfile.asStateFlow()

    override suspend fun fetchMyProfile(userId: String): AppResult<UserProfile?> = runCatching {
        val authedUserId = client.auth.currentUserOrNull()?.id
            ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
        if (authedUserId != userId) {
            return@runCatching AppResult.Failure(UiError.Forbidden("Cannot access another user's profile."))
        }

        val dto = client.postgrest["profiles"]
            .select {
                filter { eq("id", authedUserId) }
            }
            .decodeSingleOrNull<ProfileDto>()

        if (dto == null) {
            _currentProfile.value = null
            return@runCatching AppResult.Success(null)
        }

        val photos = client.postgrest["profile_photos"]
            .select {
                filter { eq("user_id", authedUserId) }
            }
            .decodeList<ProfilePhotoDto>()
            .sortedBy { it.sortOrder }
            .map {
                ProfilePhoto(
                    id = it.id ?: it.storagePath,
                    uriOrPath = it.storagePath,
                    sortOrder = it.sortOrder,
                    isRemote = true
                )
            }

        val profile = dto.toDomain(photos)
        _currentProfile.value = profile
        AppResult.Success(profile)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "fetchMyProfile failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Network("Could not load your profile. Check your connection."))
    }

    override suspend fun saveProfile(profile: UserProfile): AppResult<UserProfile> = runCatching {
        val authedUserId = client.auth.currentUserOrNull()?.id
            ?: return@runCatching AppResult.Failure(UiError.Unauthorized())
        if (authedUserId != profile.id) {
            return@runCatching AppResult.Failure(UiError.Forbidden("Cannot modify another user's profile."))
        }

        client.postgrest["profiles"].upsert(profile.toDto()) {
            onConflict = "id"
        }
        _currentProfile.value = profile
        AppResult.Success(profile)
    }.getOrElse { error ->
        SafeLogger.w(TAG, "saveProfile failed: ${error::class.simpleName}")
        AppResult.Failure(UiError.Server("Could not save profile changes."))
    }

    override suspend fun uploadProfilePhoto(
        userId: String,
        localUriString: String,
        sortOrder: Int
    ): AppResult<ProfilePhoto> {
        val authedUserId = client.auth.currentUserOrNull()?.id
            ?: return AppResult.Failure(UiError.Unauthorized())
        if (authedUserId != userId) {
            return AppResult.Failure(UiError.Forbidden("Cannot upload photos for another user."))
        }

        val bytes = when (val processed = photoProcessor.processForUpload(localUriString)) {
            is AppResult.Success -> processed.data
            is AppResult.Failure -> return processed
        }

        val path = "$authedUserId/${UUID.randomUUID()}.jpg"
        return runCatching {
            client.storage.from(BUCKET_NAME).upload(path, bytes) {
                contentType = ContentType.Image.JPEG
                upsert = false
            }
            client.postgrest["profile_photos"].upsert(
                ProfilePhotoDto(
                    userId = authedUserId,
                    storagePath = path,
                    sortOrder = sortOrder
                )
            ) {
                onConflict = "user_id,sort_order"
            }
            AppResult.Success(
                ProfilePhoto(
                    id = path,
                    uriOrPath = path,
                    sortOrder = sortOrder,
                    isRemote = true
                )
            )
        }.getOrElse { error ->
            SafeLogger.w(TAG, "uploadProfilePhoto failed: ${error::class.simpleName}")
            AppResult.Failure(UiError.Server("Photo upload failed. Please try again."))
        }
    }

    private companion object {
        const val TAG = "SupabaseProfileRepo"
        const val BUCKET_NAME = "profile-photos"
    }
}
