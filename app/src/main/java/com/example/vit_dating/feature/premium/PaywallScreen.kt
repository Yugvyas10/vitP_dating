package com.example.vit_dating.feature.premium

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.vit_dating.core.billing.PlayBillingManager
import com.example.vit_dating.core.config.DataSourceMode
import com.example.vit_dating.core.designsystem.components.BrandButton
import com.example.vit_dating.core.designsystem.components.BrandTextButton
import com.example.vit_dating.core.designsystem.components.ConfigRequiredCard
import com.example.vit_dating.core.designsystem.components.ErrorBanner
import com.example.vit_dating.core.designsystem.components.VerifiedStudentBadge
import com.example.vit_dating.core.designsystem.theme.Spacing
import com.example.vit_dating.core.designsystem.theme.VitDatingThemeTokens
import com.example.vit_dating.domain.model.SubscriptionPlan
import com.example.vit_dating.domain.repository.BillingRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaywallScreen(
    billingManager: PlayBillingManager,
    billingRepository: BillingRepository,
    dataSourceMode: DataSourceMode,
    isBillingConfigured: Boolean,
    onClose: () -> Unit
) {
    val billingState by billingManager.state.collectAsStateWithLifecycle()
    val entitlement by billingRepository.entitlement.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedPlanId by remember(billingState.plans) {
        mutableStateOf(billingState.plans.firstOrNull()?.productId)
    }
    var localError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        billingManager.connectAndLoadPlans()
    }

    val topTint = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    val bg = MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(topTint, bg, bg)))
            .safeDrawingPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.screenHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = VitDatingThemeTokens.colors.verified,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))

            VerifiedStudentBadge(
                label = if (entitlement.isVitPlusActive) "VIT+ Active" else "VIT Pune Membership"
            )

            Spacer(modifier = Modifier.height(Spacing.md))

            Text(
                text = "Meet more intentionally.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = "All subscriptions are verified server-side with Google Play. No fake client unlocks.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(Spacing.xl))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(Spacing.md)) {
                    BenefitRow(Icons.Rounded.AllInclusive, "Unlimited daily likes", "No 25/day cap across Bibwewadi & Kondhwa")
                    HorizontalDivider(color = VitDatingThemeTokens.colors.hairline, modifier = Modifier.padding(vertical = Spacing.sm))
                    BenefitRow(Icons.Rounded.Replay, "Rewind last swipe", "Second chances when you swipe too fast")
                    HorizontalDivider(color = VitDatingThemeTokens.colors.hairline, modifier = Modifier.padding(vertical = Spacing.sm))
                    BenefitRow(Icons.Rounded.Star, "5 Super Likes a day", "Stand out to people you really want to meet")
                    HorizontalDivider(color = VitDatingThemeTokens.colors.hairline, modifier = Modifier.padding(vertical = Spacing.sm))
                    BenefitRow(Icons.Rounded.VisibilityOff, "Incognito discovery", "Stay visible only to people you like first")
                }
            }

            Spacer(modifier = Modifier.height(Spacing.xl))

            val errorToShow = localError ?: billingState.errorMessage
            if (errorToShow != null) {
                ErrorBanner(message = errorToShow)
                Spacer(modifier = Modifier.height(Spacing.md))
            }

            if (!isBillingConfigured || dataSourceMode != DataSourceMode.SUPABASE) {
                ConfigRequiredCard(
                    title = "Play Billing Not Connected",
                    description = "Configure SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY, PLAY_SUB_MONTHLY_ID / PLAY_SUB_SEMESTER_ID in local.properties and upload to Play Console internal testing to load live pricing."
                )
            } else if (billingState.plans.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    billingState.plans.forEach { plan ->
                        PlanOptionCard(
                            plan = plan,
                            selected = plan.productId == selectedPlanId,
                            onClick = { selectedPlanId = plan.productId }
                        )
                    }
                }
            } else if (billingState.statusMessage != null) {
                Text(
                    text = billingState.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(Spacing.lg))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val activePlan = billingState.plans.firstOrNull { it.productId == selectedPlanId }
            BrandButton(
                text = if (activePlan != null) "Continue • ${activePlan.formattedPrice}" else "Subscribe with Google Play",
                enabled = activePlan != null && isBillingConfigured && dataSourceMode == DataSourceMode.SUPABASE && !entitlement.isVitPlusActive,
                isLoading = billingState.isLoadingPlans,
                onClick = {
                    val activity = context as? Activity
                    if (activity != null && activePlan != null) {
                        val res = billingManager.launchPurchase(activity, activePlan)
                        if (res is com.example.vit_dating.core.common.AppResult.Failure) {
                            localError = res.error.message
                        }
                    }
                }
            )
            BrandTextButton(
                text = "Restore purchases",
                onClick = {
                    scope.launch { billingManager.restorePurchases() }
                }
            )
            Text(
                text = "Cancel anytime in Google Play subscriptions. Renews automatically until cancelled.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BenefitRow(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = VitDatingThemeTokens.colors.verified,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(Spacing.sm))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PlanOptionCard(
    plan: SubscriptionPlan,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(Spacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(plan.periodLabel, style = MaterialTheme.typography.titleMedium)
                    if (plan.badge != null) {
                        Spacer(modifier = Modifier.width(Spacing.xs))
                        VerifiedStudentBadge(label = plan.badge)
                    }
                }
                Text(
                    plan.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                plan.formattedPrice,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
