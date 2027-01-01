package com.locationjoystick.feature.onboarding.impl

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.ActivityCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.util.startSettingsActivity
import com.locationjoystick.core.designsystem.LjIcons
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.LjTheme
import com.locationjoystick.core.designsystem.component.LjAlertDialog
import com.locationjoystick.core.designsystem.component.LjGuidedStepCard
import com.locationjoystick.core.designsystem.component.LjLanguageDropdown
import com.locationjoystick.core.designsystem.component.LjPrimaryButton
import com.locationjoystick.core.designsystem.component.LjScaffold
import com.locationjoystick.core.designsystem.component.LjTextButton
import com.locationjoystick.core.designsystem.component.WideContentClamp
import com.locationjoystick.core.location.rememberSpoofToggleState
import com.locationjoystick.core.model.AppLanguage
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.feature.onboarding.api.ONBOARDING_ROUTE
import com.locationjoystick.feature.onboarding.impl.R

fun NavGraphBuilder.onboardingScreen(onSetupComplete: () -> Unit) {
    composable(route = ONBOARDING_ROUTE) {
        OnboardingRoute(onSetupComplete = onSetupComplete)
    }
}

@Composable
fun OnboardingRoute(
    onSetupComplete: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val languageTag by viewModel.languageTag.collectAsStateWithLifecycle()
    val spoofToggle = rememberSpoofToggleState()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.checkPermissions()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Local step keeps one ONBOARDING_ROUTE for the nav gate; back from the picker returns to permissions.
    var pickingPath by rememberSaveable { mutableStateOf(false) }
    BackHandler(enabled = pickingPath) { pickingPath = false }
    val onLanguage: (String?) -> Unit = { tag ->
        viewModel.setLanguage(tag)
        (context as? Activity)?.recreate()
    }

    if (pickingPath) {
        val launchableApps by viewModel.launchableApps.collectAsStateWithLifecycle()
        PathPickerStep(
            uiState = uiState,
            launchableApps = launchableApps,
            onSelectPath = viewModel::selectPath,
            onSelectLaunchApp = viewModel::setLaunchAfterStartPackage,
            onAccessibilityDisclosureAnswered = viewModel::recordAccessibilityDisclosure,
            onAccessibilityDisclosureSkipped = viewModel::skipAccessibilityDisclosure,
            onFinish = { viewModel.onSetupComplete(onSetupComplete) },
            isSpoofing = spoofToggle.isSpoofing,
            onToggleSpoofing = spoofToggle.onToggle,
            locationLabel = spoofToggle.locationLabel,
            bottomBar = bottomBar,
            languageTag = languageTag,
            onSetLanguage = onLanguage,
        )
        return
    }

    // Play requires the Accessibility disclosure before anything else on a fresh install. This route only
    // renders while onboarding is incomplete, so installs that finished it never see this.
    var showAccessibilityDisclosure by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.accessibilityDisclosureChoice) {
        if (uiState.accessibilityDisclosureChoice == AppConstants.AccessibilityConstants.DISCLOSURE_UNANSWERED) {
            showAccessibilityDisclosure = true
        }
    }
    if (showAccessibilityDisclosure) {
        OnboardingAccessibilityDisclosure(
            onClose = { showAccessibilityDisclosure = false },
            onAnswered = viewModel::recordAccessibilityDisclosure,
            onSkipped = viewModel::skipAccessibilityDisclosure,
        )
    }

    OnboardingScreen(
        uiState = uiState,
        onCheckPermissions = viewModel::checkPermissions,
        onSkipMockLocationCheck = viewModel::skipMockLocationCheck,
        onContinue = { pickingPath = true },
        isSpoofing = spoofToggle.isSpoofing,
        onToggleSpoofing = spoofToggle.onToggle,
        locationLabel = spoofToggle.locationLabel,
        bottomBar = bottomBar,
        languageTag = languageTag,
        onSetLanguage = onLanguage,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun OnboardingScreen(
    uiState: OnboardingUiState,
    onCheckPermissions: () -> Unit,
    onSkipMockLocationCheck: () -> Unit = {},
    onContinue: () -> Unit,
    isSpoofing: Boolean = false,
    onToggleSpoofing: () -> Unit = {},
    locationLabel: String? = null,
    bottomBar: @Composable () -> Unit = {},
    languageTag: String? = null,
    onSetLanguage: (String?) -> Unit = {},
) {
    val context = LocalContext.current
    var showSkipMockLocationDialog by remember { mutableStateOf(false) }

    val locationPermissionLauncher =
        rememberLauncherForActivityResult(
            contract = ActivityResultContracts.RequestMultiplePermissions(),
            onResult = { results ->
                onCheckPermissions()
                val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true
                val showRationale =
                    (context as? Activity)?.let {
                        ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.ACCESS_FINE_LOCATION)
                    } ?: false
                if (shouldOpenAppSettings(fineGranted, showRationale)) {
                    context.startSettingsActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()),
                    )
                }
            },
        )

    LjScaffold(
        title = "",
        isSpoofing = isSpoofing,
        onToggleSpoofing = onToggleSpoofing,
        locationLabel = locationLabel,
        onNavigationClick = null,
        bottomBar = bottomBar,
        containerColor = MaterialTheme.colorScheme.background,
        showSpoofToggle = false,
        actions = {
            LjLanguageDropdown(
                selected = AppLanguage.fromTag(languageTag),
                onSelect = { language -> onSetLanguage(language.languageTag) },
            )
        },
    ) { paddingValues ->
        WideContentClamp(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentModifier = Modifier.verticalScroll(remember { ScrollState(0) }).padding(horizontal = LjSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(LjSpacing.sm))

            Text(
                text = stringResource(R.string.onboarding_set_up_locationjoystick),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(LjSpacing.xs))

            Text(
                text = stringResource(R.string.onboarding_version, AppConstants.AppInfo.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(LjSpacing.xs))

            Text(
                text = stringResource(R.string.onboarding_complete_the_steps_below_to_start),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            FlowRow(
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center,
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.onboarding_trouble_setting_up),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LjTextButton(
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, AppConstants.AppInfo.DOCS_URL.toUri()),
                        )
                    },
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_getting_started),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Text(
                    text = stringResource(R.string.onboarding_separator_dot),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LjTextButton(
                    onClick = {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, AppConstants.AppInfo.TROUBLESHOOTING_URL.toUri()),
                        )
                    },
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_troubleshooting),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }

            Spacer(modifier = Modifier.height(LjSpacing.xs))

            val grantedStepCount =
                listOf(
                    uiState.locationPermissionGranted,
                    uiState.mockLocationEnabled,
                ).count { it }

            Text(
                text = stringResource(R.string.onboarding_step_x_of_3, uiState.currentStep),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(LjSpacing.xs))

            LinearProgressIndicator(
                progress = { grantedStepCount / 3f },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Spacer(modifier = Modifier.height(LjSpacing.sm))

            LjGuidedStepCard(
                title = stringResource(R.string.onboarding_location_permission),
                description = stringResource(R.string.onboarding_location_permission_desc),
                isGranted = uiState.locationPermissionGranted,
                icon = LjIcons.LocationOn,
                actionLabel = stringResource(R.string.onboarding_grant_permission),
                onAction = {
                    locationPermissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION),
                    )
                },
            )

            Spacer(modifier = Modifier.height(LjSpacing.sm))

            // One card for one goal: it shows only the step that is still missing.
            val devOptionsOn = uiState.developerOptionsEnabled || uiState.mockLocationEnabled
            LjGuidedStepCard(
                title = stringResource(if (devOptionsOn) R.string.onboarding_mock_title else R.string.onboarding_dev_title),
                description = stringResource(if (devOptionsOn) R.string.onboarding_mock_desc else R.string.onboarding_dev_desc),
                isGranted = uiState.mockLocationEnabled,
                icon = LjIcons.DeveloperMode,
                actionLabel =
                    stringResource(
                        if (devOptionsOn) R.string.onboarding_open_developer_options else R.string.onboarding_open_about_phone,
                    ),
                onAction = {
                    context.startSettingsActivity(
                        if (devOptionsOn) {
                            settingsIntentAt(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS, "mock_location_app")
                        } else {
                            settingsIntentAt(Settings.ACTION_DEVICE_INFO_SETTINGS, "build_number")
                        },
                    )
                },
                extraActionLabel = stringResource(R.string.onboarding_skip),
                onExtraAction = { showSkipMockLocationDialog = true },
            )

            Spacer(modifier = Modifier.height(LjSpacing.md))

            LjPrimaryButton(
                text = stringResource(R.string.onboarding_continue),
                onClick = onContinue,
                enabled = uiState.canProceed || uiState.isDebugBuild,
                modifier = Modifier.fillMaxWidth(),
            )

            if (uiState.isDebugBuild && !uiState.canProceed) {
                Spacer(modifier = Modifier.height(LjSpacing.sm))
                Text(
                    text = stringResource(R.string.onboarding_debug_build_permissions_optional),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(LjSpacing.smMd))
        }
    }

    if (showSkipMockLocationDialog) {
        SkipMockLocationConfirmDialog(
            onDismiss = { showSkipMockLocationDialog = false },
            onConfirm = {
                showSkipMockLocationDialog = false
                onSkipMockLocationCheck()
            },
        )
    }
}

/** AOSP Settings scrolls to the row and flashes it. Builds that do not know the extra ignore it. */
private fun settingsIntentAt(
    action: String,
    rowKey: String,
): Intent =
    Intent(action)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        .putExtra(":settings:fragment_args_key", rowKey)
        .putExtra(":settings:show_fragment_args", Bundle().apply { putString(":settings:fragment_args_key", rowKey) })

@Composable
private fun SkipMockLocationConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    LjAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.onboarding_skip_this_check)) },
        text = {
            Text(
                stringResource(R.string.onboarding_most_devices_need_locationjoystick_set_a),
            )
        },
        confirmButton = {
            LjTextButton(onClick = onConfirm) {
                Text(stringResource(R.string.onboarding_skip_anyway))
            }
        },
        dismissButton = {
            LjTextButton(onClick = onDismiss) {
                Text(stringResource(R.string.onboarding_cancel))
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT) {
        OnboardingScreen(
            uiState =
                OnboardingUiState(
                    locationPermissionGranted = true,
                    developerOptionsEnabled = false,
                    mockLocationEnabled = false,
                ),
            onCheckPermissions = {},
            onContinue = {},
        )
    }
}

@Preview(showBackground = true, name = "Debug — permissions missing")
@Composable
private fun OnboardingScreenDebugPreview() {
    LjTheme(guidedPath = GuidedPath.DEFAULT) {
        OnboardingScreen(
            uiState =
                OnboardingUiState(
                    locationPermissionGranted = false,
                    developerOptionsEnabled = false,
                    mockLocationEnabled = false,
                    isDebugBuild = true,
                ),
            onCheckPermissions = {},
            onContinue = {},
        )
    }
}
