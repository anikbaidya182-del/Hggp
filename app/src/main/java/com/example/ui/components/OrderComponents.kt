package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.OrderStatus
import com.example.model.PaymentSettings
import com.example.model.ProjectType
import com.example.ui.theme.ApprovedGreen
import com.example.ui.theme.ApprovedGreenBg
import com.example.ui.theme.ApprovedGreenBgDark
import com.example.ui.theme.BkashPink
import com.example.ui.theme.BkashPinkSoft
import com.example.ui.theme.BkashPinkSoftDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PendingAmber
import com.example.ui.theme.PendingAmberBg
import com.example.ui.theme.PendingAmberBgDark
import com.example.ui.theme.RejectedRed
import com.example.ui.theme.RejectedRedBg
import com.example.ui.theme.RejectedRedBgDark
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun OrderStatusBadge(status: OrderStatus, modifier: Modifier = Modifier) {
    val isDark = isSystemInDarkTheme()
    val (bg, fg, icon, text) = when (status) {
        OrderStatus.APPROVED -> Quad(
            if (isDark) ApprovedGreenBgDark else ApprovedGreenBg,
            if (isDark) Color(0xFF6EE7B7) else ApprovedGreen,
            Icons.Rounded.CheckCircle,
            "অনুমোদিত ✅"
        )
        OrderStatus.PENDING -> Quad(
            if (isDark) PendingAmberBgDark else PendingAmberBg,
            if (isDark) Color(0xFFFCD34D) else PendingAmber,
            Icons.Rounded.Schedule,
            "অপেক্ষমাণ"
        )
        OrderStatus.REJECTED -> Quad(
            if (isDark) RejectedRedBgDark else RejectedRedBg,
            if (isDark) Color(0xFFFCA5A5) else RejectedRed,
            Icons.Rounded.Cancel,
            "বাতিল"
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = text,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun ProjectTypeChip(projectType: ProjectType, modifier: Modifier = Modifier) {
    val icon = when (projectType) {
        ProjectType.ANDROID_APP -> Icons.Rounded.PhoneAndroid
        ProjectType.WEBSITE -> Icons.Rounded.Language
        ProjectType.BOTH -> Icons.Rounded.Devices
    }
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = projectType.labelBn,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun BkashPaymentCard(
    settings: PaymentSettings?,
    isAdmin: Boolean,
    onConfigureClick: (() -> Unit)? = null,
    onCopyNumber: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val containerColor = if (isDark) BkashPinkSoftDark else BkashPinkSoft
    val accentColor = if (isDark) Color(0xFFF472B6) else BkashPink
    val number = settings?.bkashNumber?.takeIf { it.isNotBlank() }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = "bKash Payment",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "বিকাশ পেমেন্ট (bKash)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = accentColor
                        )
                        if (settings != null && number != null) {
                            Text(
                                text = "${settings.parsedAccountType.labelBn} অ্যাকাউন্ট",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (number != null) {
                    IconButton(
                        onClick = { onCopyNumber(number) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("copy_bkash_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "বিকাশ নম্বর কপি করুন",
                            tint = accentColor
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (number != null) {
                Text(
                    text = number,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = settings.instructions.takeIf { it.isNotBlank() }
                        ?: "উপরের নম্বরে Send Money করে নিচে সঠিক TrxID দিন",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "অ্যাডমিন এখনো বিকাশ নম্বর সেট করেননি।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isAdmin && onConfigureClick != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = onConfigureClick,
                        modifier = Modifier.testTag("configure_bkash_shortcut")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("এখনই বিকাশ নম্বর সেট করুন")
                    }
                }
            }
        }
    }
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val safeTs = timestamp ?: Timestamp.now()
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
    return formatter.format(safeTs.toDate())
}

fun formatBdt(amount: Long): String {
    val locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
    val formatted = NumberFormat.getNumberInstance(locale).format(amount)
    return "৳ $formatted"
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
