package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.VipPackageEngine
import com.example.model.MatchStatus
import com.example.model.OddsFormat
import com.example.model.TipOutcome
import com.example.model.VipPackageLeg
import com.example.model.VipPackageStatus
import com.example.model.VipPackageTicket
import com.example.model.VipPackageType
import com.example.model.formatOdds
import com.example.notifications.VipNotificationHelper
import com.example.ui.SurePickUiState
import com.example.ui.components.TeamCrest
import com.example.ui.components.openCustomerCareWhatsApp
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralLoss
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline

private fun shareTextToMembers(context: Context, subject: String, body: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    val chooser = Intent.createChooser(sendIntent, subject).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(chooser) }
}

@Composable
fun VipPackagesScreen(
    state: SurePickUiState,
    onSelectFilter: (VipPackageType?) -> Unit,
    onRegeneratePackage: (VipPackageType) -> Unit,
    onLegClick: (String) -> Unit,
    onRefreshSlate: () -> Unit,
    onOpenCustomerCare: () -> Unit,
    onToggleVipAlerts: (Boolean) -> Unit,
    onSendVipAlertNow: () -> Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var alertFeedback by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember { mutableStateOf(VipNotificationHelper.hasNotificationPermission(context)) }
    var pendingAlertAction by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || VipNotificationHelper.hasNotificationPermission(context)
        if (granted) {
            onToggleVipAlerts(true)
            if (pendingAlertAction) {
                pendingAlertAction = false
                val sent = onSendVipAlertNow()
                alertFeedback = if (sent) "8:30 AM VIP notification sent" else "Unable to post notification"
            } else {
                alertFeedback = "8:30 AM daily & finishing alerts enabled"
            }
        } else {
            pendingAlertAction = false
            onToggleVipAlerts(false)
            alertFeedback = context.getString(R.string.vip_permission_needed)
        }
    }

    val allActiveCards = buildList {
        addAll(state.activeVipPackages)
        state.pendingVipPackage?.let { pending ->
            if (pending.legs.isNotEmpty() || state.activeVipPackages.isNotEmpty() || state.selectedVipFilter == VipPackageType.PENDING) {
                add(pending)
            }
        }
    }

    val displayedCards = if (state.selectedVipFilter == null) {
        allActiveCards
    } else {
        allActiveCards.filter { it.packageType == state.selectedVipFilter }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (state.isInitialLoading && allActiveCards.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = GoldBright)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Building VIP Packages...",
                    style = MaterialTheme.typography.titleMedium,
                    color = IceText
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.isRefreshing) {
                    item {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(99.dp)),
                            color = GoldBright,
                            trackColor = TurfCardElevated
                        )
                    }
                }

                item(key = "vip_hero") {
                    VipHeroCard(
                        activeCount = state.activeVipPackages.size,
                        pendingCount = state.pendingVipPackage?.legs?.size ?: 0,
                        onContactVipDesk = {
                            val opened = openCustomerCareWhatsApp(context, "SurePick VIP Packages")
                            if (!opened) onOpenCustomerCare()
                        }
                    )
                }

                item(key = "vip_daily_alerts_card") {
                    VipDailyAlertsCard(
                        alertsEnabled = state.vipNotificationsEnabled && hasPermission,
                        feedback = alertFeedback,
                        onToggleAlerts = { enabled ->
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !VipNotificationHelper.hasNotificationPermission(context)
                            ) {
                                pendingAlertAction = false
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onToggleVipAlerts(enabled)
                                alertFeedback = if (enabled) {
                                    "8:30 AM daily & finishing alerts active"
                                } else {
                                    "Daily VIP alerts paused"
                                }
                            }
                        },
                        onAlertNow = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !VipNotificationHelper.hasNotificationPermission(context)
                            ) {
                                pendingAlertAction = true
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = onSendVipAlertNow()
                                alertFeedback = if (sent) {
                                    "8:30 AM VIP notification sent"
                                } else {
                                    "Notification permission required"
                                }
                            }
                        },
                        onSendAllVip = {
                            val message = VipPackageEngine.formatDailyReleaseDigestMessage(
                                tickets = state.activeVipPackages,
                                pendingTicket = state.pendingVipPackage,
                                oddsFormat = state.oddsFormat
                            )
                            shareTextToMembers(
                                context = context,
                                subject = "SurePick VIP 8:30 AM Daily Tickets",
                                body = message
                            )
                        }
                    )
                }

                item(key = "vip_filter_chips") {
                    VipFilterChipRow(
                        selected = state.selectedVipFilter,
                        onSelect = onSelectFilter
                    )
                }

                if (displayedCards.isEmpty()) {
                    item(key = "vip_empty") {
                        VipEmptyStateCard(
                            selectedFilter = state.selectedVipFilter,
                            onResetFilter = { onSelectFilter(null) },
                            onRefreshSlate = onRefreshSlate
                        )
                    }
                } else {
                    items(
                        items = displayedCards,
                        key = { "${it.id}_${it.packageType.name}" }
                    ) { ticket ->
                        VipPackageCard(
                            ticket = ticket,
                            oddsFormat = state.oddsFormat,
                            onRegenerate = { onRegeneratePackage(ticket.packageType) },
                            onLegClick = onLegClick,
                            onSendTicket = {
                                val body = VipPackageEngine.formatSingleTicketMessage(
                                    ticket = ticket,
                                    oddsFormat = state.oddsFormat
                                )
                                shareTextToMembers(
                                    context = context,
                                    subject = "SurePick ${ticket.packageType.displayTitle}",
                                    body = body
                                )
                            },
                            onJoinVip = {
                                val opened = openCustomerCareWhatsApp(context, ticket.packageType.displayTitle)
                                if (!opened) onOpenCustomerCare()
                            }
                        )
                    }
                }

                if (state.settledVipPackages.isNotEmpty() && state.selectedVipFilter != VipPackageType.PENDING) {
                    item(key = "vip_settled_header") {
                        Text(
                            text = "RECENT SETTLED VIP ARCHIVE (${state.settledVipPackages.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedSlate
                        )
                    }

                    val filteredSettled = state.settledVipPackages.filter {
                        state.selectedVipFilter == null || it.packageType == state.selectedVipFilter
                    }
                    items(
                        items = filteredSettled,
                        key = { "settled_${it.id}" }
                    ) { ticket ->
                        VipPackageCard(
                            ticket = ticket,
                            oddsFormat = state.oddsFormat,
                            onRegenerate = { onRegeneratePackage(ticket.packageType) },
                            onLegClick = onLegClick,
                            onSendTicket = {
                                val body = VipPackageEngine.formatSingleTicketMessage(
                                    ticket = ticket,
                                    oddsFormat = state.oddsFormat
                                )
                                shareTextToMembers(
                                    context = context,
                                    subject = "SurePick ${ticket.packageType.displayTitle}",
                                    body = body
                                )
                            },
                            onJoinVip = {
                                val opened = openCustomerCareWhatsApp(context, ticket.packageType.displayTitle)
                                if (!opened) onOpenCustomerCare()
                            },
                            isArchive = true
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipHeroCard(
    activeCount: Int,
    pendingCount: Int,
    onContactVipDesk: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = TurfCard,
        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(
                        GoldContainer.copy(alpha = 0.45f),
                        TurfCard
                    )
                )
            )
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = GoldContainer,
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "VIP PACKAGES",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = "$activeCount Active · $pendingCount Pending",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright
                    )
                }

                Text(
                    text = stringResource(R.string.vip_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = IceText,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.vip_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                Button(
                    onClick = onContactVipDesk,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("vip_hero_whatsapp_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = TurfMidnight
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "VIP Desk on WhatsApp (0749396000)",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun VipFilterChipRow(
    selected: VipPackageType?,
    onSelect: (VipPackageType?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val allSelected = selected == null
        FilterChip(
            selected = allSelected,
            onClick = { onSelect(null) },
            modifier = Modifier.testTag("vip_filter_all"),
            label = { Text("All Packages") },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldContainer,
                selectedLabelColor = GoldBright,
                containerColor = TurfCard,
                labelColor = MutedSlate
            ),
            border = FilterChipDefaults.filterChipBorder(
                enabled = true,
                selected = allSelected,
                borderColor = TurfOutline,
                selectedBorderColor = GoldBright
            )
        )

        VipPackageType.entries.forEach { pkg ->
            val isSelected = selected == pkg
            val selectedBg = if (pkg == VipPackageType.PENDING) GoldContainer else EmeraldContainer
            val selectedFg = if (pkg == VipPackageType.PENDING) GoldBright else EmeraldBright
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(pkg) },
                modifier = Modifier.testTag("vip_filter_${pkg.name.lowercase()}"),
                label = { Text(pkg.shortCode) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = selectedBg,
                    selectedLabelColor = selectedFg,
                    containerColor = TurfCard,
                    labelColor = MutedSlate
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = TurfOutline,
                    selectedBorderColor = selectedFg
                )
            )
        }
    }
}

@Composable
private fun VipDailyAlertsCard(
    alertsEnabled: Boolean,
    feedback: String?,
    onToggleAlerts: (Boolean) -> Unit,
    onAlertNow: () -> Unit,
    onSendAllVip: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.vip_daily_schedule_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldBright,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Switch(
                    checked = alertsEnabled,
                    onCheckedChange = onToggleAlerts,
                    modifier = Modifier.testTag("vip_alerts_switch"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = TurfMidnight,
                        checkedTrackColor = EmeraldBright,
                        uncheckedThumbColor = MutedSlate,
                        uncheckedTrackColor = TurfCardElevated
                    )
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (alertsEnabled) {
                        Icons.Filled.NotificationsActive
                    } else {
                        Icons.Filled.NotificationsOff
                    },
                    contentDescription = null,
                    tint = if (alertsEnabled) EmeraldBright else MutedSlate,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.vip_alerts_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = IceText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.vip_alerts_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }

            feedback?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright,
                    modifier = Modifier.testTag("vip_alert_feedback_text")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onAlertNow,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vip_alert_now_button"),
                    border = BorderStroke(1.dp, TurfOutline)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.vip_notify_now), color = IceText)
                }

                Button(
                    onClick = onSendAllVip,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vip_send_all_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmeraldBright,
                        contentColor = TurfMidnight
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.vip_send_all_members),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun VipPackageCard(
    ticket: VipPackageTicket,
    oddsFormat: OddsFormat,
    onRegenerate: () -> Unit,
    onLegClick: (String) -> Unit,
    onSendTicket: () -> Unit,
    onJoinVip: () -> Unit,
    isArchive: Boolean = false
) {
    val accent = when (ticket.packageType) {
        VipPackageType.ODD_2_PLUS -> EmeraldBright
        VipPackageType.ODD_4_PLUS -> GoldBright
        VipPackageType.ODD_10_PLUS -> GoldBright
        VipPackageType.OMEGA_30_PLUS -> GoldBright
        VipPackageType.PENDING -> GoldBright
    }

    val (statusLabel, statusBg, statusFg) = when (ticket.status) {
        VipPackageStatus.WON -> Triple("WON", EmeraldContainer, EmeraldBright)
        VipPackageStatus.LOST -> Triple("LOST", CoralContainer, CoralLoss)
        VipPackageStatus.PENDING -> Triple("PENDING", GoldContainer, GoldBright)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vip_card_${ticket.packageType.name.lowercase()}"),
        shape = MaterialTheme.shapes.large,
        color = TurfCard,
        border = BorderStroke(1.dp, accent.copy(alpha = if (isArchive) 0.25f else 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (accent == GoldBright) GoldContainer else EmeraldContainer,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = if (ticket.packageType == VipPackageType.PENDING) {
                                Icons.Filled.Schedule
                            } else {
                                Icons.Filled.WorkspacePremium
                            },
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = ticket.packageType.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = IceText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ticket.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(99.dp),
                        color = statusBg,
                        border = BorderStroke(1.dp, statusFg.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onSendTicket,
                        modifier = Modifier.testTag("vip_share_${ticket.packageType.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = stringResource(R.string.vip_send_ticket),
                            tint = EmeraldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = ticket.packageType.description,
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VipMetricTile(
                    label = if (ticket.packageType == VipPackageType.PENDING) "ACCUMULATED" else "TOTAL ODDS",
                    value = if (ticket.combinedOdds > 0.0) {
                        ticket.combinedOdds.formatOdds(oddsFormat)
                    } else {
                        "--"
                    },
                    valueColor = accent,
                    modifier = Modifier.weight(1f)
                )
                VipMetricTile(
                    label = "AVG CONFIDENCE",
                    value = "${ticket.avgConfidencePct}%",
                    valueColor = EmeraldBright,
                    modifier = Modifier.weight(1f)
                )
                VipMetricTile(
                    label = "SELECTIONS",
                    value = if (ticket.packageType == VipPackageType.PENDING) {
                        "${ticket.pendingLegsCount} Pending"
                    } else {
                        "${ticket.legs.size} Legs"
                    },
                    valueColor = IceText,
                    modifier = Modifier.weight(1f)
                )
            }

            if (ticket.legs.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TurfCardElevated,
                    border = BorderStroke(1.dp, TurfOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = ticket.analysisSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ticket.legs.forEach { leg ->
                        VipLegRow(
                            leg = leg,
                            oddsFormat = oddsFormat,
                            onClick = { onLegClick(leg.tipId) }
                        )
                    }
                }
            }

            if (!isArchive) {
                HorizontalDivider(color = TurfOutline)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRegenerate,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("vip_refresh_${ticket.packageType.name.lowercase()}"),
                        border = BorderStroke(1.dp, TurfOutline)
                    ) {
                        Icon(
                            imageVector = if (ticket.packageType == VipPackageType.PENDING) {
                                Icons.Filled.Sync
                            } else {
                                Icons.Filled.Autorenew
                            },
                            contentDescription = null,
                            tint = IceText,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (ticket.packageType == VipPackageType.PENDING) "Sync Live" else "New Slip",
                            color = IceText
                        )
                    }

                    Button(
                        onClick = onJoinVip,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("vip_join_${ticket.packageType.name.lowercase()}"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (accent == GoldBright) GoldBright else EmeraldBright,
                            contentColor = TurfMidnight
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Chat,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.vip_whatsapp_cta),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipMetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = TurfCardElevated,
        border = BorderStroke(1.dp, TurfOutline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSlate,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VipLegRow(
    leg: VipPackageLeg,
    oddsFormat: OddsFormat,
    onClick: () -> Unit
) {
    val (outcomeIcon, outcomeBg, outcomeFg) = when (leg.outcome) {
        TipOutcome.WON -> Triple(Icons.Filled.CheckCircle, EmeraldContainer, EmeraldBright)
        TipOutcome.LOST -> Triple(Icons.Filled.Cancel, CoralContainer, CoralLoss)
        TipOutcome.PENDING -> Triple(Icons.Filled.Schedule, GoldContainer, GoldBright)
    }

    val scheduleLabel = if (leg.matchStatus == MatchStatus.LIVE && !leg.clockDisplay.isNullOrBlank()) {
        "LIVE · ${leg.clockDisplay}"
    } else {
        leg.kickoffDisplay
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("vip_leg_${leg.tipId}"),
        shape = RoundedCornerShape(12.dp),
        color = TurfCardElevated,
        border = BorderStroke(1.dp, TurfOutline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TeamCrest(logoUrl = leg.homeLogo, abbreviation = leg.homeAbbr, size = 30.dp)

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${leg.homeTeam} vs ${leg.awayTeam}",
                    style = MaterialTheme.typography.titleSmall,
                    color = IceText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${leg.leagueName} · $scheduleLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = EmeraldContainer
                    ) {
                        Text(
                            text = "${leg.marketType.shortLabel}: ${leg.pickLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldBright,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = "${leg.confidencePct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = leg.decimalOdds.formatOdds(oddsFormat),
                    style = MaterialTheme.typography.titleSmall,
                    color = GoldBright,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = outcomeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = outcomeIcon,
                            contentDescription = leg.outcome.name,
                            tint = outcomeFg,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = leg.outcome.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = outcomeFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VipEmptyStateCard(
    selectedFilter: VipPackageType?,
    onResetFilter: () -> Unit,
    onRefreshSlate: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = TurfCard,
        border = BorderStroke(1.dp, TurfOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = if (selectedFilter != null) {
                    "No ${selectedFilter.displayTitle} Active Yet"
                } else {
                    "No VIP Packages Built Yet"
                },
                style = MaterialTheme.typography.titleMedium,
                color = IceText,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Sync the daily football slate to generate ODD2+, ODD4+, ODD10+, OMEGA30+, and Pending VIP tickets.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (selectedFilter != null) {
                    OutlinedButton(
                        onClick = onResetFilter,
                        modifier = Modifier.heightIn(min = 48.dp),
                        border = BorderStroke(1.dp, TurfOutline)
                    ) {
                        Text("Show All", color = IceText)
                    }
                }
                Button(
                    onClick = onRefreshSlate,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("vip_sync_empty_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = TurfMidnight
                    )
                ) {
                    Text("Sync Slate")
                }
            }
        }
    }
}
