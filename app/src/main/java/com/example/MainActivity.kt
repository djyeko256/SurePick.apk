package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NetworkClient
import com.example.data.TipsRepository
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.domain.PlaceholderAiComboRepository
import com.example.ui.SurePickApp
import com.example.ui.SurePickViewModel
import com.example.ui.SurePickViewModelFactory
import com.example.ui.theme.SurePickTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SurePickTheme {
                val appContext = applicationContext
                val factory = remember {
                    val database = AppDatabase.getInstance(appContext)
                    val aiComboRepository = PlaceholderAiComboRepository()
                    val repository = TipsRepository(
                        api = NetworkClient.espnApi,
                        dao = database.betTipDao(),
                        aiComboRepository = aiComboRepository
                    )
                    val prefs = UserPreferencesRepository(appContext)
                    SurePickViewModelFactory(repository, prefs, aiComboRepository)
                }
                val viewModel: SurePickViewModel = viewModel(factory = factory)
                SurePickApp(viewModel = viewModel)
            }
        }
    }
}
