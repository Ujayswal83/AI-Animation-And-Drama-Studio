package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.core.AppCheckDiagnostics
import com.example.core.AppCheckTokenStatus
import com.example.core.CrashReportStore
import com.example.core.refreshAppCheckToken
import com.example.core.tr
import com.example.ui.theme.StudioAmber
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioError
import com.example.ui.theme.StudioSuccess
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FirebaseDiagnosticsSheet(
    onDismiss: () -> Unit,
    onToast: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val diag by AppCheckDiagnostics.state.collectAsStateWithLifecycle()
    val crash by CrashReportStore.lastCrash.collectAsStateWithLifecycle()
    val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()

    val statusColor = when (diag.status) {
        AppCheckTokenStatus.OK -> StudioSuccess
        AppCheckTokenStatus.ERROR -> StudioError
        AppCheckTokenStatus.CHECKING -> StudioAmber
        AppCheckTokenStatus.UNKNOWN -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val statusText = when (diag.status) {
        AppCheckTokenStatus.OK -> tr("টোকেন সক্রিয়", "Token Active")
        AppCheckTokenStatus.ERROR -> tr("টোকেন সমস্যা", "Token Error")
        AppCheckTokenStatus.CHECKING -> tr("যাচাই হচ্ছে...", "Checking...")
        AppCheckTokenStatus.UNKNOWN -> tr("অজানা", "Unknown")
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Security, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(26.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Firebase ও ক্র্যাশ ডায়াগনস্টিকস", "Firebase & Crash Diagnostics"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr("App Check টোকেন, অথ ও এরর লগ", "App Check token, auth & error log"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StudioPillBadge(text = statusText, color = statusColor)
            }

            // Firebase App Check Status Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = if (diag.status == AppCheckTokenStatus.OK) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "App Check • ${diag.providerMode}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                    Text(
                        text = "Project: ${diag.projectId.ifBlank { "gen-lang-client-0643707400" }} • Build: ${if (BuildConfig.DEBUG) "DEBUG" else "RELEASE"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Auth: ${authUser?.email ?: tr("সাইন-ইন করা হয়নি", "Signed out")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (diag.lastError.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioError.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = diag.lastError,
                                style = MaterialTheme.typography.bodySmall,
                                color = StudioError,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (BuildConfig.DEBUG && diag.storedDebugSecret.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = StudioAmber.copy(alpha = 0.10f),
                            border = BorderStroke(1.dp, StudioAmber.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Key, contentDescription = null, tint = StudioAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = AppCheckDiagnostics.maskedSecret(diag.storedDebugSecret),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = StudioAmber,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(diag.storedDebugSecret))
                                        onToast("Debug token copied!")
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("diag_copy_debug_token_btn")
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("কপি", "Copy"))
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { refreshAppCheckToken(context, forceRefresh = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioCyan, contentColor = Color.Black),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("diag_refresh_token_btn")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("App Check টোকেন রিফ্রেশ করুন", "Refresh App Check Token"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            // Last Crash / Non-fatal Error Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, if (crash.hasCrash) StudioError.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.BugReport,
                            contentDescription = null,
                            tint = if (crash.hasCrash) StudioError else StudioSuccess,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (crash.hasCrash) tr("সর্বশেষ এরর / ক্র্যাশ রিপোর্ট", "Last Error / Crash Report") else tr("কোনো ক্র্যাশ লগ নেই", "No Crash Recorded"),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (crash.hasCrash) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFF0A0D15),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = crash.formattedText().take(900),
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                color = Color(0xFFE5E7EB),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(crash.formattedText()))
                                    onToast("Crash report copied!")
                                },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diag_copy_crash_btn")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("রিপোর্ট কপি", "Copy Log"))
                            }
                            OutlinedButton(
                                onClick = { CrashReportStore.clear(context) },
                                border = BorderStroke(1.dp, StudioError.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("diag_clear_crash_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = StudioError, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(tr("মুছুন", "Clear"), color = StudioError)
                            }
                        }
                    } else {
                        Text(
                            text = tr("সর্বশেষ সেশনে কোনো ক্র্যাশ ধরা পড়েনি।", "No crashes or unhandled exceptions recorded."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}
