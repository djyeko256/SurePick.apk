package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.IceText
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.TurfCard
import com.example.ui.theme.TurfCardElevated
import com.example.ui.theme.TurfMidnight
import com.example.ui.theme.TurfOutline

const val CUSTOMER_CARE_DISPLAY_NUMBER = "0749396000"
const val CUSTOMER_CARE_WA_NUMBER = "256749396000"

fun openCustomerCareWhatsApp(context: Context, packageName: String? = null): Boolean {
    val rawMessage = if (packageName.isNullOrBlank()) {
        "Hello SurePick Customer Care, I need assistance."
    } else {
        "Hello SurePick VIP Desk, I would like access to $packageName."
    }
    val message = Uri.encode(rawMessage)
    val waUri = Uri.parse("https://wa.me/$CUSTOMER_CARE_WA_NUMBER?text=$message")
    val intent = Intent(Intent.ACTION_VIEW, waUri).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrElse {
        copyCustomerCareNumber(context)
        false
    }
}

fun dialCustomerCareNumber(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$CUSTOMER_CARE_DISPLAY_NUMBER")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
        context.startActivity(intent)
        true
    }.getOrElse {
        copyCustomerCareNumber(context)
        false
    }
}

fun copyCustomerCareNumber(context: Context) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(
        ClipData.newPlainText("SurePick Customer Care", CUSTOMER_CARE_DISPLAY_NUMBER)
    )
}

@Composable
fun CustomerCareCard(
    onOpenSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("customer_care_card")
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onOpenSheet),
        shape = RoundedCornerShape(14.dp),
        color = TurfCard,
        border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = stringResource(R.string.customer_care_title),
                        tint = EmeraldBright,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.customer_care_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = IceText,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "WhatsApp: $CUSTOMER_CARE_DISPLAY_NUMBER",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldBright
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = {
                    val opened = openCustomerCareWhatsApp(context)
                    if (!opened) {
                        onOpenSheet()
                    }
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("customer_care_whatsapp_quick_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBright,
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
                    text = "WhatsApp",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCareSheet(
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val copiedText = stringResource(R.string.customer_care_copied)
    val noWhatsAppText = stringResource(R.string.customer_care_no_whatsapp)
    val noDialerText = stringResource(R.string.customer_care_no_dialer)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TurfCard,
        contentColor = IceText
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldContainer,
                    border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.SupportAgent,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.customer_care_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = IceText
                    )
                    Text(
                        text = stringResource(R.string.customer_care_whatsapp_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.customer_care_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TurfCardElevated,
                border = BorderStroke(1.dp, TurfOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "WHATSAPP NUMBER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.customer_care_whatsapp_number),
                            style = MaterialTheme.typography.headlineSmall,
                            color = IceText,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("customer_care_number_text")
                        )
                    }

                    IconButton(
                        onClick = {
                            copyCustomerCareNumber(context)
                            statusMessage = copiedText
                        },
                        modifier = Modifier.testTag("customer_care_copy_button")
                    ) {
                        Icon(
                            imageVector = if (statusMessage == copiedText) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = stringResource(R.string.customer_care_copy),
                            tint = EmeraldBright
                        )
                    }
                }
            }

            statusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = EmeraldBright,
                    modifier = Modifier.testTag("customer_care_status_text")
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val opened = openCustomerCareWhatsApp(context)
                    if (!opened) {
                        statusMessage = noWhatsAppText
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("customer_care_whatsapp_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldBright,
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
                    text = stringResource(R.string.customer_care_chat_whatsapp),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    val opened = dialCustomerCareNumber(context)
                    if (!opened) {
                        statusMessage = noDialerText
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("customer_care_call_button"),
                border = BorderStroke(1.dp, TurfOutline)
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    tint = IceText,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.customer_care_call),
                    style = MaterialTheme.typography.labelLarge,
                    color = IceText
                )
            }
        }
    }
}
