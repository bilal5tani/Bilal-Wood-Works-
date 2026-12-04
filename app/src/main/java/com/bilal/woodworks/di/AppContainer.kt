package com.bilal.woodworks.di

import android.content.Context
import com.bilal.woodworks.ai.AiPhotoDesignService
import com.bilal.woodworks.ai.FirebaseAiPhotoDesignService
import com.bilal.woodworks.data.local.db.AppDatabase
import com.bilal.woodworks.data.local.db.SampleDataSeeder
import com.bilal.woodworks.data.local.prefs.SettingsDataStore
import com.bilal.woodworks.data.repository.WoodCraftRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val database: AppDatabase = AppDatabase.build(appContext)
    val settingsStore: SettingsDataStore = SettingsDataStore(appContext)
    val repository: WoodCraftRepository = WoodCraftRepository(database, settingsStore)
    val aiPhotoService: AiPhotoDesignService = FirebaseAiPhotoDesignService()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            SampleDataSeeder.seedIfEmpty(database)
        }
    }
}
