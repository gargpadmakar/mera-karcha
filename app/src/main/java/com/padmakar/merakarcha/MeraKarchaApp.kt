package com.padmakar.merakarcha

import android.app.Application
import com.padmakar.merakarcha.data.backup.BackupManager
import com.padmakar.merakarcha.data.local.MeraKarchaDatabase
import com.padmakar.merakarcha.data.preferences.SettingsDataStore
import com.padmakar.merakarcha.data.repository.ExpenseRepository
import com.padmakar.merakarcha.notifications.NotificationHelper

class MeraKarchaApp : Application() {

    val database: MeraKarchaDatabase by lazy {
        MeraKarchaDatabase.getInstance(this)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(this)
    }

    val backupManager: BackupManager by lazy {
        BackupManager(this)
    }

    val repository: ExpenseRepository by lazy {
        ExpenseRepository(
            categoryDao = database.categoryDao(),
            expenseDao = database.expenseDao(),
            settingsDataStore = settingsDataStore,
            backupManager = backupManager
        )
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
