package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.OddsFormat
import com.example.model.VipPackageStatus
import com.example.model.VipPackageTicket
import com.example.model.formatOdds
import java.util.Calendar

object VipNotificationHelper {

    const val CHANNEL_VIP_DAILY = "vip_daily_830_release"
    const val CHANNEL_VIP_FINISHING = "vip_finishing_settlements"
    const val ACTION_DAILY_VIP_830 = "com.example.action.DAILY_VIP_830"
    const val EXTRA_OPEN_ROUTE = "extra_open_route"
    const val ROUTE_VIP_EXTRA = "vip"

    private const val NOTIFICATION_ID_DAILY_RELEASE = 8301
    private const val NOTIFICATION_ID_FINISHING = 8302
    private const val REQUEST_CODE_DAILY_ALARM = 8300

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val dailyChannel = NotificationChannel(
            CHANNEL_VIP_DAILY,
            "VIP Daily 8:30 AM Tickets",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily 8:30 AM release alerts for ODD2+, ODD4+, ODD10+, OMEGA30+, and Pending VIP packages."
        }

        val finishingChannel = NotificationChannel(
            CHANNEL_VIP_FINISHING,
            "VIP Finishing & Settled Updates",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when finishing VIP matches settle as WON or LOST."
        }

        manager.createNotificationChannel(dailyChannel)
        manager.createNotificationChannel(finishingChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun computeNext830AmMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 8)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun scheduleDaily830Am(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildAlarmPendingIntent(context)
        val triggerAt = computeNext830AmMillis()
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            triggerAt,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    fun cancelDaily830Am(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildAlarmPendingIntent(context))
    }

    @SuppressLint("MissingPermission")
    fun notifyDailyRelease(
        context: Context,
        tickets: List<VipPackageTicket>,
        pendingTicket: VipPackageTicket?,
        oddsFormat: OddsFormat = OddsFormat.DECIMAL
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val allLines = buildList {
            tickets.forEach { t ->
                val oddsStr = if (t.combinedOdds > 0.0) t.combinedOdds.formatOdds(oddsFormat) else "--"
                add("${t.packageType.shortCode}: ${t.legs.size} legs ($oddsStr) · ${t.status.label}")
            }
            if (pendingTicket != null && pendingTicket.legs.isNotEmpty()) {
                add("PENDING: ${pendingTicket.legs.size} upcoming/live selection(s)")
            }
        }

        val summaryLine = if (allLines.isEmpty()) {
            "Today's 8:30 AM VIP packages are ready on SurePick."
        } else {
            allLines.joinToString("\n")
        }

        val contentIntent = buildOpenVipIntent(context)

        val notification = NotificationCompat.Builder(context, CHANNEL_VIP_DAILY)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle("SurePick VIP · 8:30 AM Daily Tickets Out")
            .setContentText("One daily ticket ready across ODD2+, ODD4+, ODD10+, OMEGA30+ & PENDING")
            .setStyle(NotificationCompat.BigTextStyle().bigText(summaryLine))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_DAILY_RELEASE, notification)
        return true
    }

    @SuppressLint("MissingPermission")
    fun notifyFinishingUpdate(
        context: Context,
        settledTickets: List<VipPackageTicket>,
        newlySettledMatchCount: Int
    ): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false
        if (newlySettledMatchCount <= 0 && settledTickets.isEmpty()) return false

        val wonTickets = settledTickets.count { it.status == VipPackageStatus.WON }
        val statusSummary = settledTickets.joinToString("\n") { ticket ->
            "${ticket.packageType.shortCode}: ${ticket.status.label} (${ticket.wonLegsCount}/${ticket.legs.size} legs won)"
        }.ifBlank {
            "$newlySettledMatchCount match(es) just finished and updated your VIP packages."
        }

        val title = if (wonTickets > 0) {
            "VIP Finishing Update · $wonTickets Package(s) WON"
        } else {
            "VIP Finishing Now · $newlySettledMatchCount Match(es) Settled"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_VIP_FINISHING)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText("Tap to check settled VIP tickets & remaining PENDING legs.")
            .setStyle(NotificationCompat.BigTextStyle().bigText(statusSummary))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(buildOpenVipIntent(context))
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_FINISHING, notification)
        return true
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyVipAlarmReceiver::class.java).apply {
            action = ACTION_DAILY_VIP_830
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildOpenVipIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_ROUTE, ROUTE_VIP_EXTRA)
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_DAILY_ALARM + 1,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
