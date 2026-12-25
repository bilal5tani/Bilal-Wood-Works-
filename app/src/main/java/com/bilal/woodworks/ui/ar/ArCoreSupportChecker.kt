package com.bilal.woodworks.ui.ar

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Clean wrapper around ARCore availability checks and Google Play Services for AR install/update flow.
 *
 * Pre-checks package/service availability before calling [ArCoreApk.checkAvailability] so devices
 * without a bindable Play Store install service (e.g. emulators or non-GMS builds) do not repeatedly
 * fail `bindService` and log `ARCore-InstallService: Play Store install service could not be bound.`
 */
object ArCoreSupportChecker {

    private const val ARCORE_PACKAGE = "com.google.ar.core"
    private const val PLAY_STORE_PACKAGE = "com.android.vending"
    private const val PLAY_INSTALL_SERVICE_ACTION = "com.google.android.play.core.install.BIND_INSTALL_SERVICE"

    private val checkMutex = Mutex()

    @Volatile
    private var cachedStatus: ArAvailabilityStatus? = null

    /**
     * Checks ARCore device support once per session (unless [forceRefresh] is true),
     * briefly polling only when ARCore returns [ArCoreApk.Availability.UNKNOWN_CHECKING].
     */
    suspend fun checkAvailability(
        context: Context,
        maxPolls: Int = 6,
        forceRefresh: Boolean = false
    ): ArAvailabilityStatus {
        val currentCached = cachedStatus
        if (!forceRefresh && currentCached != null && currentCached != ArAvailabilityStatus.CHECKING) {
            return currentCached
        }

        val appContext = context.applicationContext
        return checkMutex.withLock {
            val rechecked = cachedStatus
            if (!forceRefresh && rechecked != null && rechecked != ArAvailabilityStatus.CHECKING) {
                return@withLock rechecked
            }

            // Skip binding to Play Store if ARCore isn't installed and Play Store's install service
            // is absent, disabled, or unresolvable (avoids ARCore-InstallService bind failure spam).
            if (!isArCoreInstalled(appContext) && !canBindPlayStoreInstallService(appContext)) {
                return@withLock ArAvailabilityStatus.UNSUPPORTED_DEVICE.also { cachedStatus = it }
            }

            val resolved = runCatching {
                var availability = ArCoreApk.getInstance().checkAvailability(appContext)
                var attempts = 0
                while (availability == ArCoreApk.Availability.UNKNOWN_CHECKING && attempts < maxPolls) {
                    delay(250L)
                    availability = ArCoreApk.getInstance().checkAvailability(appContext)
                    attempts++
                }
                if (availability == ArCoreApk.Availability.UNKNOWN_CHECKING) {
                    ArAvailabilityStatus.UNKNOWN_ERROR
                } else {
                    mapAvailability(availability)
                }
            }.getOrElse {
                ArAvailabilityStatus.UNKNOWN_ERROR
            }

            cachedStatus = resolved
            resolved
        }
    }

    /**
     * Non-suspending synchronous check for quick initial UI guards (returns cached result when known).
     */
    fun checkAvailabilityNow(context: Context): ArAvailabilityStatus {
        cachedStatus?.let { if (it != ArAvailabilityStatus.CHECKING) return it }
        val appContext = context.applicationContext
        if (!isArCoreInstalled(appContext) && !canBindPlayStoreInstallService(appContext)) {
            return ArAvailabilityStatus.UNSUPPORTED_DEVICE.also { cachedStatus = it }
        }
        return runCatching {
            val mapped = mapAvailability(ArCoreApk.getInstance().checkAvailability(appContext))
            if (mapped != ArAvailabilityStatus.CHECKING) {
                cachedStatus = mapped
            }
            mapped
        }.getOrElse {
            ArAvailabilityStatus.UNKNOWN_ERROR.also { cachedStatus = it }
        }
    }

    /** Returns true if Google Play Services for AR (`com.google.ar.core`) is installed and enabled. */
    fun isArCoreInstalled(context: Context): Boolean {
        val pm = context.packageManager
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(ARCORE_PACKAGE, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(ARCORE_PACKAGE, 0)
            }
            appInfo.enabled
        }.getOrDefault(false)
    }

    /**
     * Returns true only when Google Play Store is installed, enabled, and exposes a resolvable
     * `BIND_INSTALL_SERVICE` service that ARCore can bind to.
     */
    fun canBindPlayStoreInstallService(context: Context): Boolean {
        val pm = context.packageManager
        val playStoreEnabled = runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(PLAY_STORE_PACKAGE, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(PLAY_STORE_PACKAGE, 0)
            }
            appInfo.enabled
        }.getOrDefault(false)
        if (!playStoreEnabled) return false

        val intent = Intent(PLAY_INSTALL_SERVICE_ACTION).setPackage(PLAY_STORE_PACKAGE)
        val resolved = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.resolveService(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.resolveService(intent, 0)
            }
        }.getOrNull()
        return resolved != null
    }

    private fun mapAvailability(availability: ArCoreApk.Availability): ArAvailabilityStatus {
        return when (availability) {
            ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArAvailabilityStatus.SUPPORTED_INSTALLED
            ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD,
            ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> ArAvailabilityStatus.SUPPORTED_NEEDS_INSTALL
            ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE -> ArAvailabilityStatus.UNSUPPORTED_DEVICE
            ArCoreApk.Availability.UNKNOWN_CHECKING -> ArAvailabilityStatus.CHECKING
            ArCoreApk.Availability.UNKNOWN_ERROR,
            ArCoreApk.Availability.UNKNOWN_TIMED_OUT -> ArAvailabilityStatus.UNKNOWN_ERROR
        }
    }

    /**
     * Requests ARCore installation/update. Returns true if already installed and ready to launch AR.
     */
    fun requestInstall(activity: Activity, userRequestedInstall: Boolean): Result<Boolean> {
        if (!isArCoreInstalled(activity) && !canBindPlayStoreInstallService(activity)) {
            cachedStatus = ArAvailabilityStatus.UNSUPPORTED_DEVICE
            return Result.failure(
                IllegalStateException("Google Play Store install service is unavailable on this device.")
            )
        }
        return runCatching {
            when (ArCoreApk.getInstance().requestInstall(activity, userRequestedInstall)) {
                ArCoreApk.InstallStatus.INSTALLED -> {
                    cachedStatus = ArAvailabilityStatus.SUPPORTED_INSTALLED
                    true
                }
                ArCoreApk.InstallStatus.INSTALL_REQUESTED -> false
            }
        }
    }

    /** Opens the app's system settings page so the user can grant a permanently denied CAMERA permission. */
    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
