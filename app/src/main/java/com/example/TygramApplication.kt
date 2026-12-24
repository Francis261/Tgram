package com.example

import android.app.Application
import com.example.core.database.TygramDatabase
import com.example.core.preferences.TygramPreferences
import com.example.data.ai.AiRepository
import com.example.data.ai.FirebaseAiRepository
import com.example.data.repository.TygramRepository
import com.example.data.telegram.LocalTdLibClient
import com.example.data.telegram.NativeTdLibClient
import com.example.data.telegram.TdLibClient
import com.example.data.telegram.TdLibNativeBridge
import com.example.data.telegram.TelegramApiConfig

class AppContainer(application: Application) {
    val database: TygramDatabase = TygramDatabase.getInstance(application)
    val preferences: TygramPreferences = TygramPreferences(application)
    val tdLibClient: TdLibClient = if (TdLibNativeBridge.isLoaded && TelegramApiConfig.isConfigured) {
        NativeTdLibClient(application)
    } else {
        LocalTdLibClient()
    }
    val aiRepository: AiRepository = FirebaseAiRepository()
    val repository = TygramRepository(
        db = database,
        preferences = preferences,
        tdLibClient = tdLibClient,
        aiRepository = aiRepository,
    )
}

class TygramApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
