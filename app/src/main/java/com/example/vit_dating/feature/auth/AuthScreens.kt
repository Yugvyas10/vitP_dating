package com.example.vit_dating.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.BrandTextButton
import com.example.vit_dating.core.designsystem.components.ConfigRequiredCard
import com.example.vit_dating.core.designsystem.components.EditorialTextField
import com.example.vit_dating.core.designsystem.components.ErrorBanner
import com.example.vit_dating.core.designsystem.components.LocalPreviewBanner
import com.example.vit_dating.core.designsystem.theme.Spacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmailEntryScreen(
    state: AuthUiState,
    dataSourceMode: DataSourceMode,
    onEmailChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onNavigateToOtp: (String) -> Unit,
    onOtpNavigationConsumed: () -> Unit
) {
    LaunchedEffect(state.otpSentToEmail) {
        val target = state.otpSentToEmail ?: return@LaunchedEffect
        onOtpNavigationConsumed()
        onNavigateToOtp(target)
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

            Spacer(modifier = Modifier.height(Spacing.lg))

            when (dataSourceMode) {
                DataSourceMode.UNCONFIGURED -> {
                    ConfigRequiredCard()
                    Spacer(modifier = Modifier.height(Spacing.lg))
                }
                DataSourceMode.LOCAL_PREVIEW -> {
                    LocalPreviewBanner(
                        message = "Local Preview — Any 6-digit code verifies locally (debug only)"
                    )
                    Spacer(modifier = Modifier.height(Spacing.lg))
                }
                DataSourceMode.SUPABASE -> Unit
            }

            if (state.bannerError != null) {
                ErrorBanner(message = state.bannerError)
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            EditorialTextField(
                value = state.email,
                onValueChange = onEmailChanged,
                label = "VIT Pune Email",
                placeholder = "firstname.lastname@vit.edu",
                helperText = "We never display your email address to other students.",
                errorText = state.emailError,
                enabled = !state.isSendingOtp && dataSourceMode != DataSourceMode.UNCONFIGURED,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() })
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            BrandButton(
                text = "Send Verification Code",
                onClick = onSubmit,
                isLoading = state.isSendingOtp,
                enabled = dataSourceMode != DataSourceMode.UNCONFIGURED
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtpVerifyScreen(
    email: String,
    state: AuthUiState,
    dataSourceMode: DataSourceMode,
    onOtpChanged: (String) -> Unit,
    onVerify: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
    onVerified: () -> Unit,
    onVerifiedConsumed: () -> Unit
) {
    LaunchedEffect(state.isVerified) {
        if (state.isVerified) {
            onVerifiedConsumed()
            onVerified()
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
                .verticalScroll(rememberScrollState())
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
                    message = "Debug preview — enter any 6 digits (e.g., 123456)"
                )
            }

            if (state.bannerError != null) {
                Spacer(modifier = Modifier.height(Spacing.md))
                ErrorBanner(message = state.bannerError)
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            EditorialTextField(
                value = state.otpCode,
                onValueChange = onOtpChanged,
                label = "6-digit Code",
                placeholder = "000000",
                errorText = state.otpError,
                enabled = !state.isVerifyingOtp && dataSourceMode != DataSourceMode.UNCONFIGURED,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onVerify() })
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            BrandButton(
                text = "Verify & Continue",
                onClick = onVerify,
                isLoading = state.isVerifyingOtp,
                enabled = state.otpCode.length == 6 && dataSourceMode != DataSourceMode.UNCONFIGURED
            )

            Spacer(modifier = Modifier.height(Spacing.sm))

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (state.resendCooldownSeconds > 0) {
                    Text(
                        text = "Resend code in ${state.resendCooldownSeconds}s",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    BrandTextButton(
                        text = "Resend code",
                        onClick = onResend
                    )
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BrandTextButton(
                    text = "Change email",
                    onClick = onBack,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
