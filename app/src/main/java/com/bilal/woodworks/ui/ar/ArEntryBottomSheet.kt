package com.bilal.woodworks.ui.ar

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bilal.woodworks.R
import com.bilal.woodworks.ui.theme.LightAccent
import com.bilal.woodworks.ui.theme.LightPrimary
import com.bilal.woodworks.ui.theme.StatusErrorLight
import com.bilal.woodworks.ui.theme.StatusSuccessLight
import com.bilal.woodworks.ui.theme.StatusWarningLight

/**
 * Screen 28 — AR Entry & Device Check Bottom Sheet.
 * Explains real-size AR benefits, displays ARCore availability/install status,
 * requests CAMERA permission with privacy assurance, and handles denied / permanently denied flows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArEntryBottomSheet(
    designTitle: String?,
    availability: ArAvailabilityStatus,
    onAvailabilityChanged: (ArAvailabilityStatus) -> Unit,
    onPermissionReady: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var permissionState by remember {
        mutableStateOf(
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            ) {
                ArCameraPermissionState.GRANTED
            } else {
                ArCameraPermissionState.NOT_REQUESTED
            }
        )
    }
    var hasRequestedOnce by remember { mutableStateOf(false) }
    var installError by remember { mutableStateOf<String?>(null) }
    var isInstalling by remember { mutableStateOf(false) }
    var waitingForInstallResume by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedOnce = true
        if (granted) {
            permissionState = ArCameraPermissionState.GRANTED
            // Proceed only if ARCore is already installed; otherwise offer install.
            if (availability == ArAvailabilityStatus.SUPPORTED_INSTALLED) {
                onPermissionReady()
            } else if (availability == ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL && activity != null) {
                isInstalling = true
                installError = null
                val result = ArCoreSupportChecker.requestInstall(activity, userRequestedInstall = true)
                result.onSuccess { installed ->
                    isInstalling = false
                    if (installed) {
                        onAvailabilityChanged(ArAvailabilityStatus.SUPPORTED_INSTALLED)
                        onPermissionReady()
                    } else {
                        waitingForInstallResume = true
                    }
                }.onFailure { err ->
                    isInstalling = false
                    installError = err.localizedMessage
                }
            }
        } else {
            val canShowRationale = activity?.let {
                ActivityCompat.shouldShowRequestPermissionRationale(it, Manifest.permission.CAMERA)
            } ?: true
            permissionState = if (!canShowRationale && hasRequestedOnce) {
                ArCameraPermissionState.PERMANENTLY_DENIED
            } else {
                ArCameraPermissionState.DENIED_CAN_RETRY
            }
        }
    }

    // Refresh availability when resuming from ARCore Play Store install; otherwise reuse cached check.
    LaunchedEffect(Unit) {
        val checked = ArCoreSupportChecker.checkAvailability(context, forceRefresh = false)
        onAvailabilityChanged(checked)
    }

    LaunchedEffect(waitingForInstallResume) {
        if (waitingForInstallResume) {
            val checked = ArCoreSupportChecker.checkAvailability(context, forceRefresh = true)
            onAvailabilityChanged(checked)
            if (checked == ArAvailabilityStatus.SUPPORTED_INSTALLED) {
                waitingForInstallResume = false
                if (permissionState == ArCameraPermissionState.GRANTED) {
                    onPermissionReady()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.testTag("ar_entry_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero header in warm-wood palette
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(LightPrimary, Color(0xFF5D3618))
                            )
                        )
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(LightAccent.copy(alpha = 0.24f))
                    ) {
                        Icon(
                            imageVector = Icons.Default.ViewInAr,
                            contentDescription = stringResource(R.string.ar_view_in_ar),
                            tint = LightAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.ar_entry_title),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = designTitle?.let {
                                stringResource(R.string.ar_entry_subtitle_with_design, it)
                            } ?: stringResource(R.string.ar_entry_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }

            // ARCore availability badge
            ArSupportStatusBanner(
                availability = availability,
                isInstalling = isInstalling,
                installError = installError
            )

            // Benefits
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ArBenefitRow(
                    icon = Icons.Default.SquareFoot,
                    title = stringResource(R.string.ar_benefit_real_scale_title),
                    subtitle = stringResource(R.string.ar_benefit_real_scale_desc)
                )
                ArBenefitRow(
                    icon = Icons.Default.ViewInAr,
                    title = stringResource(R.string.ar_benefit_room_fit_title),
                    subtitle = stringResource(R.string.ar_benefit_room_fit_desc)
                )
                ArBenefitRow(
                    icon = Icons.Default.CameraAlt,
                    title = stringResource(R.string.ar_benefit_client_share_title),
                    subtitle = stringResource(R.string.ar_benefit_client_share_desc)
                )
            }

            // Camera permission + privacy assurance
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.ar_privacy_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.ar_privacy_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Permission denied / permanently denied feedback
            if (permissionState == ArCameraPermissionState.DENIED_CAN_RETRY) {
                ArInlineNotice(
                    icon = Icons.Default.Warning,
                    tint = StatusWarningLight,
                    text = stringResource(R.string.ar_permission_denied_retry)
                )
            } else if (permissionState == ArCameraPermissionState.PERMANENTLY_DENIED) {
                ArInlineNotice(
                    icon = Icons.Default.Warning,
                    tint = StatusErrorLight,
                    text = stringResource(R.string.ar_permission_permanently_denied)
                )
            }

            // Primary / secondary action buttons (48dp min touch targets)
            when {
                permissionState == ArCameraPermissionState.PERMANENTLY_DENIED -> {
                    Button(
                        onClick = { ArCoreSupportChecker.openAppSettings(context) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ar_open_settings_btn")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ar_open_app_settings),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                availability == ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL -> {
                    Button(
                        onClick = {
                            if (permissionState != ArCameraPermissionState.GRANTED) {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            } else if (activity != null) {
                                isInstalling = true
                                installError = null
                                ArCoreSupportChecker.requestInstall(activity, userRequestedInstall = true)
                                    .onSuccess { installed ->
                                        isInstalling = false
                                        if (installed) {
                                            onAvailabilityChanged(ArAvailabilityStatus.SUPPORTED_INSTALLED)
                                            onPermissionReady()
                                        } else {
                                            waitingForInstallResume = true
                                        }
                                    }
                                    .onFailure { err ->
                                        isInstalling = false
                                        installError = err.localizedMessage
                                    }
                            }
                        },
                        enabled = !isInstalling,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LightAccent,
                            contentColor = Color(0xFF231508)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ar_install_arcore_btn")
                    ) {
                        if (isInstalling) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color(0xFF231508),
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ar_install_update_btn),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                else -> {
                    val isSupported = availability == ArAvailabilityStatus.SUPPORTED_INSTALLED
                    Button(
                        onClick = {
                            if (permissionState == ArCameraPermissionState.GRANTED) {
                                onPermissionReady()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = isSupported,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ar_start_btn")
                    ) {
                        Icon(Icons.Default.ViewInAr, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.ar_start_btn),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("ar_entry_close_btn")
            ) {
                Text(text = stringResource(R.string.action_close))
            }
        }
    }
}

@Composable
private fun ArSupportStatusBanner(
    availability: ArAvailabilityStatus,
    isInstalling: Boolean,
    installError: String?
) {
    val (icon, tint, bg, label) = when {
        installError != null -> Quadruple(
            Icons.Default.Warning,
            StatusErrorLight,
            StatusErrorLight.copy(alpha = 0.12f),
            stringResource(R.string.ar_status_install_failed, installError)
        )
        isInstalling -> Quadruple(
            Icons.Default.Download,
            LightAccent,
            LightAccent.copy(alpha = 0.14f),
            stringResource(R.string.ar_status_installing)
        )
        availability == ArAvailabilityStatus.SUPPORTED_INSTALLED -> Quadruple(
            Icons.Default.CheckCircle,
            StatusSuccessLight,
            StatusSuccessLight.copy(alpha = 0.12f),
            stringResource(R.string.ar_status_supported_ready)
        )
        availability == ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL -> Quadruple(
            Icons.Default.Download,
            StatusWarningLight,
            StatusWarningLight.copy(alpha = 0.14f),
            stringResource(R.string.ar_status_needs_install)
        )
        availability == ArAvailabilityStatus.CHECKING -> Quadruple(
            Icons.Default.Info,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            stringResource(R.string.ar_status_checking)
        )
        else -> Quadruple(
            Icons.Default.Warning,
            StatusErrorLight,
            StatusErrorLight.copy(alpha = 0.12f),
            stringResource(R.string.ar_status_unsupported)
        )
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ar_support_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ArBenefitRow(
    icon: ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f))
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ArInlineNotice(
    icon: ImageVector,
    tint: Color,
    text: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
