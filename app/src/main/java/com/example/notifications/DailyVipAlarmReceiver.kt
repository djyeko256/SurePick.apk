package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.NetworkClient
import com.example.data.TipsRepository
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.domain.VipPackageEngine
import com.example.model.VipPackageType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DailyVipAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val prefs = UserPreferencesRepository(appContext)
                val enabled = prefs.vipNotificationsEnabled.first()
                if (!enabled) return@launch

                VipNotificationHelper.ensureChannels(appContext)

                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    VipNotificationHelper.scheduleDaily830Am(appContext)
                    return@launch
                }

                if (action == VipNotificationHelper.ACTION_DAILY_VIP_830) {
                    val database = AppDatabase.getInstance(appContext)
                    val repository = TipsRepository(
                        api = NetworkClient.espnApi,
                        dao = database.betTipDao()
                    )
                    repository.refreshDailySlate()

                    val todayKey = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                    val stored = repository.vipPackages.first()
                    val upcoming = repository.upcomingAndLiveTips.first()
                    val oddsFormat = prefs.oddsFormat.first()

                    val todayPackages = listOf(
                        VipPackageType.ODD_2_PLUS,
                        VipPackageType.ODD_4_PLUS,
                        VipPackageType.ODD_10_PLUS,
                        VipPackageType.OMEGA_30_PLUS
                    ).mapNotNull { tier ->
                        stored.firstOrNull { it.dateKey == todayKey && it.packageType == tier }
                            ?: stored.firstOrNull { it.packageType == tier }
                    }

                    val pendingPackage = VipPackageEngine.buildPendingPackage(
                        activeTickets = todayPackages,
                        upcomingTips = upcoming,
                        dateKey = todayKey,
                        dateLabel = "Active Queue"
                    )

                    VipNotificationHelper.notifyDailyRelease(
                        context = appContext,
                        tickets = todayPackages,
                        pendingTicket = pendingPackage,
                        oddsFormat = oddsFormat
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
