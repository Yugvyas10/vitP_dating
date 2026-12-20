package com.example.vit_dating.feature.navigation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MailOutline
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.AvatarCircle
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.BrandOutlinedButton
import com.example.vit_dating.core.designsystem.components.BrandTextButton
import com.example.vit_dating.core.designsystem.components.ConfigRequiredCard
import com.example.vit_dating.core.designsystem.components.EditorialTextField
import com.example.vit_dating.core.designsystem.components.EmptyStateView
import com.example.vit_dating.core.designsystem.components.LocalPreviewBanner
import com.example.vit_dating.core.designsystem.components.PillChip
import com.example.vit_dating.core.designsystem.components.QuotaIndicator
import com.example.vit_dating.core.designsystem.components.SectionHeader
import com.example.vit_dating.core.designsystem.components.VerifiedStudentBadge
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.validation.VitEmailValidator

@Composable
fun WelcomeScreen(
    dataSourceMode: DataSourceMode,
    onContinueClick: () -> Unit,
    onExplorePreviewClick: (() -> Unit)? = null
) {
    val bgTop = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    val bgBottom = MaterialTheme.colorScheme.background

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgBottom, bgBottom)
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
                LocalPreviewBanner()
                Spacer(modifier = Modifier.height(Spacing.md))
            } else {
                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            Spacer(modifier = Modifier.weight(0.6f))

            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.FavoriteBorder,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            VerifiedStudentBadge(label = "VIT Pune • @vit.edu only")

            Spacer(modifier = Modifier.height(Spacing.lg))

            Text(
                text = "vit-dating",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Spacing.sm))

            Text(
                text = "Thoughtful connections for Vishwakarma Institute of Technology, Pune.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Spacing.sm)
            )

            Spacer(modifier = Modifier.weight(1f))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(Spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        tint = VitDatingThemeTokens.colors.verified,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(Spacing.sm))
                    Text(
                        text = "Bibwewadi & Kondhwa campuses. Verified students only.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.lg))

            BrandButton(
                text = "Continue with @vit.edu",
                onClick = onContinueClick,
                leadingIcon = Icons.Rounded.MailOutline
            )

            if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW && onExplorePreviewClick != null) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                BrandOutlinedButton(
                    text = "Explore Preview Shell",
                    onClick = onExplorePreviewClick
                )
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = "By continuing, you confirm you are 18+ and a current VIT Pune student.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailEntryShellScreen(
    dataSourceMode: DataSourceMode,
    onBack: () -> Unit,
    onProceedToOtp: (String) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    fun submit() {
        when (val result = VitEmailValidator.validate(email)) {
            is AppResult.Success -> {
                errorText = null
                onProceedToOtp(result.data)
            }
            is AppResult.Failure -> {
                errorText = result.error.message
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Student Email", style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.lg)
        ) {
            Text(
                text = "Verify you belong on campus.",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = "Use your official Vishwakarma Institute of Technology, Pune address ending in @vit.edu.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            if (dataSourceMode == DataSourceMode.UNCONFIGURED) {
                ConfigRequiredCard()
                Spacer(modifier = Modifier.height(Spacing.lg))
            } else if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
                LocalPreviewBanner(
                    message = "Local Preview — Live OTP email wired in Milestone 4"
                )
                Spacer(modifier = Modifier.height(Spacing.lg))
            }

            EditorialTextField(
                value = email,
                onValueChange = {
                    email = it
                    if (errorText != null) errorText = null
                },
                label = "VIT Pune Email",
                placeholder = "firstname.lastname@vit.edu",
                helperText = "We never display your email address to other students.",
                errorText = errorText,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() })
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            BrandButton(
                text = "Send Verification Code",
                onClick = ::submit,
                enabled = dataSourceMode != DataSourceMode.UNCONFIGURED
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtpVerifyShellScreen(
    email: String,
    dataSourceMode: DataSourceMode,
    onBack: () -> Unit,
    onVerified: () -> Unit
) {
    var code by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Verification", style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.lg)
        ) {
            Text(
                text = "Check your inbox.",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = "Enter the 6-digit code sent to $email.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
                Spacer(modifier = Modifier.height(Spacing.lg))
                LocalPreviewBanner(
                    message = "Preview shell — full OTP flow arrives in Milestone 4"
                )
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            EditorialTextField(
                value = code,
                onValueChange = { input ->
                    code = input.filter(Char::isDigit).take(6)
                },
                label = "6-digit Code",
                placeholder = "000000",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { if (code.length == 6) onVerified() }
                )
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            BrandButton(
                text = "Verify & Continue",
                onClick = onVerified,
                enabled = code.length == 6 && dataSourceMode != DataSourceMode.UNCONFIGURED
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BrandTextButton(text = "Change email", onClick = onBack)
            }
        }
    }
}

@Composable
fun OnboardingShellScreen(
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.xl)
    ) {
        Spacer(modifier = Modifier.height(Spacing.lg))
        VerifiedStudentBadge(label = "Step 1 of 5 • Preview Shell")
        Spacer(modifier = Modifier.height(Spacing.lg))
        Text(
            text = "Build a profile that feels like you.",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = "Full multi-step onboarding (campus, branch, year, prompts, interests, and photo upload) is implemented in Milestone 4.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(Spacing.xl))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
            VitCampus.entries.forEach { campus ->
                PillChip(label = campus.displayName, selected = campus == VitCampus.BIBWEWADI)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        BrandButton(text = "Enter vit-dating", onClick = onFinish)
    }
}

@Composable
fun DiscoverShellScreen(
    contentPadding: PaddingValues,
    dataSourceMode: DataSourceMode,
    onOpenPaywall: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(contentPadding)
            .padding(contentPadding)
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "vit-dating",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                QuotaIndicator(remaining = 25, limit = 25)
                Spacer(modifier = Modifier.width(Spacing.xs))
                IconButton(onClick = onOpenPaywall) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Filters",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
            Spacer(modifier = Modifier.height(Spacing.xs))
            LocalPreviewBanner()
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            EmptyStateView(
                icon = Icons.Rounded.FavoriteBorder,
                title = "Discovery deck ready",
                description = "Swipeable cards, photo cycling, campus filters (Bibwewadi & Kondhwa), and match animations arrive in Milestone 5."
            )
        }
        Spacer(modifier = Modifier.height(Spacing.md))
    }
}

@Composable
fun MatchesShellScreen(
    contentPadding: PaddingValues,
    onOpenChat: (matchId: String, matchName: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(contentPadding)
            .padding(contentPadding)
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)
    ) {
        Text(
            text = "Matches",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(Spacing.lg))
        SectionHeader(title = "New matches", subtitle = "Mutual likes appear here")
        Spacer(modifier = Modifier.height(Spacing.sm))
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            AvatarCircle(initials = "VD", highlightBorder = true)
            AvatarCircle(initials = "VI")
        }
        Spacer(modifier = Modifier.height(Spacing.xl))
        HorizontalDivider(color = VitDatingThemeTokens.colors.hairline)
        Spacer(modifier = Modifier.weight(1f))
        EmptyStateView(
            icon = Icons.Rounded.ChatBubbleOutline,
            title = "Quiet for now",
            description = "Realtime Supabase chat, read receipts, and push notifications arrive in Milestone 6.",
            primaryActionLabel = "Open Chat Shell",
            onPrimaryAction = { onOpenChat("preview", "Preview Thread") }
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun ProfileShellScreen(
    contentPadding: PaddingValues,
    dataSourceMode: DataSourceMode,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaywall: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .consumeWindowInsets(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)
    ) {
        Text(
            text = "Profile",
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(Spacing.xl))

        Row(verticalAlignment = Alignment.CenterVertically) {
            AvatarCircle(initials = "VP", size = 72.dp, highlightBorder = true)
            Spacer(modifier = Modifier.width(Spacing.md))
            Column {
                Text(
                    text = "VIT Student",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                VerifiedStudentBadge(
                    label = if (dataSourceMode == DataSourceMode.LOCAL_PREVIEW) {
                        "Preview Profile"
                    } else {
                        "@vit.edu Verified"
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.secondaryContainer,
            onClick = onOpenPaywall
        ) {
            Row(
                modifier = Modifier.padding(Spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = VitDatingThemeTokens.colors.verified,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VIT+ Membership",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Unlimited likes, rewinds & campus filters",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.xl))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column {
                ProfileRowItem(
                    icon = Icons.Rounded.Edit,
                    title = "Edit profile",
                    onClick = onEditProfile
                )
                HorizontalDivider(
                    color = VitDatingThemeTokens.colors.hairline,
                    modifier = Modifier.padding(horizontal = Spacing.md)
                )
                ProfileRowItem(
                    icon = Icons.Rounded.Settings,
                    title = "Settings & safety",
                    onClick = onOpenSettings
                )
            }
        }
    }
}

@Composable
private fun ProfileRowItem(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(Spacing.md))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailShellScreen(
    title: String,
    description: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        CenterAlignedTopAppBar(
            title = { Text(title, style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(Spacing.md),
            contentAlignment = Alignment.Center
        ) {
            EmptyStateView(
                icon = Icons.Rounded.AutoAwesome,
                title = title,
                description = description
            )
        }
    }
}
