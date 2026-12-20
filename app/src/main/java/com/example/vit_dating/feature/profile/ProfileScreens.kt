package com.example.vit_dating.feature.profile

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.notifications.FcmTokenSyncManager
import com.example.vit_dating.core.notifications.NotificationPermissionHelper
import com.example.vit_dating.core.notifications.NotificationPermissionStatus
import com.example.vit_dating.core.designsystem.components.AvatarCircle
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.EditorialTextField
import com.example.vit_dating.core.designsystem.components.ErrorBanner
import com.example.vit_dating.core.designsystem.components.PillChip
import com.example.vit_dating.core.designsystem.components.VerifiedStudentBadge
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.data.local.PreferencesDataStore
import com.example.vit_dating.data.local.ThemeMode
import com.example.vit_dating.domain.model.DatingIntent
import com.example.vit_dating.domain.model.Gender
import com.example.vit_dating.domain.model.ResidenceType
import com.example.vit_dating.domain.model.UserProfile
import com.example.vit_dating.domain.model.VitCampus
import com.example.vit_dating.domain.repository.AuthRepository
import com.example.vit_dating.domain.repository.BillingRepository
import com.example.vit_dating.domain.repository.ProfileRepository
import com.example.vit_dating.domain.validation.ProfileInputValidator
import kotlinx.coroutines.launch

@Composable
fun MyProfileScreen(
    contentPadding: PaddingValues,
    dataSourceMode: DataSourceMode,
    profileRepository: ProfileRepository,
    billingRepository: BillingRepository,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPaywall: () -> Unit
) {
    val profile by profileRepository.currentProfile.collectAsStateWithLifecycle(initialValue = null)
    val entitlement by billingRepository.entitlement.collectAsStateWithLifecycle()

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
            AvatarCircle(
                initials = profile?.displayName?.take(2) ?: "VP",
                size = 72.dp,
                highlightBorder = true,
                photoPathOrUri = profile?.photos?.minByOrNull { it.sortOrder }?.uriOrPath,
                contentDescription = "Your profile photo"
            )
            Spacer(modifier = Modifier.width(Spacing.md))
            Column {
                Text(
                    text = profile?.displayName ?: "VIT Student",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                VerifiedStudentBadge(
                    label = when {
                        entitlement.isVitPlusActive -> "VIT+ Member"
                        profile != null -> "${profile?.campus?.displayName} • @vit.edu"
                        dataSourceMode == DataSourceMode.LOCAL_PREVIEW -> "Preview Profile (Free)"
                        else -> "@vit.edu Verified"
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
                        text = if (entitlement.isVitPlusActive) "Manage VIT+" else "Upgrade to VIT+",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Unlimited likes, rewinds & incognito mode",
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
                SettingsRow(icon = Icons.Rounded.Edit, title = "Edit profile", onClick = onEditProfile)
                HorizontalDivider(
                    color = VitDatingThemeTokens.colors.hairline,
                    modifier = Modifier.padding(horizontal = Spacing.md)
                )
                SettingsRow(icon = Icons.Rounded.Settings, title = "Settings & safety", onClick = onOpenSettings)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    profileRepository: ProfileRepository,
    onBack: () -> Unit
) {
    val existing by profileRepository.currentProfile.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    var bio by remember(existing) { mutableStateOf(existing?.bio.orEmpty()) }
    var campus by remember(existing) { mutableStateOf(existing?.campus ?: VitCampus.BIBWEWADI) }
    var intent by remember(existing) { mutableStateOf(existing?.intent ?: DatingIntent.FIGURING_OUT) }
    var residence by remember(existing) { mutableStateOf(existing?.residenceType ?: ResidenceType.HOSTEL) }
    var discoverable by remember(existing) { mutableStateOf(existing?.isDiscoverable ?: true) }
    var isSaving by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .imePadding()
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Edit Profile", style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            if (errorMessage != null) {
                ErrorBanner(message = errorMessage.orEmpty())
            }

            EditorialTextField(
                value = bio,
                onValueChange = { bio = it.take(ProfileInputValidator.MAX_BIO_LENGTH) },
                label = "Bio",
                placeholder = "A line or two about you...",
                helperText = "${bio.length} / ${ProfileInputValidator.MAX_BIO_LENGTH}",
                singleLine = false,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            )

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("Campus", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    VitCampus.entries.forEach { item ->
                        PillChip(label = item.displayName, selected = campus == item, onClick = { campus = item })
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("Looking for", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs)
                ) {
                    DatingIntent.entries.forEach { item ->
                        PillChip(label = item.displayName, selected = intent == item, onClick = { intent = item })
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("Residence", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    ResidenceType.entries.forEach { item ->
                        PillChip(label = item.displayName, selected = residence == item, onClick = { residence = item })
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show me on Discover", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Pause anytime without losing matches",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = discoverable,
                        onCheckedChange = { discoverable = it },
                        modifier = Modifier.semantics { contentDescription = "Show me on Discover" }
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md)) {
            BrandButton(
                text = "Save Changes",
                isLoading = isSaving,
                onClick = {
                    scope.launch {
                        isSaving = true
                        errorMessage = null
                        val updated = (existing ?: UserProfile(
                            id = "preview-user-local",
                            displayName = "VIT Student",
                            birthDateIso = "2005-01-01",
                            gender = Gender.NON_BINARY,
                            campus = campus,
                            branch = "Computer Engineering",
                            graduationYear = 2027,
                            isOnboardingComplete = true
                        )).copy(
                            bio = bio.trim(),
                            campus = campus,
                            intent = intent,
                            residenceType = residence,
                            isDiscoverable = discoverable
                        )
                        when (val result = profileRepository.saveProfile(updated)) {
                            is AppResult.Success -> {
                                isSaving = false
                                onBack()
                            }
                            is AppResult.Failure -> {
                                isSaving = false
                                errorMessage = result.error.message
                            }
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    dataSourceMode: DataSourceMode,
    preferencesDataStore: PreferencesDataStore,
    authRepository: AuthRepository,
    billingRepository: BillingRepository,
    fcmTokenSyncManager: FcmTokenSyncManager,
    onBack: () -> Unit,
    onSignedOut: () -> Unit,
    onInvalidatePhotoCache: () -> Unit = {}
) {
    val themeMode by preferencesDataStore.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val notificationsEnabled by preferencesDataStore.notificationsEnabled.collectAsStateWithLifecycle(initialValue = true)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var permissionStatus by remember {
        mutableStateOf(NotificationPermissionHelper.checkStatus(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionStatus = NotificationPermissionHelper.resolveStatus(Build.VERSION.SDK_INT, granted)
        scope.launch {
            preferencesDataStore.setNotificationsEnabled(granted)
            if (granted) {
                fcmTokenSyncManager.syncCurrentTokenIfPossible()
            } else {
                fcmTokenSyncManager.unregisterOnSignOut()
            }
        }
    }

    var showSignOutDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
    ) {
        CenterAlignedTopAppBar(
            title = { Text("Settings & Safety", style = MaterialTheme.typography.titleMedium) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            if (errorMessage != null) {
                ErrorBanner(message = errorMessage.orEmpty())
            }

            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                Text("Appearance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    ThemeMode.entries.forEach { mode ->
                        PillChip(
                            label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                            selected = themeMode == mode,
                            onClick = { scope.launch { preferencesDataStore.setThemeMode(mode) } }
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    Row(
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(Spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Push notifications", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (permissionStatus == NotificationPermissionStatus.DENIED) {
                                    "Permission off — tap toggle to enable alerts"
                                } else {
                                    "Privacy-safe match & message alerts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = notificationsEnabled && permissionStatus.canPostNotifications,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val latest = NotificationPermissionHelper.checkStatus(context)
                                    permissionStatus = latest
                                    if (latest.requiresRuntimeRequest && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        scope.launch {
                                            preferencesDataStore.setNotificationsEnabled(true)
                                            fcmTokenSyncManager.syncCurrentTokenIfPossible()
                                        }
                                    }
                                } else {
                                    scope.launch {
                                        preferencesDataStore.setNotificationsEnabled(false)
                                        fcmTokenSyncManager.unregisterOnSignOut()
                                    }
                                }
                            },
                            modifier = Modifier.semantics { contentDescription = "Push notifications" }
                        )
                    }
                    HorizontalDivider(
                        color = VitDatingThemeTokens.colors.hairline,
                        modifier = Modifier.padding(horizontal = Spacing.md)
                    )
                    SettingsRow(
                        icon = Icons.Rounded.PrivacyTip,
                        title = "Privacy & data safety",
                        onClick = { showPrivacyDialog = true }
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(Spacing.md)) {
                    Text("Backend Mode", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when (dataSourceMode) {
                            DataSourceMode.SUPABASE -> "Connected to Supabase (@vit.edu verified)"
                            DataSourceMode.LOCAL_PREVIEW -> "Debug Local Preview (no live credentials)"
                            DataSourceMode.UNCONFIGURED -> "Unconfigured (fail-closed)"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column {
                    SettingsRow(
                        icon = Icons.AutoMirrored.Rounded.Logout,
                        title = "Sign out",
                        onClick = { showSignOutDialog = true }
                    )
                    HorizontalDivider(
                        color = VitDatingThemeTokens.colors.hairline,
                        modifier = Modifier.padding(horizontal = Spacing.md)
                    )
                    SettingsRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = "Delete account",
                        tintError = true,
                        onClick = { showDeleteDialog = true }
                    )
                }
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Safety") },
            text = {
                Text(
                    "• Your @vit.edu email is never shown to other students.\n" +
                        "• GPS & camera EXIF metadata are stripped from photos before upload.\n" +
                        "• Photos live in a private storage bucket scoped to your matches.\n" +
                        "• Deleting your account removes your photos and cascades all database records."
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Got it") }
            }
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = { Text("Sign out?") },
            text = { Text("You can sign back in anytime with your @vit.edu email.") },
            confirmButton = {
                TextButton(onClick = {
                    showSignOutDialog = false
                    scope.launch {
                        fcmTokenSyncManager.unregisterOnSignOut()
                        onInvalidatePhotoCache()
                        authRepository.signOut()
                        onSignedOut()
                    }
                }) { Text("Sign out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete account permanently?") },
            text = { Text("This permanently deletes your profile, photos, matches, and messages. This action cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    scope.launch {
                        fcmTokenSyncManager.unregisterOnSignOut()
                        when (val res = billingRepository.deleteAccount()) {
                            is AppResult.Success -> {
                                onInvalidatePhotoCache()
                                preferencesDataStore.clear()
                                onSignedOut()
                            }
                            is AppResult.Failure -> errorMessage = res.error.message
                        }
                    }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    tintError: Boolean = false,
    onClick: () -> Unit
) {
    val contentColor = if (tintError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val iconColor = if (tintError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(onClick = onClick, color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .padding(horizontal = Spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(Spacing.md))
            Text(title, style = MaterialTheme.typography.bodyLarge, color = contentColor, modifier = Modifier.weight(1f))
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = iconColor)
        }
    }
}
