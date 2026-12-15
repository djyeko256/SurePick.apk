package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.NetworkClient
import com.example.data.TipsRepository
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.notifications.VipNotificationHelper
import com.example.ui.SurePickApp
import com.example.ui.SurePickViewModel
import com.example.ui.SurePickViewModelFactory
import com.example.ui.theme.SurePickTheme

class MainActivity : ComponentActivity() {
    private var requestedRoute by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VipNotificationHelper.ensureChannels(this)
        requestedRoute = intent?.getStringExtra(VipNotificationHelper.EXTRA_OPEN_ROUTE)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            SurePickTheme {
                val appContext = applicationContext
                val factory = remember {
                    val database = AppDatabase.getInstance(appContext)
                    val repository = TipsRepository(
                        api = NetworkClient.espnApi,
                        dao = database.betTipDao()
                    )
                    val prefs = UserPreferencesRepository(appContext)
                    SurePickViewModelFactory(repository, prefs, appContext)
                }
                val viewModel: SurePickViewModel = viewModel(factory = factory)
                SurePickApp(
                    viewModel = viewModel,
                    requestedRoute = requestedRoute,
                    onConsumeRequestedRoute = { requestedRoute = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(VipNotificationHelper.EXTRA_OPEN_ROUTE)?.let { route ->
            requestedRoute = route
        }
    }
}
