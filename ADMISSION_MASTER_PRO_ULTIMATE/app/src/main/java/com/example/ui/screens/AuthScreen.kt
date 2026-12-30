package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.onGoogleSignInClicked
import com.example.data.local.RememberedStudent
import com.example.data.model.AppConstants
import com.example.ui.components.BrandWordmarkBadge
import com.example.ui.components.OrgLogoImage
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EnglishFontFamily
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldBurnished
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.ObsidianBlack

data class PendingRegistrationInfo(
    val fullName: String,
    val phone: String,
    val hscRoll: String,
    val hscReg: String
)

private fun validateStudentRegistration(
    fullName: String,
    phone: String,
    hscRoll: String,
    hscReg: String
): String? {
    val cleanPhone = phone.filter(Char::isDigit)
    return when {
        fullName.trim().length < 2 -> "অনুগ্রহ করে আপনার পূর্ণ নাম লিখুন।"
        cleanPhone.length < 10 -> "অনুগ্রহ করে সঠিক মোবাইল নাম্বার লিখুন (কমপক্ষে ১০ ডিজিট)।"
        hscRoll.filter(Char::isDigit).length < 4 -> "অনুগ্রহ করে আপনার সঠিক ইন্টারমিডিয়েট (HSC) রোল নম্বর লিখুন।"
        hscReg.filter(Char::isDigit).length < 4 -> "অনুগ্রহ করে আপনার সঠিক ইন্টারমিডিয়েট (HSC) রেজিস্ট্রেশন নম্বর লিখুন।"
        else -> null
    }
}

@Composable
fun AuthScreen(
    reasonMessage: String? = null,
    rememberedStudent: RememberedStudent? = null,
    onDismiss: (() -> Unit)? = null,
    onAuthSuccess: (PendingRegistrationInfo?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        lazy(LazyThreadSafetyMode.NONE) { CredentialManager.create(context) }
    }

    var isLoginMode by remember(rememberedStudent) { mutableStateOf(rememberedStudent != null) }

    var fullName by remember(rememberedStudent) { mutableStateOf(rememberedStudent?.fullName.orEmpty()) }
    var phone by remember(rememberedStudent) { mutableStateOf(rememberedStudent?.phone.orEmpty()) }
    var hscRoll by remember(rememberedStudent) { mutableStateOf(rememberedStudent?.hscRoll.orEmpty()) }
    var hscReg by remember(rememberedStudent) { mutableStateOf(rememberedStudent?.hscReg.orEmpty()) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(
            MidnightNavy,
            ObsidianBlack,
            Color(0xFF06080D)
        )
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ChampagneGold,
        unfocusedBorderColor = Color(0xFF28344E),
        focusedTextColor = CleanWhite,
        unfocusedTextColor = CleanWhite,
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = Color(0xFF9FAAC0),
        focusedLeadingIconColor = ChampagneGold,
        unfocusedLeadingIconColor = Color(0xFF7D8AA3),
        cursorColor = ChampagneGold
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        if (onDismiss != null) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .testTag("auth_dismiss_button")
            ) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "বন্ধ করুন",
                    tint = Color(0xFFFDF8EC)
                )
            }
        }

        AnimatedVisibility(
            visible = visible,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 12 })
        ) {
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
                        .size(116.dp)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    ChampagneGold.copy(alpha = 0.28f),
                                    BurgundyRoyal.copy(alpha = 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                ) {
                    OrgLogoImage(size = 86.dp)
                }
                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = ChampagneGold.copy(alpha = 0.14f),
                    border = BorderStroke(0.75.dp, ChampagneGold.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "ROYAL EDITION • 2026–27",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = EnglishFontFamily),
                        color = GoldBright,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))

                Text(
                    text = "ADMISSION MASTER PRO",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = EnglishFontFamily),
                    color = CleanWhite,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                BrandWordmarkBadge()
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, ChampagneGold, Color.Transparent)
                            )
                        )
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "${AppConstants.APP_NAME} • ${AppConstants.ORG_NAME}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ChampagneGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = AppConstants.ORG_TAGLINE,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF9FAAC0),
                    textAlign = TextAlign.Center
                )

                if (!reasonMessage.isNullOrBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        color = GoldBurnished.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = reasonMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFF0C8),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Surface(
                    color = Color(0xFF0F1522),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(18.dp)
                    ) {
                        // Returning Login vs New Registration mode switch
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = if (isLoginMode) GoldBright else Color(0xFF1F2837),
                                shape = RoundedCornerShape(12.dp),
                                onClick = { isLoginMode = true; errorMessage = null },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auth_mode_login_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "লগইন",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isLoginMode) Color(0xFF1F1400) else Color(0xFFCFD6E2),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                color = if (!isLoginMode) GoldBright else Color(0xFF1F2837),
                                shape = RoundedCornerShape(12.dp),
                                onClick = { isLoginMode = false; errorMessage = null },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("auth_mode_register_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "নতুন অ্যাকাউন্ট",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (!isLoginMode) Color(0xFF1F1400) else Color(0xFFCFD6E2),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (isLoginMode) {
                            Text(
                                text = "পুরোনো অ্যাকাউন্টে ফিরে যান",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFDF8EC),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "আগে একবার অ্যাকাউন্ট খুলে থাকলে সরাসরি আপনার সেই Gmail দিয়ে লগইন করুন—নাম, রোল ও রেজিস্ট্রেশন অটোমেটিক ফিরে আসবে।",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9EA7B6)
                            )
                            if (rememberedStudent != null) {
                                Surface(
                                    color = Color(0xFF1C2636),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, GoldBright.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(14.dp)
                                    ) {
                                        Text(
                                            text = "সংরক্ষিত অ্যাকাউন্ট",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldBright,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (rememberedStudent.fullName.isNotBlank()) {
                                            Text(
                                                text = rememberedStudent.fullName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color(0xFFFDF8EC),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "HSC রোল: ${rememberedStudent.hscRoll} • রেজি.: ${rememberedStudent.hscReg}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFCFD6E2)
                                        )
                                        if (rememberedStudent.email.isNotBlank()) {
                                            Text(
                                                text = rememberedStudent.email,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF9EA7B6)
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "শিক্ষার্থী রেজিস্ট্রেশন",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFDF8EC),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "নতুন অ্যাকাউন্ট করতে নাম, মোবাইল নাম্বার, ইন্টারমিডিয়েট (HSC) রোল, রেজিস্ট্রেশন নম্বর এবং ফোনের Gmail দিন।",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF9EA7B6)
                            )

                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it; errorMessage = null },
                                label = { Text("পূর্ণ নাম *") },
                                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_name_input")
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15)
                                    errorMessage = null
                                },
                                label = { Text("মোবাইল নাম্বার *") },
                                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_phone_input")
                            )

                            OutlinedTextField(
                                value = hscRoll,
                                onValueChange = {
                                    hscRoll = it.filter(Char::isDigit).take(12)
                                    errorMessage = null
                                },
                                label = { Text("HSC (ইন্টারমিডিয়েট) রোল নম্বর *") },
                                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_hsc_roll_input")
                            )

                            OutlinedTextField(
                                value = hscReg,
                                onValueChange = {
                                    hscReg = it.filter(Char::isDigit).take(15)
                                    errorMessage = null
                                },
                                label = { Text("HSC (ইন্টারমিডিয়েট) রেজিস্ট্রেশন নম্বর *") },
                                leadingIcon = { Icon(Icons.Outlined.Numbers, contentDescription = null) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_hsc_reg_input")
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                if (errorMessage != null) {
                    Surface(
                        color = Color(0xFF56181F),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE05A66).copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFFD8DC),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        val pending = if (isLoginMode) {
                            null
                        } else {
                            val validationErr = validateStudentRegistration(fullName, phone, hscRoll, hscReg)
                            if (validationErr != null) {
                                errorMessage = validationErr
                                return@Button
                            }
                            PendingRegistrationInfo(
                                fullName = fullName.trim(),
                                phone = phone.trim(),
                                hscRoll = hscRoll.trim(),
                                hscReg = hscReg.trim()
                            )
                        }
                        errorMessage = null
                        isLoading = true

                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager.value,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess(pending)
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldBright,
                        contentColor = Color(0xFF1F1400)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = Color(0xFF1F1400),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("সাইন ইন হচ্ছে...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Gmail নির্বাচন করে লগইন করুন",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "সবগুলো ঘর পূরণ করে বাটনে ট্যাপ করলে আপনার ফোনের Gmail একাউন্ট বাছাই করে নিরাপদভাবে প্রবেশ করতে পারবেন।",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF7D8798),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun HscProfileCompletionScreen(
    initialName: String,
    initialPhone: String,
    initialHscRoll: String,
    initialHscReg: String,
    userEmail: String,
    onSubmit: (PendingRegistrationInfo) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(initialName) { mutableStateOf(initialName) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var hscRoll by remember(initialHscRoll) { mutableStateOf(initialHscRoll) }
    var hscReg by remember(initialHscReg) { mutableStateOf(initialHscReg) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val bgBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF0A0D12), Color(0xFF141B26), Color(0xFF0E141C))
    )

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = GoldBright,
        unfocusedBorderColor = Color(0xFF334055),
        focusedTextColor = Color(0xFFFDF8EC),
        unfocusedTextColor = Color(0xFFFDF8EC),
        focusedLabelColor = GoldBright,
        unfocusedLabelColor = Color(0xFF9EA7B6),
        focusedLeadingIconColor = GoldBright,
        unfocusedLeadingIconColor = Color(0xFF8B95A5),
        cursorColor = GoldBright
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp)
        ) {
            OrgLogoImage(size = 76.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "শিক্ষার্থী তথ্য সম্পূর্ণ করুন",
                style = MaterialTheme.typography.headlineSmall,
                color = Color(0xFFFDF8EC),
                fontWeight = FontWeight.Bold
            )
            if (userEmail.isNotBlank()) {
                Text(
                    text = userEmail,
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldBright
                )
            }
            Spacer(Modifier.height(16.dp))

            Surface(
                color = Color(0xFF151C28),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF283244)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = "অ্যাপে প্রবেশ করতে আপনার ইন্টারমিডিয়েট (HSC) রোল, রেজিস্ট্রেশন নম্বর ও মোবাইল নাম্বার প্রদান করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9EA7B6)
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it; errorMessage = null },
                        label = { Text("পূর্ণ নাম *") },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("complete_name_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15)
                            errorMessage = null
                        },
                        label = { Text("মোবাইল নাম্বার *") },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("complete_phone_input")
                    )
                    OutlinedTextField(
                        value = hscRoll,
                        onValueChange = {
                            hscRoll = it.filter(Char::isDigit).take(12)
                            errorMessage = null
                        },
                        label = { Text("HSC (ইন্টারমিডিয়েট) রোল নম্বর *") },
                        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("complete_hsc_roll_input")
                    )
                    OutlinedTextField(
                        value = hscReg,
                        onValueChange = {
                            hscReg = it.filter(Char::isDigit).take(15)
                            errorMessage = null
                        },
                        label = { Text("HSC (ইন্টারমিডিয়েট) রেজিস্ট্রেশন নম্বর *") },
                        leadingIcon = { Icon(Icons.Outlined.Numbers, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("complete_hsc_reg_input")
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFB4AB),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(Modifier.height(18.dp))
            Button(
                onClick = {
                    val err = validateStudentRegistration(fullName, phone, hscRoll, hscReg)
                    if (err != null) {
                        errorMessage = err
                        return@Button
                    }
                    onSubmit(
                        PendingRegistrationInfo(
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            hscRoll = hscRoll.trim(),
                            hscReg = hscReg.trim()
                        )
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = GoldBright,
                    contentColor = Color(0xFF1F1400)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("complete_profile_submit_btn")
            ) {
                Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("সংরক্ষণ করে প্রবেশ করুন", fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onSignOut) {
                Text("অন্য Gmail একাউন্ট দিয়ে লগইন করুন", color = Color(0xFFB5BDC9))
            }
        }
    }
}
