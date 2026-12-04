package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.BkashAccountType
import com.example.model.PaymentSettings
import com.example.model.SiteConfig

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminControlScreen(
    siteConfig: SiteConfig?,
    paymentSettings: PaymentSettings?,
    adminEmail: String?,
    isBusy: Boolean,
    onSaveSiteConfig: (Boolean, String, String) -> Unit,
    onSavePaymentSettings: (String, BkashAccountType, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ordersOpen by rememberSaveable { mutableStateOf(true) }
    var announcement by rememberSaveable { mutableStateOf("") }
    var supportContact by rememberSaveable { mutableStateOf("") }

    var bkashNumber by rememberSaveable { mutableStateOf("") }
    var accountType by rememberSaveable { mutableStateOf(BkashAccountType.PERSONAL) }
    var instructions by rememberSaveable { mutableStateOf("Send Money করে নিচে TrxID দিন") }

    LaunchedEffect(siteConfig) {
        if (siteConfig != null) {
            ordersOpen = siteConfig.ordersOpen
            announcement = siteConfig.announcement
            supportContact = siteConfig.supportContact
        }
    }

    LaunchedEffect(paymentSettings) {
        if (paymentSettings != null) {
            if (bkashNumber.isBlank()) bkashNumber = paymentSettings.bkashNumber
            accountType = paymentSettings.parsedAccountType
            if (paymentSettings.instructions.isNotBlank()) {
                instructions = paymentSettings.instructions
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                    Column {
                        Text(
                            text = "রিয়েল-টাইম কন্ট্রোল সেন্টার",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = adminEmail ?: "Verified Admin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Site / App Intake & Announcement Control
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "ওয়েবসাইট / অ্যাপ কন্ট্রোল",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ordersOpen) "অর্ডার গ্রহণ চালু আছে" else "অর্ডার গ্রহণ বন্ধ আছে",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (ordersOpen) {
                                        "কাস্টমাররা এখন নতুন অর্ডার দিতে পারবে"
                                    } else {
                                        "কাস্টমারদের অর্ডার ফর্ম সাময়িকভাবে বন্ধ থাকবে"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = ordersOpen,
                                onCheckedChange = { ordersOpen = it },
                                modifier = Modifier.testTag("orders_open_switch")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { if (it.length <= 300) announcement = it },
                        label = { Text("লাইভ নোটিশ / ঘোষণা (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: ২৪ ঘণ্টার মধ্যে ডেলিভারি শুরু হবে!") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.Campaign, contentDescription = null)
                        },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("announcement_input")
                    )

                    OutlinedTextField(
                        value = supportContact,
                        onValueChange = { if (it.length <= 80) supportContact = it },
                        label = { Text("সাপোর্ট নম্বর / হোয়াটসঅ্যাপ (ঐচ্ছিক)") },
                        placeholder = { Text("যেমন: WhatsApp: 017XXXXXXXX") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.SupportAgent, contentDescription = null)
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("support_contact_input")
                    )

                    Button(
                        onClick = { onSaveSiteConfig(ordersOpen, announcement, supportContact) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("save_site_control_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Save,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text("কন্ট্রোল সেটিংস সেভ করুন")
                    }
                }
            }

            // bKash Payment Settings
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "বিকাশ পেমেন্ট সেটিংস",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "এখানে সেভ করা নম্বরটি সব কাস্টমারের অর্ডার ফর্মে লাইভ দেখাবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = bkashNumber,
                        onValueChange = { input ->
                            bkashNumber = input.filter { it.isDigit() || it == '+' }.take(25)
                        },
                        label = { Text("বিকাশ নম্বর") },
                        placeholder = { Text("যেমন: 017XXXXXXXX") },
                        leadingIcon = {
                            Icon(imageVector = Icons.Rounded.AccountBalanceWallet, contentDescription = null)
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bkash_number_input")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "অ্যাকাউন্টের ধরন",
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BkashAccountType.entries.forEach { type ->
                                FilterChip(
                                    selected = accountType == type,
                                    onClick = { accountType = type },
                                    label = { Text(type.labelBn) },
                                    leadingIcon = if (accountType == type) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { if (it.length <= 300) instructions = it },
                        label = { Text("কাস্টমারের জন্য নির্দেশনা") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("bkash_instructions_input")
                    )

                    Button(
                        onClick = { onSavePaymentSettings(bkashNumber, accountType, instructions) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("save_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("বিকাশ নম্বর সেভ করুন")
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
