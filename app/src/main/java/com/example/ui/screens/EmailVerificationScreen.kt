package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldBright
import com.example.ui.theme.MonoFontFamily
import com.example.ui.viewmodel.EmailVerificationUiState

@Composable
fun EmailVerificationScreen(
    email: String,
    isVerified: Boolean,
    state: EmailVerificationUiState,
    isMandatoryGate: Boolean,
    onSendVerificationEmail: () -> Unit,
    onCheckVerified: () -> Unit,
    onDismiss: () -> Unit,
    onSignOut: () -> Unit
) {
    if (!isMandatoryGate) {
        BackHandler { onDismiss() }
    }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF0A0D12), Color(0xFF141B26), Color(0xFF0E141C))
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        if (!isMandatoryGate) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .testTag("email_verify_back_btn")
            ) {
                Icon(
                    Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "ফিরে যান",
                    tint = Color(0xFFFDF8EC)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            if (isVerified) {
                                listOf(Color(0xFF22C55E).copy(alpha = 0.28f), Color(0xFF16A34A).copy(alpha = 0.16f))
                            } else {
                                listOf(GoldBright.copy(alpha = 0.28f), Color(0xFF2563EB).copy(alpha = 0.2f))
                            }
                        )
                    )
            ) {
                Icon(
                    imageVector = if (isVerified) Icons.Outlined.MarkEmailRead else Icons.Outlined.MarkEmailUnread,
                    contentDescription = null,
                    tint = if (isVerified) Color(0xFF4ADE80) else GoldBright,
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = if (isVerified) "ইমেইল ভেরিফাইড ✓" else "ইমেইল ভেরিফিকেশন",
                style = MaterialTheme.typography.headlineSmall,
                color = Color(0xFFFDF8EC),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = email.ifBlank { "আপনার ইমেইল ঠিকানা" },
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
                color = if (isVerified) Color(0xFF86EFAC) else GoldBright,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isVerified) {
                    "এই ইমেইল ঠিকানাটি আপনার নিজের অ্যাকাউন্ট হিসেবে সফলভাবে যাচাইকৃত আছে।"
                } else {
                    "আপনি নিজের ইমেইল দিয়ে অ্যাকাউন্ট করেছেন তা নিশ্চিত করতে আপনার ইমেইলে একটি ভেরিফিকেশন মেসেজ যাবে। মেসেজটির লিংকে ক্লিক করে ভেরিফাই করুন।"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF9EA7B6),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))

            Surface(
                color = Color(0xFF151C28),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, Color(0xFF283244)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(20.dp)
                ) {
                    if (isVerified) {
                        Surface(
                            color = Color(0xFF0E2F1E),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = Color(0xFF4ADE80))
                                Column {
                                    Text(
                                        text = "ইমেইল যাচাই সম্পন্ন!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFFD9FFE6),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "আপনার অ্যাকাউন্টটি সম্পূর্ণ নিরাপদ ও ভেরিফাইড।",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFA7F3D0)
                                    )
                                }
                            }
                        }

                        if (!isMandatoryGate) {
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldBright,
                                    contentColor = Color(0xFF1F1400)
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("email_verify_done_btn")
                            ) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("অ্যাপে ফিরুন", fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Surface(
                            color = Color(0xFF1B2434),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, Color(0xFF334155)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(14.dp)
                            ) {
                                Text(
                                    text = "সহজ ২ ধাপ:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = GoldBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "১. নিচের 'ভেরিফিকেশন মেসেজ পাঠান' বাটনে ট্যাপ করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                                Text(
                                    text = "২. আপনার Gmail ইনবক্স বা স্প্যাম ফোল্ডার থেকে লিংকে ক্লিক করে ফিরে এসে 'ভেরিফাই চেক করুন' ট্যাপ করুন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE2E8F0)
                                )
                            }
                        }

                        if (!state.statusMessage.isNullOrBlank()) {
                            Surface(
                                color = Color(0xFF0E2F1E),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFF4ADE80).copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD9FFE6),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        if (!state.errorMessage.isNullOrBlank()) {
                            Surface(
                                color = Color(0xFF56181F),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0xFFE05A66).copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = state.errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFFD8DC),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onSendVerificationEmail,
                            enabled = !state.isSending && state.cooldownSeconds == 0,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldBright,
                                contentColor = Color(0xFF1F1400)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("email_verify_send_btn")
                        ) {
                            if (state.isSending) {
                                CircularProgressIndicator(
                                    color = Color(0xFF1F1400),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("মেসেজ পাঠানো হচ্ছে...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        state.cooldownSeconds > 0 -> "পুনরায় পাঠান (${state.cooldownSeconds}s)"
                                        state.linkSent -> "পুনরায় ভেরিফিকেশন মেসেজ পাঠান"
                                        else -> "ইমেইলে ভেরিফিকেশন মেসেজ পাঠান"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onCheckVerified,
                            enabled = !state.isChecking,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("email_verify_check_btn")
                        ) {
                            if (state.isChecking) {
                                CircularProgressIndicator(
                                    color = GoldBright,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("যাচাই করা হচ্ছে...", color = GoldBright, fontWeight = FontWeight.SemiBold)
                            } else {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("ভেরিফাই চেক করুন", color = GoldBright, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            if (isMandatoryGate) {
                TextButton(
                    onClick = onSignOut,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("অন্য Gmail একাউন্ট দিয়ে লগইন করুন", color = Color(0xFFB5BDC9))
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("বন্ধ করুন", color = Color(0xFFB5BDC9))
                }
            }
        }
    }
}
