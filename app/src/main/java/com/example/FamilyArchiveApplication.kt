package com.example

import android.app.Application
import com.example.data.FamilyArchiveRepository
import com.example.data.local.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class FamilyArchiveApplication : Application() {
    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy { FamilyArchiveRepository(database) }

    val applicationScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        // Pre-populate seed prompts when database becomes active in background
        applicationScope.launch {
            repository.initializeWithDemoData()
        }
    }
}
