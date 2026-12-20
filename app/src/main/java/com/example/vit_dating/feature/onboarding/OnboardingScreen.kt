package com.example.vit_dating.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.BrandOutlinedButton
import com.example.vit_dating.core.designsystem.components.EditorialTextField
import com.example.vit_dating.core.designsystem.components.ErrorBanner
import com.example.vit_dating.core.designsystem.components.LocalPreviewBanner
import com.example.vit_dating.core.designsystem.components.PillChip
import com.example.vit_dating.core.designsystem.components.ResolvedProfilePhoto
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.ProfilePhoto
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.model.VitPuneCatalog
import com.example.vit_dating.domain.validation.ProfileInputValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    dataSourceMode: DataSourceMode,
    viewModel: OnboardingViewModel,
    onExit: () -> Unit,
    onFinished: () -> Unit
) {
    LaunchedEffect(state.isComplete) {
        if (state.isComplete) {
            viewModel.consumeCompletion()
            onFinished()
        }
    }

    BackHandler(enabled = state.stepIndex > 0) {
        viewModel.previousStep()
    }

    val progress by animateFloatAsState(
        targetValue = (state.stepIndex + 1).toFloat() / state.totalSteps.toFloat(),
        animationSpec = tween(260),
        label = "onboardingProgress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (!viewModel.previousStep()) onExit()
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
            Spacer(modifier = Modifier.width(Spacing.sm))
            Text(
                text = "${state.stepIndex + 1}/${state.totalSteps}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = Spacing.sm)
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)
        ) {
            if (state.isHydrating) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            if (state.hydrationError != null) {
                ErrorBanner(message = state.hydrationError)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = viewModel::retryDraftLoad) {
                        Text("Retry")
                    }
                }
                Spacer(modifier = Modifier.height(Spacing.sm))
            }

            if (state.stepError != null) {
                ErrorBanner(message = state.stepError)
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            AnimatedContent(
                targetState = state.stepIndex,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "onboardingStep"
            ) { step ->
                when (step) {
                    0 -> BasicsStep(state, viewModel)
                    1 -> AcademicsStep(state, viewModel)
                    2 -> AboutStep(state, viewModel)
                    3 -> InterestsStep(state, viewModel)
                    else -> PhotosStep(state, dataSourceMode, viewModel)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)
        ) {
            BrandButton(
                text = if (state.stepIndex == state.totalSteps - 1) "Finish Profile" else "Continue",
                onClick = viewModel::nextOrFinish,
                enabled = !state.isHydrating,
                isLoading = state.isSaving
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BasicsStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        StepHeading(
            title = "Start with the basics.",
            subtitle = "Your first name and age appear on your profile. Must be 18+."
        )

        EditorialTextField(
            value = state.displayName,
            onValueChange = viewModel::updateName,
            label = "First name",
            placeholder = "e.g., Aarav",
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            )
        )

        Column {
            Text(
                text = "Date of birth",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                EditorialTextField(
                    value = state.birthDay,
                    onValueChange = viewModel::updateBirthDay,
                    label = "DD",
                    placeholder = "14",
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                )
                EditorialTextField(
                    value = state.birthMonth,
                    onValueChange = viewModel::updateBirthMonth,
                    label = "MM",
                    placeholder = "08",
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
                )
                EditorialTextField(
                    value = state.birthYear,
                    onValueChange = viewModel::updateBirthYear,
                    label = "YYYY",
                    placeholder = "2005",
                    modifier = Modifier.weight(1.4f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = "I identify as",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Gender.entries.forEach { gender ->
                    PillChip(
                        label = gender.displayName,
                        selected = state.gender == gender,
                        onClick = { viewModel.selectGender(gender) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = "Interested in",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                Gender.entries.forEach { gender ->
                    PillChip(
                        label = gender.displayName,
                        selected = gender in state.preferredGenders,
                        onClick = { viewModel.togglePreferredGender(gender) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text(
                text = "Looking for",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                DatingIntent.entries.forEach { intent ->
                    PillChip(
                        label = intent.displayName,
                        selected = state.intent == intent,
                        onClick = { viewModel.selectIntent(intent) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AcademicsStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        StepHeading(
            title = "Your VIT Pune life.",
            subtitle = "Help students at Bibwewadi and Kondhwa find common ground."
        )

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Campus", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                VitCampus.entries.forEach { campus ->
                    PillChip(
                        label = "${campus.displayName} • ${campus.area}",
                        selected = state.campus == campus,
                        onClick = { viewModel.selectCampus(campus) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Graduation year", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                VitPuneCatalog.graduationYears.forEach { year ->
                    PillChip(
                        label = year.toString(),
                        selected = state.graduationYear == year,
                        onClick = { viewModel.selectGraduationYear(year) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Residence", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                ResidenceType.entries.forEach { residence ->
                    PillChip(
                        label = residence.displayName,
                        selected = state.residenceType == residence,
                        onClick = { viewModel.selectResidence(residence) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Branch", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                VitPuneCatalog.branches.forEach { branch ->
                    PillChip(
                        label = branch,
                        selected = state.branch == branch,
                        onClick = { viewModel.selectBranch(branch) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        StepHeading(
            title = "Give people a conversation starter.",
            subtitle = "Keep it short, genuine, and easy to reply to."
        )

        EditorialTextField(
            value = state.bio,
            onValueChange = viewModel::updateBio,
            label = "Short bio",
            placeholder = "Coffee person, weekend trekker, always down for badminton.",
            helperText = "${state.bio.length} / ${ProfileInputValidator.MAX_BIO_LENGTH}",
            singleLine = false,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            Text("Campus prompt (optional)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs)
            ) {
                VitPuneCatalog.promptQuestions.forEach { question ->
                    PillChip(
                        label = question,
                        selected = state.selectedPromptQuestion == question,
                        onClick = { viewModel.selectPromptQuestion(question) }
                    )
                }
            }
        }

        EditorialTextField(
            value = state.promptAnswer,
            onValueChange = viewModel::updatePromptAnswer,
            label = state.selectedPromptQuestion,
            placeholder = "Write your answer...",
            helperText = "${state.promptAnswer.length} / ${ProfileInputValidator.MAX_PROMPT_ANSWER_LENGTH}",
            singleLine = false,
            maxLines = 3,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InterestsStep(state: OnboardingUiState, viewModel: OnboardingViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        StepHeading(
            title = "What are you into?",
            subtitle = "Select ${ProfileInputValidator.MIN_INTERESTS} to ${ProfileInputValidator.MAX_INTERESTS} interests (${state.selectedInterests.size} selected)."
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs)
        ) {
            VitPuneCatalog.interests.forEach { interest ->
                PillChip(
                    label = interest.label,
                    selected = interest.slug in state.selectedInterests,
                    onClick = { viewModel.toggleInterest(interest.slug) }
                )
            }
        }
    }
}

@Composable
private fun PhotosStep(
    state: OnboardingUiState,
    dataSourceMode: DataSourceMode,
    viewModel: OnboardingViewModel
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.addPhoto(uri.toString())
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(Spacing.lg)) {
        StepHeading(
            title = "Add your best photos.",
            subtitle = "At least ${ProfileInputValidator.MIN_PHOTOS} photos required. Location metadata is stripped automatically before upload."
        )

        if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
            LocalPreviewBanner(
                message = "Debug preview — pick real photos or use sample slots below"
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            for (rowIndex in 0 until 2) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
                ) {
                    for (colIndex in 0 until 3) {
                        val slot = rowIndex * 3 + colIndex
                        val photo = state.photos.getOrNull(slot)
                        PhotoSlotCard(
                            photo = photo,
                            slotNumber = slot + 1,
                            onAddClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onRemoveClick = { photo?.let { viewModel.removePhoto(it.id) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW && state.photos.size < ProfileInputValidator.MAX_PHOTOS) {
            BrandOutlinedButton(
                text = "Add Sample Preview Slot",
                onClick = viewModel::addPreviewPlaceholderPhoto,
                leadingIcon = Icons.Rounded.PhotoLibrary
            )
        }
    }
}

@Composable
private fun PhotoSlotCard(
    photo: ProfilePhoto?,
    slotNumber: Int,
    onAddClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (photo == null) onAddClick() },
        modifier = modifier.aspectRatio(0.75f),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (photo != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (photo == null) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add photo $slotNumber",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(26.dp)
                )
            } else {
                if (photo.uriOrPath.startsWith("preview://")) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Photo $slotNumber",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                } else {
                    ResolvedProfilePhoto(
                        pathOrUri = photo.uriOrPath,
                        contentDescription = "Selected photo $slotNumber",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        fallbackContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Photo $slotNumber",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                }

                Surface(
                    onClick = onRemoveClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(26.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove photo $slotNumber",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeading(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
