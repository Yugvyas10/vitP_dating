package com.example.vit_dating.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.data.local.PreferencesDataStore
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.ProfilePrompt
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.model.VitPuneCatalog
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.repository.ProfileRepository
import com.example.vit_dating.domain.validation.ProfileInputValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class OnboardingUiState(
    val stepIndex: Int = 0, // 0..4
    val totalSteps: Int = 5,
    val displayName: String = "",
    val birthDay: String = "",
    val birthMonth: String = "",
    val birthYear: String = "",
    val gender: Gender? = null,
    val preferredGenders: Set<Gender> = emptySet(),
    val intent: DatingIntent = DatingIntent.FIGURING_OUT,
    val campus: VitCampus = VitCampus.BIBWEWADI,
    val branch: String = VitPuneCatalog.branches.first(),
    val graduationYear: Int = 2027,
    val residenceType: ResidenceType? = ResidenceType.HOSTEL,
    val bio: String = "",
    val selectedPromptQuestion: String = VitPuneCatalog.promptQuestions.first(),
    val promptAnswer: String = "",
    val selectedInterests: Set<String> = emptySet(),
    val photos: List<ProfilePhoto> = emptyList(),
    val stepError: String? = null,
    val isHydrating: Boolean = false,
    val hydrationError: String? = null,
    val isSaving: Boolean = false,
    val isComplete: Boolean = false
)

class OnboardingViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository,
    private val onOnboardingCompleted: suspend () -> Unit,
    private val dataSourceMode: DataSourceMode
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private var hydratedUserId: String? = null
    private var existingDraft: UserProfile? = null
    private var userEditedFields = false

    init {
        viewModelScope.launch {
            authRepository.authState.collect { authState ->
                val authenticated = authState as? AuthState.Authenticated ?: return@collect
                val userId = authenticated.session.userId
                if (hydratedUserId != userId) {
                    loadDraft(userId = userId, force = false)
                }
            }
        }
    }

    fun retryDraftLoad() {
        val userId = (authRepository.authState.value as? AuthState.Authenticated)?.session?.userId ?: return
        loadDraft(userId = userId, force = true)
    }

    private fun loadDraft(userId: String, force: Boolean) {
        if (!force && hydratedUserId == userId) return
        if (_uiState.value.isHydrating) return

        viewModelScope.launch {
            _uiState.update { it.copy(isHydrating = true, hydrationError = null) }

            val activeUserId = (authRepository.authState.value as? AuthState.Authenticated)?.session?.userId
            if (activeUserId == null || activeUserId != userId) {
                _uiState.update {
                    it.copy(
                        isHydrating = false,
                        hydrationError = "Please sign in again to load your profile draft."
                    )
                }
                return@launch
            }

            when (val result = profileRepository.fetchMyProfile(activeUserId)) {
                is AppResult.Success -> {
                    val fetched = result.data
                    if (fetched != null && fetched.id != activeUserId) {
                        _uiState.update {
                            it.copy(
                                isHydrating = false,
                                hydrationError = "Could not verify profile ownership. Please sign in again."
                            )
                        }
                        return@launch
                    }

                    hydratedUserId = activeUserId

                    if (fetched == null) {
                        existingDraft = null
                        _uiState.update { it.copy(isHydrating = false, hydrationError = null) }
                        return@launch
                    }

                    if (fetched.isOnboardingComplete) {
                        existingDraft = fetched
                        onOnboardingCompleted()
                        _uiState.update {
                            it.copy(isHydrating = false, hydrationError = null, isComplete = true)
                        }
                        return@launch
                    }

                    existingDraft = fetched
                    if (!userEditedFields) {
                        applyDraftToState(fetched)
                    } else {
                        _uiState.update { it.copy(isHydrating = false, hydrationError = null) }
                    }
                }
                is AppResult.Failure -> {
                    // Preserve any current onboarding values and expose a retry path.
                    _uiState.update {
                        it.copy(
                            isHydrating = false,
                            hydrationError = result.error.message
                        )
                    }
                }
            }
        }
    }

    private fun applyDraftToState(draft: UserProfile) {
        val (yearPart, monthPart, dayPart) = parseIsoBirthDate(draft.birthDateIso)
        val firstPrompt = draft.prompts.firstOrNull()
        val orderedRemotePhotos = draft.photos
            .sortedBy { it.sortOrder }
            .mapIndexed { index, photo ->
                photo.copy(
                    sortOrder = index,
                    isRemote = true
                )
            }

        _uiState.update { current ->
            current.copy(
                displayName = draft.displayName,
                birthDay = dayPart,
                birthMonth = monthPart,
                birthYear = yearPart,
                gender = draft.gender,
                preferredGenders = draft.preferredGenders,
                intent = draft.intent,
                campus = draft.campus,
                branch = draft.branch,
                graduationYear = draft.graduationYear,
                residenceType = draft.residenceType,
                bio = draft.bio,
                selectedPromptQuestion = firstPrompt?.question ?: current.selectedPromptQuestion,
                promptAnswer = firstPrompt?.answer.orEmpty(),
                selectedInterests = draft.interests.toSet(),
                photos = orderedRemotePhotos,
                isHydrating = false,
                hydrationError = null,
                stepError = null
            )
        }
    }

    private fun markEdited() {
        userEditedFields = true
    }

    fun updateName(value: String) {
        markEdited()
        _uiState.update { it.copy(displayName = value, stepError = null) }
    }

    fun updateBirthDay(value: String) {
        markEdited()
        _uiState.update { it.copy(birthDay = value.filter(Char::isDigit).take(2), stepError = null) }
    }

    fun updateBirthMonth(value: String) {
        markEdited()
        _uiState.update { it.copy(birthMonth = value.filter(Char::isDigit).take(2), stepError = null) }
    }

    fun updateBirthYear(value: String) {
        markEdited()
        _uiState.update { it.copy(birthYear = value.filter(Char::isDigit).take(4), stepError = null) }
    }

    fun selectGender(gender: Gender) {
        markEdited()
        _uiState.update { it.copy(gender = gender, stepError = null) }
    }

    fun togglePreferredGender(gender: Gender) {
        markEdited()
        _uiState.update { current ->
            val updated = current.preferredGenders.toMutableSet()
            if (gender in updated) updated.remove(gender) else updated.add(gender)
            current.copy(preferredGenders = updated, stepError = null)
        }
    }

    fun selectIntent(intent: DatingIntent) {
        markEdited()
        _uiState.update { it.copy(intent = intent, stepError = null) }
    }

    fun selectCampus(campus: VitCampus) {
        markEdited()
        _uiState.update { it.copy(campus = campus, stepError = null) }
    }

    fun selectBranch(branch: String) {
        markEdited()
        _uiState.update { it.copy(branch = branch, stepError = null) }
    }

    fun selectGraduationYear(year: Int) {
        markEdited()
        _uiState.update { it.copy(graduationYear = year, stepError = null) }
    }

    fun selectResidence(type: ResidenceType) {
        markEdited()
        _uiState.update { it.copy(residenceType = type, stepError = null) }
    }

    fun updateBio(value: String) {
        markEdited()
        _uiState.update { it.copy(bio = value.take(ProfileInputValidator.MAX_BIO_LENGTH), stepError = null) }
    }

    fun selectPromptQuestion(q: String) {
        markEdited()
        _uiState.update { it.copy(selectedPromptQuestion = q, stepError = null) }
    }

    fun updatePromptAnswer(value: String) {
        markEdited()
        _uiState.update {
            it.copy(promptAnswer = value.take(ProfileInputValidator.MAX_PROMPT_ANSWER_LENGTH), stepError = null)
        }
    }

    fun toggleInterest(slug: String) {
        markEdited()
        _uiState.update { current ->
            val updated = current.selectedInterests.toMutableSet()
            if (slug in updated) {
                updated.remove(slug)
            } else if (updated.size < ProfileInputValidator.MAX_INTERESTS) {
                updated.add(slug)
            } else {
                return@update current.copy(stepError = "Pick up to ${ProfileInputValidator.MAX_INTERESTS} interests.")
            }
            current.copy(selectedInterests = updated, stepError = null)
        }
    }

    fun addPhoto(uriString: String) {
        markEdited()
        _uiState.update { current ->
            if (current.photos.size >= ProfileInputValidator.MAX_PHOTOS) {
                return@update current.copy(stepError = "You can add up to ${ProfileInputValidator.MAX_PHOTOS} photos.")
            }
            val next = ProfilePhoto(
                id = UUID.randomUUID().toString(),
                uriOrPath = uriString,
                sortOrder = current.photos.size,
                isRemote = false
            )
            current.copy(photos = current.photos + next, stepError = null)
        }
    }

    fun addPreviewPlaceholderPhoto() {
        if (dataSourceMode != DataSourceMode.LOCAL_PREVIEW) return
        val index = _uiState.value.photos.size + 1
        addPhoto("preview://sample_photo_$index")
    }

    fun removePhoto(photoId: String) {
        markEdited()
        _uiState.update { current ->
            val reindexed = current.photos
                .filterNot { it.id == photoId }
                .mapIndexed { index, photo -> photo.copy(sortOrder = index) }
            current.copy(photos = reindexed, stepError = null)
        }
    }

    fun previousStep(): Boolean {
        val current = _uiState.value.stepIndex
        if (current == 0) return false
        _uiState.update { it.copy(stepIndex = current - 1, stepError = null) }
        return true
    }

    fun nextOrFinish() {
        val state = _uiState.value
        if (state.isSaving || state.isHydrating) return

        val error = validateStep(state)
        if (error != null) {
            _uiState.update { it.copy(stepError = error) }
            return
        }

        if (state.stepIndex < state.totalSteps - 1) {
            _uiState.update { it.copy(stepIndex = state.stepIndex + 1, stepError = null) }
        } else {
            saveProfile()
        }
    }

    fun consumeCompletion() {
        _uiState.update { it.copy(isComplete = false) }
    }

    private fun validateStep(state: OnboardingUiState): String? = when (state.stepIndex) {
        0 -> {
            val nameResult = ProfileInputValidator.validateDisplayName(state.displayName)
            if (nameResult is AppResult.Failure) return nameResult.error.message
            val day = state.birthDay.toIntOrNull()
            val month = state.birthMonth.toIntOrNull()
            val year = state.birthYear.toIntOrNull()
            if (day == null || month == null || year == null) {
                return "Enter your full date of birth (DD / MM / YYYY)."
            }
            val dobResult = ProfileInputValidator.validateBirthDate(day, month, year)
            if (dobResult is AppResult.Failure) return dobResult.error.message
            if (state.gender == null) return "Select how you identify."
            val prefResult = ProfileInputValidator.validatePreferredGenders(state.preferredGenders)
            if (prefResult is AppResult.Failure) return prefResult.error.message
            null
        }
        1 -> {
            val branchResult = ProfileInputValidator.validateBranch(state.branch)
            if (branchResult is AppResult.Failure) return branchResult.error.message
            val yearResult = ProfileInputValidator.validateGraduationYear(state.graduationYear)
            if (yearResult is AppResult.Failure) yearResult.error.message else null
        }
        2 -> {
            val bioResult = ProfileInputValidator.validateBio(state.bio)
            if (bioResult is AppResult.Failure) bioResult.error.message else null
        }
        3 -> {
            val interestsResult = ProfileInputValidator.validateInterests(state.selectedInterests)
            if (interestsResult is AppResult.Failure) interestsResult.error.message else null
        }
        4 -> {
            val photoResult = ProfileInputValidator.validatePhotoCount(state.photos.size)
            if (photoResult is AppResult.Failure) photoResult.error.message else null
        }
        else -> null
    }

    private fun saveProfile() {
        val state = _uiState.value
        val validName = (ProfileInputValidator.validateDisplayName(state.displayName) as? AppResult.Success)?.data ?: return
        val validDob = (ProfileInputValidator.validateBirthDate(
            state.birthDay.toIntOrNull() ?: 0,
            state.birthMonth.toIntOrNull() ?: 0,
            state.birthYear.toIntOrNull() ?: 0
        ) as? AppResult.Success)?.data ?: return
        val gender = state.gender ?: return
        val preferredGenders = (ProfileInputValidator.validatePreferredGenders(state.preferredGenders) as? AppResult.Success)?.data ?: return
        val validBranch = (ProfileInputValidator.validateBranch(state.branch) as? AppResult.Success)?.data ?: return

        val userId = (authRepository.authState.value as? AuthState.Authenticated)?.session?.userId
            ?: if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) "preview-user-local" else {
                _uiState.update { it.copy(stepError = "Please sign in again to save your profile.") }
                return
            }

        val existing = existingDraft?.takeIf { it.id == userId }
        val additionalPrompts = existing?.prompts?.drop(1).orEmpty()
        val prompts = if (state.promptAnswer.isNotBlank()) {
            listOf(ProfilePrompt(state.selectedPromptQuestion, state.promptAnswer.trim())) + additionalPrompts
        } else {
            additionalPrompts
        }

        val baseProfile = UserProfile(
            id = userId,
            displayName = validName,
            birthDateIso = validDob,
            gender = gender,
            campus = state.campus,
            branch = validBranch,
            graduationYear = state.graduationYear,
            residenceType = state.residenceType,
            bio = state.bio.trim(),
            intent = state.intent,
            prompts = prompts,
            interests = state.selectedInterests.toList(),
            isDiscoverable = existing?.isDiscoverable ?: true,
            isIncognito = existing?.isIncognito ?: false,
            preferredCampuses = existing?.preferredCampuses ?: VitCampus.entries.toSet(),
            preferredGenders = preferredGenders,
            preferredMinAge = existing?.preferredMinAge ?: 18,
            preferredMaxAge = existing?.preferredMaxAge ?: 25,
            preferredMinYear = existing?.preferredMinYear ?: 2025,
            preferredMaxYear = existing?.preferredMaxYear ?: 2032,
            isOnboardingComplete = false
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, stepError = null) }

            // 1. Create/update profile row BEFORE photo uploads so profile_photos FK (user_id -> profiles.id) succeeds.
            when (val draftResult = profileRepository.saveProfile(baseProfile)) {
                is AppResult.Success -> existingDraft = draftResult.data
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSaving = false, stepError = draftResult.error.message)
                    }
                    return@launch
                }
            }

            // 2. Upload only photos that have not already been uploaded (prevents duplicates on retry).
            val finalPhotos = state.photos.toMutableList()
            for (index in finalPhotos.indices) {
                val photo = finalPhotos[index]
                if (photo.isRemote) {
                    finalPhotos[index] = photo.copy(sortOrder = index)
                    continue
                }
                val uploadResult = profileRepository.uploadProfilePhoto(
                    userId = userId,
                    localUriString = photo.uriOrPath,
                    sortOrder = index
                )
                when (uploadResult) {
                    is AppResult.Success -> {
                        finalPhotos[index] = uploadResult.data
                        // Persist uploaded progress in state so retry skips already-uploaded slots.
                        _uiState.update { it.copy(photos = finalPhotos.toList()) }
                    }
                    is AppResult.Failure -> {
                        _uiState.update {
                            it.copy(isSaving = false, stepError = uploadResult.error.message)
                        }
                        return@launch
                    }
                }
            }

            // 3. Mark onboarding complete only after all required photos succeeded.
            val completedProfile = baseProfile.copy(
                photos = finalPhotos.toList(),
                isOnboardingComplete = true
            )
            when (val finalizeResult = profileRepository.saveProfile(completedProfile)) {
                is AppResult.Success -> {
                    existingDraft = finalizeResult.data
                    onOnboardingCompleted()
                    _uiState.update { it.copy(isSaving = false, isComplete = true) }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(isSaving = false, stepError = finalizeResult.error.message)
                    }
                }
            }
        }
    }

    private fun parseIsoBirthDate(iso: String): Triple<String, String, String> {
        val parts = iso.trim().split("-")
        if (parts.size != 3) return Triple("", "", "")
        val year = parts[0].filter(Char::isDigit).take(4)
        val month = parts[1].filter(Char::isDigit).take(2)
        val day = parts[2].filter(Char::isDigit).take(2)
        return Triple(year, month, day)
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            profileRepository: ProfileRepository,
            preferencesDataStore: PreferencesDataStore,
            dataSourceMode: DataSourceMode
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                OnboardingViewModel(
                    authRepository = authRepository,
                    profileRepository = profileRepository,
                    onOnboardingCompleted = { preferencesDataStore.setOnboardingComplete(true) },
                    dataSourceMode = dataSourceMode
                ) as T
        }
    }
}
