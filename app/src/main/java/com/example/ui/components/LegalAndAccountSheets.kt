package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.util.LocalDataCleaner

enum class LegalDocType(val title: String, val subtitle: String) {
    PRIVACY_POLICY("Privacy Policy", "How QuickBill protects and stores your data"),
    TERMS_OF_SERVICE("Terms of Service", "Usage terms, billing & homeowner document responsibility")
}

private data class LegalSection(
    val heading: String,
    val body: String
)

private val privacySections = listOf(
    LegalSection(
        heading = "1. Information You Provide",
        body = "QuickBill uses Google Sign-In to authenticate your account. We receive your Google display name, email address, and unique user ID solely to sync and protect your private workspace. Business details, quotes, invoices, leads, custom pricing packs, receipts, and mileage entries you create are stored securely under your own account."
    ),
    LegalSection(
        heading = "2. Cloud & On-Device Storage",
        body = "Your structured business records (profile, bids, invoices, leads, templates, expenses, and mileage trips) are stored in Google Firebase Firestore with strict owner-only access rules so no other user can read or modify them. Custom business logos, homeowner e-signatures, before/after jobsite photos, and generated PDF or CSV exports are stored locally in QuickBill's private app storage on your device and are only shared when you explicitly tap Share or Export."
    ),
    LegalSection(
        heading = "3. Permissions & Zero Ads",
        body = "QuickBill requests zero broad photo or storage permissions and uses the system Android Photo Picker when you choose logos or jobsite photos. QuickBill contains zero third-party advertising SDKs, zero ad tracking IDs, and never sells or rents your personal or client data."
    ),
    LegalSection(
        heading = "4. Subscriptions & Payments",
        body = "QuickBill Pro subscriptions are billed and processed securely by Google Play Billing. QuickBill does not collect, process, or store credit card or bank account details. You can manage or cancel your subscription anytime in Google Play Store settings."
    ),
    LegalSection(
        heading = "5. Deleting Your Account & Data",
        body = "You may permanently delete your QuickBill account at any time from Tools → Business & Subscription → Delete Account & Data. Confirming deletion immediately erases all cloud-synced records, wipes locally stored logos, signatures, photos, and exports, and deletes your Firebase authentication account. Active Google Play subscriptions must be canceled separately in Google Play Store settings."
    ),
    LegalSection(
        heading = "6. Contact & Updates",
        body = "If we update this Privacy Policy, the revised version will appear inside QuickBill before taking effect. For privacy questions or external deletion requests, contact the developer listed on the QuickBill Google Play Store listing."
    )
)

private val termsSections = listOf(
    LegalSection(
        heading = "1. Acceptance of Terms",
        body = "By signing in to and using QuickBill, you agree to these Terms of Service. QuickBill is provided as a mobile business utility for independent contractors, handymen, and home service professionals."
    ),
    LegalSection(
        heading = "2. Your Bids, Invoices & Tax Exports",
        body = "You are responsible for verifying the accuracy of your pricing, tax rates, deposit terms, contract wording, payment handles, and homeowner signatures before sending any quote or invoice. Mileage deduction estimates and tax-year CSV exports are bookkeeping aids only and do not constitute legal, tax, or accounting advice."
    ),
    LegalSection(
        heading = "3. QuickBill Pro Subscriptions",
        body = "Optional QuickBill Pro subscriptions (monthly or annual) unlock unlimited active documents and full business features via Google Play. Subscriptions automatically renew at the listed price unless canceled at least 24 hours before the end of the current billing period in Google Play Store → Payments & subscriptions. Refund requests are handled directly under Google Play's refund policies."
    ),
    LegalSection(
        heading = "4. Acceptable Use",
        body = "You agree not to misuse the service, attempt to access another user's account or data, or generate unlawful or fraudulent documents. We may suspend accounts involved in abuse or violations of these terms."
    ),
    LegalSection(
        heading = "5. Availability & Limitation of Liability",
        body = "QuickBill is provided \"as is\" without warranties of uninterrupted availability. Always keep backup copies of critical tax CSVs and signed PDFs. To the maximum extent permitted by law, QuickBill is not liable for indirect damages, lost profits, or disputes between you and your clients."
    ),
    LegalSection(
        heading = "6. Account Termination",
        body = "You may stop using QuickBill and permanently delete your account and saved data inside the app at any time. Deleting your account does not automatically cancel an active Google Play subscription."
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalInfoSheet(
    docType: LegalDocType,
    onDismiss: () -> Unit,
    onExternalUrlError: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val sections = if (docType == LegalDocType.PRIVACY_POLICY) privacySections else termsSections
    val externalUrl = when (docType) {
        LegalDocType.PRIVACY_POLICY -> stringResource(R.string.privacy_policy_url)
        LegalDocType.TERMS_OF_SERVICE -> stringResource(R.string.terms_of_service_url)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (docType == LegalDocType.PRIVACY_POLICY) {
                            Icons.Outlined.PrivacyTip
                        } else {
                            Icons.Outlined.Description
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(docType.title, style = MaterialTheme.typography.headlineSmall)
                    Text(
                        docType.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close ${docType.title}")
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Effective: December 2026 • Package: com.aistudio.quickbill.krmvtz",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            sections.forEach { section ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = section.heading,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = section.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (externalUrl.startsWith("https://")) {
                OutlinedButton(
                    onClick = {
                        LocalDataCleaner.openExternalUrl(context, externalUrl)
                            .onFailure { onExternalUrlError("Couldn't open browser link.") }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open Web Version")
                }
            }

            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("legal_sheet_done_button")
            ) {
                Text("Done")
            }
        }
    }
}

@Composable
fun DeleteAccountDialog(
    userEmail: String,
    isDeleting: Boolean,
    errorMessage: String?,
    onManageSubscription: () -> Unit,
    onDismiss: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    var confirmText by remember { mutableStateOf("") }
    val confirmed = confirmText.trim().equals("DELETE", ignoreCase = true)

    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        icon = {
            Icon(
                Icons.Outlined.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                "Delete Account & Data?",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (userEmail.isNotBlank()) {
                        "This will permanently erase QuickBill data for $userEmail:"
                    } else {
                        "This will permanently erase your QuickBill data:"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• All cloud-synced quotes, invoices, leads, custom packs, receipts, and mileage logs\n• Local business logo, e-signatures, before/after jobsite photos, and exported files\n• Your QuickBill sign-in account",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                "Subscriptions aren't auto-canceled",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            "If you subscribe to QuickBill Pro, cancel it in Google Play Store first to prevent future renewals.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        TextButton(
                            onClick = onManageSubscription,
                            enabled = !isDeleting,
                            modifier = Modifier.testTag("delete_dialog_manage_sub_button")
                        ) {
                            Text("Manage Play Subscription")
                        }
                    }
                }

                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    enabled = !isDeleting,
                    singleLine = true,
                    label = { Text("Type DELETE to confirm") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_account_confirm_input")
                )

                Text(
                    text = "Next, Google will ask you to re-verify your account before deleting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = confirmed && !isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("confirm_delete_account_button")
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onError,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Deleting…")
                } else {
                    Text("Delete Forever")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}
