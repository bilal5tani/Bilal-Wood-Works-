package com.bilal.woodworks

import android.app.Application
import com.bilal.woodworks.data.reminder.DeliveryReminderWorker
import com.bilal.woodworks.di.AppContainer

class WoodCraftApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        DeliveryReminderWorker.schedulePeriodic(this)
    }
}
