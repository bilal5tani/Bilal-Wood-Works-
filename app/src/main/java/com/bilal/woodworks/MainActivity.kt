package com.bilal.woodworks

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bilal.woodworks.ai.configureAppCheck
import com.bilal.woodworks.ui.navigation.AppNavGraph
import com.bilal.woodworks.ui.theme.WoodCraftTheme
import com.bilal.woodworks.ui.viewmodel.MainViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        val app = application as WoodCraftApp

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app.container.repository, app.container.settingsStore)
            )
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            val baseContext = LocalContext.current
            val localizedContext = remember(baseContext, settings.isUrdu) {
                createLocalizedContext(baseContext, settings.isUrdu)
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalActivityResultRegistryOwner provides this@MainActivity,
                LocalOnBackPressedDispatcherOwner provides this@MainActivity
            ) {
                WoodCraftTheme(
                    themeMode = settings.themeMode,
                    isUrdu = settings.isUrdu,
                    glassmorphismEnabled = settings.glassmorphismEnabled,
                    glassOpacity = settings.glassOpacity,
                    glassBlurRadiusDp = settings.glassBlurRadiusDp,
                    glassTintPreset = settings.glassTintPreset,
                    glassBorderEnabled = settings.glassBorderEnabled,
                    glassShadowEnabled = settings.glassShadowEnabled
                ) {
                    AppNavGraph(
                        container = app.container,
                        mainViewModel = mainViewModel
                    )
                }
            }
        }
    }
}

private fun createLocalizedContext(base: Context, isUrdu: Boolean): Context {
    val locale = if (isUrdu) Locale("ur") else Locale.ENGLISH
    val config = Configuration(base.resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    val configContext = base.createConfigurationContext(config)
    return object : ContextWrapper(base) {
        override fun getResources(): Resources = configContext.resources
        override fun getAssets(): AssetManager = configContext.assets
        override fun createConfigurationContext(overrideConfiguration: Configuration): Context {
            return base.createConfigurationContext(overrideConfiguration)
        }
    }
}

