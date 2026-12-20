package com.example.vit_dating.feature.onboarding

import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.domain.model.AuthSession
import com.example.vit_dating.domain.model.AuthState
import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.ProfilePrompt
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blocksAdvancingFromBasicsWithoutInterestedInSelection() {
        val vm = createViewModel()
        vm.updateName("Aarav")
        vm.updateBirthDay("14")
        vm.updateBirthMonth("08")
        vm.updateBirthYear("2005")
        vm.selectGender(Gender.MAN)

        vm.nextOrFinish()

        assertEquals(0, vm.uiState.value.stepIndex)
        assertNotNull(vm.uiState.value.stepError)
    }

    @Test
    fun createsProfileBeforeUploadingPhotosAndFinalizesOnlyAfterAllUploadsSucceed() = runTest {
        val profileRepo = RecordingProfileRepository()
        var markedComplete = false
        val vm = createViewModel(
            profileRepo = profileRepo,
            onCompleted = { markedComplete = true }
        )
        advanceUntilIdle()

        completeAllSteps(vm)
        vm.nextOrFinish()
        advanceUntilIdle()

        assertTrue(markedComplete)
        assertTrue(vm.uiState.value.isComplete)
        assertEquals(
            listOf("save_profile:false", "upload:0", "upload:1", "save_profile:true"),
            profileRepo.callLog
        )
        assertEquals("user-123", profileRepo.lastSavedProfile?.id)
        assertEquals(setOf(Gender.WOMAN), profileRepo.lastSavedProfile?.preferredGenders)
        assertEquals(VitCampus.KONDHWA, profileRepo.lastSavedProfile?.campus)
    }

    @Test
    fun retryAfterSecondPhotoFailureSkipsAlreadyUploadedFirstPhoto() = runTest {
        val profileRepo = RecordingProfileRepository(failUploadAtSortOrder = 1)
        val vm = createViewModel(profileRepo = profileRepo)
        advanceUntilIdle()

        completeAllSteps(vm)
        vm.nextOrFinish()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isComplete)
        assertNotNull(vm.uiState.value.stepError)
        assertTrue(vm.uiState.value.photos[0].isRemote)
        assertFalse(vm.uiState.value.photos[1].isRemote)

        // Retry after transient network failure: photo 0 must NOT be re-uploaded.
        profileRepo.failUploadAtSortOrder = null
        profileRepo.callLog.clear()
        vm.nextOrFinish()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isComplete)
        assertEquals(
            listOf("save_profile:false", "upload:1", "save_profile:true"),
            profileRepo.callLog
        )
    }

    @Test
    fun preservesInputStateAcrossBackAndForwardNavigation() {
        val vm = createViewModel()
        vm.updateName("Meera")
        vm.updateBirthDay("01")
        vm.updateBirthMonth("05")
        vm.updateBirthYear("2005")
        vm.selectGender(Gender.WOMAN)
        vm.togglePreferredGender(Gender.MAN)
        vm.nextOrFinish()

        assertEquals(1, vm.uiState.value.stepIndex)
        assertTrue(vm.previousStep())
        assertEquals(0, vm.uiState.value.stepIndex)
        assertEquals("Meera", vm.uiState.value.displayName)
        assertEquals(setOf(Gender.MAN), vm.uiState.value.preferredGenders)
    }

    @Test
    fun unauthenticatedSupabaseModeCannotSaveProfile() = runTest {
        val authRepo = FakeAuthRepository(AuthState.Unauthenticated)
        val profileRepo = RecordingProfileRepository()
        val vm = createViewModel(authRepo = authRepo, profileRepo = profileRepo)
        advanceUntilIdle()

        completeAllSteps(vm)
        vm.nextOrFinish()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isComplete)
        assertTrue(profileRepo.callLog.isEmpty())
        assertNotNull(vm.uiState.value.stepError)
    }

    @Test
    fun hydratesAllFieldsAndOrderedRemotePhotosFromIncompleteDraft() = runTest {
        val draft = UserProfile(
            id = "user-123",
            displayName = "Riya",
            birthDateIso = "2004-09-21",
            gender = Gender.WOMAN,
            campus = VitCampus.KONDHWA,
            branch = "Information Technology",
            graduationYear = 2026,
            residenceType = ResidenceType.PG,
            bio = "Chai after lab.",
            intent = DatingIntent.OPEN_TO_SERIOUS,
            prompts = listOf(
                ProfilePrompt("Best spot near campus", "Vohra chai stall"),
                ProfilePrompt("Weekend plan", "Sinhagad sunrise")
            ),
            interests = listOf("coffee", "treks", "music"),
            photos = listOf(
                // Intentionally unsorted to verify sort_order restoration.
                ProfilePhoto(id = "p2", uriOrPath = "user-123/second.jpg", sortOrder = 2, isRemote = true),
                ProfilePhoto(id = "p0", uriOrPath = "user-123/first.jpg", sortOrder = 0, isRemote = true)
            ),
            preferredCampuses = setOf(VitCampus.KONDHWA),
            preferredGenders = setOf(Gender.MAN, Gender.NON_BINARY),
            preferredMinAge = 19,
            preferredMaxAge = 24,
            preferredMinYear = 2025,
            preferredMaxYear = 2028,
            isDiscoverable = false,
            isIncognito = true,
            isOnboardingComplete = false
        )
        val profileRepo = RecordingProfileRepository(initialFetchResult = AppResult.Success(draft))
        val vm = createViewModel(profileRepo = profileRepo)
        advanceUntilIdle()

        val state = vm.uiState.value
        assertFalse(state.isHydrating)
        assertNull(state.hydrationError)
        assertEquals("Riya", state.displayName)
        assertEquals("2004", state.birthYear)
        assertEquals("09", state.birthMonth)
        assertEquals("21", state.birthDay)
        assertEquals(Gender.WOMAN, state.gender)
        assertEquals(setOf(Gender.MAN, Gender.NON_BINARY), state.preferredGenders)
        assertEquals(VitCampus.KONDHWA, state.campus)
        assertEquals("Information Technology", state.branch)
        assertEquals(2026, state.graduationYear)
        assertEquals(ResidenceType.PG, state.residenceType)
        assertEquals("Chai after lab.", state.bio)
        assertEquals(DatingIntent.OPEN_TO_SERIOUS, state.intent)
        assertEquals("Best spot near campus", state.selectedPromptQuestion)
        assertEquals("Vohra chai stall", state.promptAnswer)
        assertEquals(setOf("coffee", "treks", "music"), state.selectedInterests)
        assertEquals(
            listOf("user-123/first.jpg", "user-123/second.jpg"),
            state.photos.map { it.uriOrPath }
        )
        assertEquals(listOf(0, 1), state.photos.map { it.sortOrder })
        assertTrue(state.photos.all { it.isRemote })
    }

    @Test
    fun restoredRemotePhotosAreSkippedAndDraftPreferencesPreservedOnFinish() = runTest {
        val draft = UserProfile(
            id = "user-123",
            displayName = "Riya",
            birthDateIso = "2004-09-21",
            gender = Gender.WOMAN,
            campus = VitCampus.KONDHWA,
            branch = "Computer Engineering",
            graduationYear = 2026,
            residenceType = ResidenceType.HOSTEL,
            bio = "Chai after lab.",
            intent = DatingIntent.OPEN_TO_SERIOUS,
            prompts = listOf(
                ProfilePrompt("Prompt 1", "Answer 1"),
                ProfilePrompt("Prompt 2", "Answer 2")
            ),
            interests = listOf("coffee", "music"),
            photos = listOf(
                ProfilePhoto(id = "p0", uriOrPath = "user-123/existing.jpg", sortOrder = 0, isRemote = true)
            ),
            preferredCampuses = setOf(VitCampus.KONDHWA),
            preferredGenders = setOf(Gender.MAN),
            preferredMinAge = 20,
            preferredMaxAge = 26,
            preferredMinYear = 2025,
            preferredMaxYear = 2029,
            isDiscoverable = false,
            isIncognito = true,
            isOnboardingComplete = false
        )
        val profileRepo = RecordingProfileRepository(initialFetchResult = AppResult.Success(draft))
        val vm = createViewModel(profileRepo = profileRepo)
        advanceUntilIdle()

        // Step 0 -> 4 using restored values, add 1 new local photo at index 1.
        vm.nextOrFinish() // -> 1
        vm.nextOrFinish() // -> 2
        vm.nextOrFinish() // -> 3
        vm.nextOrFinish() // -> 4
        vm.addPhoto("content://picker/new_photo")
        vm.nextOrFinish()
        advanceUntilIdle()

        assertTrue(vm.uiState.value.isComplete)
        // Only slot 1 (new local photo) should be uploaded; slot 0 is already remote.
        assertEquals(
            listOf("save_profile:false", "upload:1", "save_profile:true"),
            profileRepo.callLog
        )
        val saved = profileRepo.lastSavedProfile!!
        assertEquals(setOf(VitCampus.KONDHWA), saved.preferredCampuses)
        assertEquals(20, saved.preferredMinAge)
        assertEquals(26, saved.preferredMaxAge)
        assertEquals(2025, saved.preferredMinYear)
        assertEquals(2029, saved.preferredMaxYear)
        assertFalse(saved.isDiscoverable)
        assertTrue(saved.isIncognito)
        assertEquals(2, saved.prompts.size)
        assertEquals("Answer 2", saved.prompts[1].answer)
    }

    @Test
    fun rejectsDraftBelongingToDifferentUserId() = runTest {
        val foreignProfile = UserProfile(
            id = "other-user-999",
            displayName = "Foreign User",
            birthDateIso = "2004-01-01",
            gender = Gender.MAN,
            campus = VitCampus.BIBWEWADI,
            branch = "Mechanical Engineering",
            graduationYear = 2027,
            isOnboardingComplete = false
        )
        val profileRepo = RecordingProfileRepository(initialFetchResult = AppResult.Success(foreignProfile))
        val vm = createViewModel(profileRepo = profileRepo)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isHydrating)
        assertNotNull(vm.uiState.value.hydrationError)
        assertEquals("", vm.uiState.value.displayName)
    }

    @Test
    fun networkFailureDuringDraftRestorationPreservesStateAndAllowsRetry() = runTest {
        val draft = UserProfile(
            id = "user-123",
            displayName = "Kabir",
            birthDateIso = "2005-03-10",
            gender = Gender.MAN,
            campus = VitCampus.BIBWEWADI,
            branch = "Computer Engineering",
            graduationYear = 2027,
            preferredGenders = setOf(Gender.WOMAN),
            interests = listOf("coffee", "f1"),
            isOnboardingComplete = false
        )
        val profileRepo = RecordingProfileRepository(
            initialFetchResult = AppResult.Failure(UiError.Network("Offline"))
        )
        val vm = createViewModel(profileRepo = profileRepo)
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isHydrating)
        assertEquals("Offline", vm.uiState.value.hydrationError)
        assertEquals("", vm.uiState.value.displayName)

        // Retry succeeds and restores draft.
        profileRepo.initialFetchResult = AppResult.Success(draft)
        vm.retryDraftLoad()
        advanceUntilIdle()

        assertNull(vm.uiState.value.hydrationError)
        assertEquals("Kabir", vm.uiState.value.displayName)
        assertEquals("2005", vm.uiState.value.birthYear)

        // A later network failure must not overwrite already-edited values.
        vm.updateBio("Edited locally")
        profileRepo.initialFetchResult = AppResult.Failure(UiError.Network("Offline again"))
        vm.retryDraftLoad()
        advanceUntilIdle()

        assertEquals("Edited locally", vm.uiState.value.bio)
        assertEquals("Offline again", vm.uiState.value.hydrationError)
    }

    private fun completeAllSteps(vm: OnboardingViewModel) {
        vm.updateName("Aarav")
        vm.updateBirthDay("14")
        vm.updateBirthMonth("08")
        vm.updateBirthYear("2005")
        vm.selectGender(Gender.MAN)
        vm.togglePreferredGender(Gender.WOMAN)
        vm.nextOrFinish() // -> 1

        vm.selectCampus(VitCampus.KONDHWA)
        vm.selectBranch("Computer Engineering")
        vm.selectGraduationYear(2027)
        vm.nextOrFinish() // -> 2

        vm.updateBio("Coffee and treks.")
        vm.nextOrFinish() // -> 3

        vm.toggleInterest("coffee")
        vm.toggleInterest("f1")
        vm.nextOrFinish() // -> 4

        vm.addPhoto("content://photo/1")
        vm.addPhoto("content://photo/2")
    }

    private fun createViewModel(
        authRepo: AuthRepository = FakeAuthRepository(
            AuthState.Authenticated(AuthSession("user-123", "aarav@vit.edu"))
        ),
        profileRepo: ProfileRepository = RecordingProfileRepository(),
        onCompleted: suspend () -> Unit = {}
    ): OnboardingViewModel = OnboardingViewModel(
        authRepository = authRepo,
        profileRepository = profileRepo,
        onOnboardingCompleted = onCompleted,
        dataSourceMode = DataSourceMode.SUPABASE
    )

    private class FakeAuthRepository(initial: AuthState) : AuthRepository {
        override val authState: StateFlow<AuthState> = MutableStateFlow(initial)
        override suspend fun sendVitEmailOtp(email: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun verifyEmailOtp(email: String, code: String): AppResult<Unit> = AppResult.Success(Unit)
        override suspend fun handleAuthDeepLink(uriString: String): AppResult<Boolean> = AppResult.Success(false)
        override suspend fun signOut(): AppResult<Unit> = AppResult.Success(Unit)
    }

    private class RecordingProfileRepository(
        var initialFetchResult: AppResult<UserProfile?> = AppResult.Success(null),
        var failUploadAtSortOrder: Int? = null
    ) : ProfileRepository {
        val callLog = mutableListOf<String>()
        var lastSavedProfile: UserProfile? = null
        override val currentProfile: Flow<UserProfile?> = MutableStateFlow(null)

        override suspend fun fetchMyProfile(userId: String): AppResult<UserProfile?> = initialFetchResult

        override suspend fun saveProfile(profile: UserProfile): AppResult<UserProfile> {
            callLog += "save_profile:${profile.isOnboardingComplete}"
            lastSavedProfile = profile
            return AppResult.Success(profile)
        }

        override suspend fun uploadProfilePhoto(
            userId: String,
            localUriString: String,
            sortOrder: Int
        ): AppResult<ProfilePhoto> {
            callLog += "upload:$sortOrder"
            if (failUploadAtSortOrder == sortOrder) {
                return AppResult.Failure(UiError.Network("Upload failed"))
            }
            return AppResult.Success(
                ProfilePhoto(
                    id = "$userId/photo_$sortOrder.jpg",
                    uriOrPath = "$userId/photo_$sortOrder.jpg",
                    sortOrder = sortOrder,
                    isRemote = true
                )
            )
        }
    }
}
