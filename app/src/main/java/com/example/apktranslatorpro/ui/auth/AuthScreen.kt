package com.example.apktranslatorpro.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.apktranslatorpro.data.local.AppUiLanguage
import com.example.apktranslatorpro.data.local.AppUserSettings
import com.example.apktranslatorpro.ui.components.StudioBannerTone
import com.example.apktranslatorpro.ui.components.StudioCalloutBanner
import com.example.apktranslatorpro.ui.components.UltraGlassCard
import com.example.apktranslatorpro.ui.components.UltraIconBadge
import com.example.ui.theme.DarkPrimary
import com.example.ui.theme.DarkSecondary
import com.example.ui.theme.StatusSuccess
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    activityContext: android.content.Context = LocalContext.current,
    selectedAppLanguage: AppUiLanguage = AppUiLanguage.TR,
    guestTranslationsUsed: Int = 0,
    onSelectAppLanguage: (AppUiLanguage) -> Unit = {},
    onGuestTrialLoginClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val remainingTrial = (AppUserSettings.MAX_GUEST_TRIAL_TRANSLATIONS - guestTranslationsUsed).coerceAtLeast(0)
    val trialLimitReached = guestTranslationsUsed >= AppUserSettings.MAX_GUEST_TRIAL_TRANSLATIONS

    LaunchedEffect(activityContext) {
        GoogleSignInHelper.attemptSilentSignIn(activityContext)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            UltraGlassCard(
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_studio_banner),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0x99070C17),
                                        Color(0xE80A1120),
                                        Color(0xFA0C1324)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = DarkPrimary.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, DarkPrimary.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.brand_badge),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF67E8F9),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                AppUiLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = selectedAppLanguage == lang,
                                        onClick = { onSelectAppLanguage(lang) },
                                        label = { Text(lang.code.uppercase(), style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            labelColor = Color.White,
                                            selectedContainerColor = DarkPrimary,
                                            selectedLabelColor = Color(0xFF00252E)
                                        ),
                                        modifier = Modifier.testTag("auth_lang_${lang.code}")
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = stringResource(R.string.auth_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureRow(
                        icon = Icons.Filled.AutoAwesome,
                        accent = MaterialTheme.colorScheme.primary,
                        title = stringResource(R.string.auth_feature_ai_title),
                        subtitle = stringResource(R.string.auth_feature_ai_sub)
                    )
                    FeatureRow(
                        icon = Icons.Filled.Security,
                        accent = StatusSuccess,
                        title = stringResource(R.string.auth_feature_sec_title),
                        subtitle = stringResource(R.string.auth_feature_sec_sub)
                    )
                    FeatureRow(
                        icon = Icons.Filled.CloudDone,
                        accent = DarkSecondary,
                        title = stringResource(R.string.auth_feature_cloud_title),
                        subtitle = stringResource(R.string.auth_feature_cloud_sub)
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (trialLimitReached) {
                        StudioCalloutBanner(
                            text = stringResource(
                                R.string.auth_trial_limit_reached,
                                AppUserSettings.MAX_GUEST_TRIAL_TRANSLATIONS
                            ),
                            tone = StudioBannerTone.WARNING,
                            modifier = Modifier.testTag("trial_limit_reached_banner")
                        )
                    }

                    errorMessage?.takeIf { it.isNotBlank() }?.let { errMsg ->
                        StudioCalloutBanner(
                            text = errMsg,
                            tone = StudioBannerTone.ERROR,
                            modifier = Modifier.testTag("auth_error_banner")
                        )
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                isLoading = true
                                errorMessage = null
                                when (val outcome = GoogleSignInHelper.signInInteractive(activityContext)) {
                                    is GoogleSignInOutcome.Success -> Unit
                                    GoogleSignInOutcome.Cancelled -> {
                                        isLoading = false
                                    }
                                    is GoogleSignInOutcome.Failure -> {
                                        isLoading = false
                                        errorMessage = outcome.message
                                    }
                                }
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.auth_signing_in))
                        } else {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.auth_google_sign_in))
                        }
                    }

                    if (!trialLimitReached) {
                        OutlinedButton(
                            onClick = onGuestTrialLoginClick,
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guest_trial_login_button")
                        ) {
                            Icon(Icons.Filled.PersonOutline, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                stringResource(
                                    R.string.auth_guest_trial_button,
                                    remainingTrial,
                                    AppUserSettings.MAX_GUEST_TRIAL_TRANSLATIONS
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.auth_privacy_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        UltraIconBadge(icon = icon, accentColor = accent)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
