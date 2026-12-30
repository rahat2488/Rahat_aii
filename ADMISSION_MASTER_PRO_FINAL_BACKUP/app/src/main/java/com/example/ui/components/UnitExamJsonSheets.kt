package com.example.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Question
import com.example.data.model.Subject
import com.example.data.model.VaultCategory
import com.example.data.model.VaultFile
import com.example.data.parser.ImportParseResult
import com.example.data.parser.ImportParsers
import com.example.ui.theme.BurgundyRoyal
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.CleanWhite
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ObsidianBlack

private val SIMPLE_JSON_FORMAT_SAMPLE = """
{
  "sections": [
    {
      "section": "বাংলা",
      "subject": "BANGLA",
      "questions": [
        {
          "text": "চর্যাপদের প্রথম পদকর্তা কে?",
          "options": ["লুইপা", "কাহ্নপা", "ভুসুকুপা", "শবরপা"],
          "correctIndex": 0,
          "explanation": "চর্যাপদের প্রথম পদটি রচনা করেন লুইপা।",
          "topic": "প্রাচীন যুগ",
          "difficulty": "EASY",
          "source": "DU B"
        }
      ]
    }
  ]
}
""".trimIndent()

@Composable
fun UnitExamJsonGuideCard(
    defaultUnitCode: String?,
    onOpenPasteDialog: () -> Unit,
    onOpenCustomPromptDialog: () -> Unit,
    onCopyPromptCommand: (unitCode: String) -> Unit,
    onCopyTemplate: (unitCode: String) -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = true
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val activeUnit = defaultUnitCode ?: "B"

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, ChampagneGold.copy(alpha = 0.55f)),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("unit_exam_json_guide_card")
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MidnightNavy,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.DataObject,
                            contentDescription = null,
                            tint = ChampagneGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JSON পেস্ট, কমান্ড ও ডিলিট কন্ট্রোল",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "সব নির্দেশনা, AI কমান্ড ও ম্যানেজমেন্ট এই পেজেই",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("json_guide_toggle_btn")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "সংক্ষিপ্ত করুন" else "বিস্তারিত দেখুন"
                    )
                }
            }

            // Always-accessible Primary Action Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onOpenPasteDialog,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ChampagneGold,
                        contentColor = MidnightNavy
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("open_unit_json_paste_btn")
                ) {
                    Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON পেস্ট ও সেভ", fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onCopyPromptCommand(activeUnit) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quick_copy_ai_cmd_btn")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("কমান্ড কপি", maxLines = 1)
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Quick command chips row
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        OutlinedButton(
                            onClick = { onCopyPromptCommand("B") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("copy_cmd_b_btn")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("B ইউনিট AI কমান্ড", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onCopyPromptCommand("D") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("copy_cmd_d_btn")
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("D ইউনিট AI কমান্ড", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onCopyTemplate(activeUnit) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("copy_json_template_btn")
                        ) {
                            Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("JSON টেমপ্লেট কপি", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenCustomPromptDialog,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("open_custom_prompt_btn")
                        ) {
                            Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("কমান্ড কাস্টমাইজ", maxLines = 1)
                        }
                    }

                    // Step-by-step Paste Directions
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldDeep.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, EmeraldDeep.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "JSON পেস্ট করার নির্দেশনা (ধাপে ধাপে)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldDeep
                            )
                            GuideBullet("১. উপরের 'B ইউনিট AI কমান্ড' অথবা 'D ইউনিট AI কমান্ড' বাটনে চাপ দিয়ে কমান্ড কপি করুন।")
                            GuideBullet("২. ChatGPT / Gemini / Claude-এ আপনার প্রশ্ন/PDF আপলোড করে কপি করা কমান্ডটি পেস্ট করে পাঠান।")
                            GuideBullet("৩. AI যে সম্পূর্ণ JSON আউটপুট দেবে (```json ছাড়া বা সহ) সেটি এক ক্লিকে কপি করুন।")
                            GuideBullet("৪. এই পেজের 'JSON পেস্ট ও সেভ' বাটনে চাপুন → ইউনিট (B/D), দিন (১–২২) ও ধরন (QB / MT) বেছে নিন → JSON পেস্ট করে 'যাচাই করুন' ও 'ফোল্ডারে সেভ করুন' চাপুন।")
                            GuideBullet("৫. correctIndex অবশ্যই 0 (ক), 1 (খ), 2 (গ), অথবা 3 (ঘ) হতে হবে এবং options এ ঠিক ৪টি অপশন থাকতে হবে।")
                        }
                    }

                    // Step-by-step Delete Directions
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BurgundyRoyal.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, BurgundyRoyal.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = "JSON ডিলিট করার নির্দেশনা",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = BurgundyRoyal
                            )
                            GuideBullet("• সম্পূর্ণ JSON সেট ডিলিট: ইউনিট → দিন ফোল্ডারে ঢুকে নির্দিষ্ট সেট কার্ডের লাল ডিলিট (🗑) আইকনে চাপুন এবং নিশ্চিত করুন। ওই সেট ও এর সব প্রশ্ন মুছে যাবে।")
                            GuideBullet("• একটি নির্দিষ্ট প্রশ্ন ডিলিট: সেট কার্ডের 'প্রশ্ন দেখুন ও ডিলিট' বাটনে চাপুন → যে প্রশ্নটি ভুল বা বাদ দিতে চান তার পাশের লাল ডিলিট আইকনে চাপুন।")
                            GuideBullet("• পুরো দিনের সব JSON ডিলিট: দিন ফোল্ডারের উপরের 'দিনের সব ডিলিট' বাটনে চাপলে ওই দিনের সব সেট ও প্রশ্ন একসাথে মুছে যাবে।")
                            GuideBullet("• পুরনো সেট আপডেট/বদল: 'JSON পেস্ট ও সেভ' ডায়ালগে 'বিদ্যমান ফাইল প্রতিস্থাপন করুন' চালু করলে পুরনো JSON মুছে নতুন JSON বসে যাবে।")
                        }
                    }

                    // Sample JSON Command Structure
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBlack,
                        border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "সঠিক JSON ফরম্যাট উদাহরণ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { onCopyTemplate(activeUnit) },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        Icons.Outlined.ContentCopy,
                                        contentDescription = null,
                                        tint = ChampagneGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("কপি", color = ChampagneGold, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = SIMPLE_JSON_FORMAT_SAMPLE,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp,
                                    color = CleanWhite.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideBullet(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
fun UnitExamJsonPasteDialog(
    initialUnitCode: String,
    initialDay: Int,
    initialSlotCode: String = "qb1",
    initialReplaceFileId: String? = null,
    existingFilesInUnitDay: (unitCode: String, day: Int) -> List<VaultFile>,
    isAdmin: Boolean,
    onCopyPromptCommand: (unitCode: String, dayNumber: Int, slotCode: String) -> Unit,
    onSave: (
        unitCode: String,
        dayNumber: Int,
        slotCode: String,
        category: VaultCategory,
        title: String,
        rawJson: String,
        replaceFileId: String?,
        publishOrg: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var unitCode by remember { mutableStateOf(if (initialUnitCode == "D") "D" else "B") }
    var dayNumber by remember { mutableIntStateOf(if (initialDay in 1..22) initialDay else 1) }
    var slotCode by remember {
        mutableStateOf(
            initialSlotCode.lowercase().takeIf { it in setOf("qb1", "qb2", "mt1", "mt2") } ?: "qb1"
        )
    }
    val category = if (slotCode.startsWith("mt")) VaultCategory.MODEL_TEST else VaultCategory.QUESTION_BANK
    var title by remember {
        mutableStateOf(defaultSlotTitle(unitCode, dayNumber, slotCode))
    }
    var titleEditedManually by remember { mutableStateOf(false) }
    var rawJson by remember { mutableStateOf("") }
    var replaceFileId by remember { mutableStateOf<String?>(initialReplaceFileId) }
    var publishOrg by remember { mutableStateOf(false) }
    var parsePreview by remember { mutableStateOf<ImportParseResult?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val matchingFiles = remember(unitCode, dayNumber) {
        existingFilesInUnitDay(unitCode, dayNumber)
    }

    fun refreshAutoTitle(u: String, d: Int, s: String) {
        if (!titleEditedManually) {
            title = defaultSlotTitle(u, d, s)
        }
    }

    Dialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.5f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 760.dp)
                .testTag("unit_json_paste_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Surface(color = MidnightNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "JSON পেস্ট ও সরাসরি সেভ",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CleanWhite
                            )
                            Text(
                                text = "ইউনিট B/D → দিন ১–২২ ফোল্ডারে প্রশ্নপত্র যুক্ত করুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                        IconButton(
                            onClick = { if (!isSaving) onDismiss() },
                            modifier = Modifier.testTag("unit_json_paste_close_btn")
                        ) {
                            Icon(Icons.Outlined.Clear, contentDescription = "বন্ধ করুন", tint = CleanWhite)
                        }
                    }
                }

                // Scrollable Body
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    // Unit Selection
                    Text("১. ইউনিট নির্বাচন করুন", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = unitCode == "B",
                            onClick = {
                                unitCode = "B"
                                replaceFileId = null
                                refreshAutoTitle("B", dayNumber, slotCode)
                            },
                            label = { Text("বি ইউনিট (B Unit)") },
                            modifier = Modifier.height(48.dp).testTag("paste_select_unit_b")
                        )
                        FilterChip(
                            selected = unitCode == "D",
                            onClick = {
                                unitCode = "D"
                                replaceFileId = null
                                refreshAutoTitle("D", dayNumber, slotCode)
                            },
                            label = { Text("ডি ইউনিট (D Unit)") },
                            modifier = Modifier.height(48.dp).testTag("paste_select_unit_d")
                        )
                    }

                    // 4-Slot Folder Selection (QB-1, QB-2, MT-1, MT-2)
                    Text("২. ফোল্ডার স্লট নির্বাচন করুন (৪টি)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        listOf(
                            "qb1" to "প্রশ্নব্যাংক ১ (QB-1)",
                            "qb2" to "প্রশ্নব্যাংক ২ (QB-2)",
                            "mt1" to "মডেল টেস্ট ১ (MT-1)",
                            "mt2" to "মডেল টেস্ট ২ (MT-2)"
                        ).forEach { (code, label) ->
                            FilterChip(
                                selected = slotCode == code,
                                onClick = {
                                    slotCode = code
                                    replaceFileId = null
                                    refreshAutoTitle(unitCode, dayNumber, code)
                                },
                                label = { Text(label) },
                                modifier = Modifier.height(48.dp).testTag("paste_select_slot_$code")
                            )
                        }
                    }

                    // Day 1..22 Selector
                    Text("৩. দিন নির্বাচন করুন (১–২২)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        (1..22).forEach { d ->
                            FilterChip(
                                selected = dayNumber == d,
                                onClick = {
                                    dayNumber = d
                                    replaceFileId = null
                                    refreshAutoTitle(unitCode, d, slotCode)
                                },
                                label = { Text("দিন $d") },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }

                    // Title Input
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            titleEditedManually = true
                        },
                        label = { Text("সেটের নাম (টাইটেল)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("unit_json_title_input")
                    )

                    // Optional Replace Existing File
                    if (matchingFiles.isNotEmpty()) {
                        Text(
                            text = "দিন $dayNumber-এ বিদ্যমান ফাইল প্রতিস্থাপন (ঐচ্ছিক)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = replaceFileId == null,
                                onClick = { replaceFileId = null },
                                label = { Text("নতুন হিসেবে যোগ") },
                                modifier = Modifier.height(48.dp)
                            )
                            matchingFiles.forEach { file ->
                                FilterChip(
                                    selected = replaceFileId == file.id,
                                    onClick = { replaceFileId = file.id },
                                    label = {
                                        Text(
                                            text = "বদল: ${file.title.ifBlank { file.fileName }.take(18)}",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }

                    if (isAdmin) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "সব শিক্ষার্থীর জন্য প্রকাশ (Admin Org)",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Switch(checked = publishOrg, onCheckedChange = { publishOrg = it })
                        }
                    }

                    // Quick Helper Buttons for JSON Box
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val pasted = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                if (pasted.isNotBlank()) {
                                    rawJson = pasted
                                    parsePreview = null
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp).testTag("paste_from_clipboard_btn")
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("পেস্ট", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                rawJson = buildJsonTemplateOnly(isUnitD = unitCode == "D", multiPdfMode = false)
                                parsePreview = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("টেমপ্লেট বসাও", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onCopyPromptCommand(unitCode, dayNumber, slotCode) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("AI কমান্ড কপি", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                rawJson = ""
                                parsePreview = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ক্লিয়ার", maxLines = 1)
                        }
                    }

                    // JSON Text Area
                    OutlinedTextField(
                        value = rawJson,
                        onValueChange = {
                            rawJson = it
                            parsePreview = null
                        },
                        label = { Text("৪. এখানে JSON কোড পেস্ট করুন") },
                        placeholder = { Text("{ \"sections\": [ ... ] } অথবা [ { \"text\": ... } ]") },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        minLines = 7,
                        maxLines = 12,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unit_json_paste_input")
                    )

                    // Parse / Verify Button
                    OutlinedButton(
                        onClick = {
                            parsePreview = ImportParsers.parseJson(
                                content = rawJson,
                                defaultSubject = Subject.MIXED,
                                defaultDay = dayNumber,
                                existingFingerprints = emptySet()
                            )
                        },
                        enabled = rawJson.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unit_json_validate_btn")
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("JSON যাচাই করুন (Parse Preview)")
                    }

                    // Live Parse Result Preview
                    parsePreview?.let { result ->
                        val ok = result.drafts.isNotEmpty()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (ok) EmeraldDeep.copy(alpha = 0.1f) else BurgundyRoyal.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, if (ok) EmeraldBright.copy(alpha = 0.6f) else BurgundyRoyal.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (ok) Icons.Outlined.CheckCircle else Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = if (ok) EmeraldDeep else BurgundyRoyal,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (ok) {
                                            "বৈধ প্রশ্ন পাওয়া গেছে: ${result.drafts.size}টি • ত্রুটি: ${result.errorsBn.size}টি"
                                        } else {
                                            "কোনো বৈধ প্রশ্ন পাওয়া যায়নি • ত্রুটি: ${result.errorsBn.size}টি"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ok) EmeraldDeep else BurgundyRoyal
                                    )
                                }
                                result.drafts.take(3).forEachIndexed { idx, d ->
                                    Text(
                                        text = "${idx + 1}. ${d.text.take(80)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                result.errorsBn.take(3).forEach { err ->
                                    Text(
                                        text = "⚠ $err",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BurgundyRoyal
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Save Bar
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    OutlinedButton(
                        onClick = { if (!isSaving) onDismiss() },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("বাতিল")
                    }
                    Button(
                        onClick = {
                            if (rawJson.isBlank() || isSaving) return@Button
                            isSaving = true
                            onSave(
                                unitCode,
                                dayNumber,
                                slotCode,
                                category,
                                title.ifBlank { defaultSlotTitle(unitCode, dayNumber, slotCode) },
                                rawJson,
                                replaceFileId,
                                publishOrg
                            ) { success ->
                                isSaving = false
                                if (success) onDismiss()
                            }
                        },
                        enabled = rawJson.isNotBlank() && !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ChampagneGold,
                            contentColor = MidnightNavy
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("unit_json_save_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MidnightNavy,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("সেভ হচ্ছে...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("ফোল্ডারে সেভ করুন", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

private fun defaultSlotTitle(unitCode: String, dayNumber: Int, slotCode: String): String {
    val unitLabel = if (unitCode == "D") "ডি ইউনিট" else "বি ইউনিট"
    val slotLabel = when (slotCode.lowercase()) {
        "qb1" -> "প্রশ্নব্যাংক ১"
        "qb2" -> "প্রশ্নব্যাংক ২"
        "mt1" -> "মডেল টেস্ট ১"
        "mt2" -> "মডেল টেস্ট ২"
        else -> "প্রশ্নব্যাংক ১"
    }
    return "$unitLabel • দিন $dayNumber — $slotLabel"
}

@Composable
fun UnitExamQuestionsManageDialog(
    file: VaultFile,
    questions: List<Question>,
    onCopyAllJson: () -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onDeleteEntireFile: () -> Unit,
    onDismiss: () -> Unit
) {
    var pendingDeleteQuestion by remember { mutableStateOf<Question?>(null) }
    var confirmDeleteAllFile by remember { mutableStateOf(false) }

    pendingDeleteQuestion?.let { q ->
        AlertDialog(
            onDismissRequest = { pendingDeleteQuestion = null },
            title = { Text("প্রশ্নটি ডিলিট করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = q.text.take(160),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteQuestion(q.id)
                        pendingDeleteQuestion = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BurgundyRoyal, contentColor = CleanWhite),
                    modifier = Modifier.testTag("confirm_delete_single_q_btn")
                ) {
                    Text("হ্যাঁ, ডিলিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteQuestion = null }) {
                    Text("না")
                }
            }
        )
    }

    if (confirmDeleteAllFile) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAllFile = false },
            title = { Text("সম্পূর্ণ JSON সেট ডিলিট করবেন?", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "\"${file.title.ifBlank { file.fileName }}\" এবং এর ভেতরের ${questions.size}টি প্রশ্ন স্থায়ীভাবে মুছে যাবে।",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteAllFile = false
                        onDeleteEntireFile()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BurgundyRoyal, contentColor = CleanWhite),
                    modifier = Modifier.testTag("confirm_delete_full_file_in_mgr_btn")
                ) {
                    Text("সব ডিলিট করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAllFile = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ChampagneGold.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 720.dp)
                .testTag("unit_questions_manage_dialog")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(color = MidnightNavy, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.title.ifBlank { file.fileName },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CleanWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "মোট ${questions.size}টি প্রশ্ন • যেকোনো প্রশ্ন আলাদা ডিলিট করুন",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChampagneGold
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Clear, contentDescription = "বন্ধ করুন", tint = CleanWhite)
                        }
                    }
                }

                // Action Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyAllJson,
                        enabled = questions.isNotEmpty(),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("JSON কপি", maxLines = 1)
                    }
                    Button(
                        onClick = { confirmDeleteAllFile = true },
                        colors = ButtonDefaults.buttonColors(containerColor = BurgundyRoyal, contentColor = CleanWhite),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("mgr_delete_entire_set_btn")
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("পুরো সেট ডিলিট", maxLines = 1)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                if (questions.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp)
                    ) {
                        Text(
                            text = "এই সেটে কোনো প্রশ্ন নেই।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        itemsIndexed(questions, key = { _, q -> q.id }) { idx, q ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${idx + 1}. ${q.text}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val correctLabel = q.options().getOrNull(q.correctIndex.toInt()).orEmpty()
                                        if (correctLabel.isNotBlank()) {
                                            Text(
                                                text = "সঠিক: $correctLabel • ${q.subject}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldDeep
                                            )
                                        }
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteQuestion = q },
                                        modifier = Modifier.testTag("mgr_delete_q_${q.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "প্রশ্নটি ডিলিট করুন",
                                            tint = BurgundyRoyal
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
