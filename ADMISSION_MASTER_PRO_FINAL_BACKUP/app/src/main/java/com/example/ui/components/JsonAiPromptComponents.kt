package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Question
import com.example.data.parser.ImportParsers
import com.example.ui.theme.MonoFontFamily

enum class PromptDistributionPreset(
    val labelBn: String,
    val banglaCount: Int?,
    val englishCount: Int?,
    val gkCount: Int?,
    val analyticalCount: Int? = null,
    val mathCount: Int? = null,
    val economicsCount: Int? = null,
    val isUnitD: Boolean = false
) {
    PDF_EXACT("PDF অনুযায়ী হুবহু (মোট ১০০)", null, null, null),
    UNIT_B_100("B ইউনিট (৩০/৩০/৪০)", 30, 30, 40),
    UNIT_D_100(
        labelBn = "D ইউনিট (১০০ + ঐচ্ছিক)",
        banglaCount = 30,
        englishCount = 30,
        gkCount = 20,
        analyticalCount = 20,
        mathCount = 20,
        economicsCount = 20,
        isUnitD = true
    ),
    EQUAL_40("৪০ / ৪০ / ৪০", 40, 40, 40),
    CUSTOM("নিজে ঠিক করুন", null, null, null)
}

fun buildJsonTemplateOnly(
    isUnitD: Boolean = false,
    multiPdfMode: Boolean = true
): String {
    val dUnitSections = if (isUnitD) """
    {
      "section": "বিশ্লেষণ দক্ষতা",
      "subject": "MIXED",
      "questions": [
        {
          "sectionNumber": 1,
          "text": "সম্পূর্ণ বিশ্লেষণ দক্ষতার প্রশ্নটি হুবহু লিখবে...",
          "options": ["অপশন ক", "অপশন খ", "অপশন গ", "অপশন ঘ"],
          "correctIndex": 0,
          "explanation": "সংক্ষিপ্ত ও সঠিক বাংলা ব্যাখ্যা।",
          "topic": "Analytical Ability",
          "difficulty": "MEDIUM",
          "source": "D ইউনিট মডেল টেস্ট"
        }
      ]
    },
    {
      "section": "সাধারণ জ্ঞান",
      "subject": "GK",
      "elective": true,
      "questions": [
        {
          "sectionNumber": 1,
          "elective": true,
          "text": "বাংলাদেশের সংবিধান কার্যকর হয় কোন তারিখে?",
          "options": ["১৬ ডিসেম্বর ১৯৭২", "৪ নভেম্বর ১৯৭২", "২৬ মার্চ ১৯৭২", "১৭ এপ্রিল ১৯৭১"],
          "correctIndex": 0,
          "explanation": "১৯৭২ সালের ১৬ ডিসেম্বর সংবিধান কার্যকর হয়।",
          "topic": "সংবিধান",
          "difficulty": "EASY",
          "source": "D ইউনিট মডেল টেস্ট"
        }
      ]
    },
    {
      "section": "গণিত",
      "subject": "MIXED",
      "elective": true,
      "questions": [
        {
          "sectionNumber": 1,
          "elective": true,
          "text": "যদি x + 1/x = 3 হয়, তবে x² + 1/x² = কত?",
          "options": ["7", "9", "11", "5"],
          "correctIndex": 0,
          "explanation": "(x + 1/x)² - 2 = 9 - 2 = 7।",
          "topic": "বীজগণিত",
          "difficulty": "MEDIUM",
          "source": "D ইউনিট মডেল টেস্ট"
        }
      ]
    },
    {
      "section": "অর্থনীতি",
      "subject": "MIXED",
      "elective": true,
      "questions": [
        {
          "sectionNumber": 1,
          "elective": true,
          "text": "চাহিদা বিধির মূল শর্ত কোনটি?",
          "options": ["অন্যান্য অবস্থা অপরিবর্তিত থাকা", "দাম ও চাহিদা একই দিকে যাওয়া", "জোগান শূন্য হওয়া", "আয় স্থির না থাকা"],
          "correctIndex": 0,
          "explanation": "দাম বাড়লে চাহিদা কমে এবং কমলে বাড়ে—অন্যান্য অবস্থা অপরিবর্তিত থাকলে।",
          "topic": "চাহিদা ও জোগান",
          "difficulty": "MEDIUM",
          "source": "D ইউনিট মডেল টেস্ট"
        }
      ]
    }""" else """
    {
      "section": "সাধারণ জ্ঞান",
      "subject": "GK",
      "questions": [
        {
          "sectionNumber": 1,
          "text": "বাংলাদেশের সংবিধান কার্যকর হয় কোন তারিখে?",
          "options": ["১৬ ডিসেম্বর ১৯৭২", "৪ নভেম্বর ১৯৭২", "২৬ মার্চ ১৯৭২", "১৭ এপ্রিল ১৯৭১"],
          "correctIndex": 0,
          "explanation": "১৯৭২ সালের ১৬ ডিসেম্বর সংবিধান কার্যকর হয়।",
          "topic": "সংবিধান",
          "difficulty": "EASY",
          "source": "মডেল টেস্ট / PDF নাম"
        }
      ]
    }"""

    val unitCode = if (isUnitD) "D" else "B"
    val singlePaper = """{
  "title": "PDF-এর আসল নাম / মডেল টেস্ট নং",
  "fileName": "slot_d1_${unitCode.lowercase()}_qb1__paper_1.pdf",
  "unit": "$unitCode",
  "dayNumber": 1,
  "setType": "QB",
  "randomMixCompatible": true,
  "sections": [
    {
      "section": "বাংলা",
      "subject": "BANGLA",
      "questions": [
        {
          "sectionNumber": 1,
          "text": "নিচের <u>রেখাঙ্কিত</u> শব্দটি কোন কারক?",
          "options": ["কর্তৃকারক", "কর্মকারক", "করণকারক", "অপাদানকারক"],
          "correctIndex": 0,
          "explanation": "ক্রিয়া সম্পাদনকারীকে কর্তৃকারক বলে।",
          "topic": "কারক",
          "difficulty": "MEDIUM",
          "source": "মডেল টেস্ট / PDF নাম"
        },
        {
          "sectionNumber": 2,
          "passageGroup": "bn_p1",
          "passagePosition": "before",
          "passageTitle": "নিচের উদ্দীপকটি পড়ে ২-৩ নং প্রশ্নের উত্তর দাও:",
          "passage": "এখানে সম্পূর্ণ উদ্দীপকটি <u>আন্ডারলাইন</u>, কমা (,) ও দাঁড়ি (।) সহ হুবহু থাকবে।",
          "text": "উদ্দীপকের আলোকে নিচের কোনটি সঠিক?",
          "options": ["প্রথম অপশন", "দ্বিতীয় অপশন", "তৃতীয় অপশন", "চতুর্থ অপশন"],
          "correctIndex": 1,
          "explanation": "উদ্দীপক অনুযায়ী সঠিক কারণ।",
          "topic": "অনুচ্ছেদ",
          "difficulty": "MEDIUM",
          "source": "মডেল টেস্ট / PDF নাম"
        }
      ]
    },
    {
      "section": "ইংরেজি",
      "subject": "ENGLISH",
      "questions": [
        {
          "sectionNumber": 1,
          "passageGroup": "en_p1",
          "passagePosition": "after",
          "passageTitle": "Read the following passage carefully:",
          "passage": "If the passage appears <u>after the question</u> in the PDF, keep passagePosition as \"after\" with every comma, semicolon; and dash — intact.",
          "text": "What does the <u>underlined phrase</u> mean in the passage?",
          "options": ["Option A", "Option B", "Option C", "Option D"],
          "correctIndex": 2,
          "explanation": "📌 তোমার রুলস PDF থেকে কমন: [টপিক/রুল নং/পৃষ্ঠা] — নিয়মটির সংক্ষিপ্ত ব্যাখ্যা। (আর কমন না পড়লে: 'ℹ️ তোমার রুলস বা মেমোরাইজিং PDF-এ সরাসরি কমন আসেনি।' লিখে নিজে থেকে বিস্তারিত বাংলা ব্যাখ্যা।)",
          "topic": "Reading Passage",
          "difficulty": "MEDIUM",
          "source": "মডেল টেস্ট / PDF নাম"
        }
      ]
    },
$dUnitSections
  ]
}"""

    return if (multiPdfMode) {
        val indented = singlePaper.lines().joinToString("\n") { "    $it" }
        """{
  "batch": [
$indented
  ]
}"""
    } else {
        singlePaper
    }
}

fun buildPdfToJsonAiPromptBn(
    banglaCount: Int? = null,
    englishCount: Int? = null,
    gkCount: Int? = null,
    analyticalCount: Int? = null,
    mathCount: Int? = null,
    economicsCount: Int? = null,
    isUnitD: Boolean = false,
    multiPdfMode: Boolean = true,
    customExtraRules: String = ""
): String {
    val hasCustomCounts = listOf(banglaCount, englishCount, gkCount, analyticalCount, mathCount, economicsCount)
        .any { it != null && it > 0 }

    val multiPdfRule = if (multiPdfMode) {
        """0. একাধিক প্রশ্নপত্র PDF + ২টি ইংরেজি রেফারেন্স PDF বিশ্লেষণ (সর্বোচ্চ গুরুত্বপূর্ণ!):
   - আমি একসাথে অনেকগুলো প্রশ্নপত্র PDF / ছবি আপলোড করতে পারি, এবং তার সাথে আমার ২টি সহায়ক রেফারেন্স PDF দিতে পারি: (১) ইংরেজি Rules PDF ও (২) ইংরেজি Memorizing Part PDF।
   - **গুরুত্বপূর্ণ পার্থক্য:** ইংরেজি Rules PDF এবং Memorizing Part PDF গুলো **প্রশ্নপত্র নয়**—এগুলো থেকে আলাদা কোনো প্রশ্নপত্র তৈরি করে "batch"-এ ঢোকাবে না! এগুলো শুধু প্রতিটি ইংরেজি প্রশ্নের কমন যাচাই ও ব্যাখ্যা তৈরির রেফারেন্স হিসেবে ব্যবহার করবে।
   - প্রতিটি **প্রশ্নপত্র PDF** আলাদাভাবে প্রথম থেকে শেষ পর্যন্ত বিশ্লেষণ করে "batch": [ ... ] অ্যারের ভেতরে আলাদা অবজেক্ট হিসেবে রাখবে—কোনো প্রশ্নপত্র বাদ দেবে না বা একাধিক প্রশ্নপত্র একসাথে মিশিয়ে ফেলবে না!
   - মডেল টেস্ট ও প্রশ্নব্যাংক উভয় ক্ষেত্রেই প্রতিটি প্রশ্নপত্র PDF-এর আউটপুটে মোট ঠিক ১০০টি করে প্রশ্ন থাকবে (কোনো PDF-এ ১০০টির বেশি প্রশ্ন থাকলে একটিও বাদ না দিয়ে সবগুলোই A-to-Z রাখবে)।
   - কোনো প্রশ্নপত্র PDF-এ ১০০টির কম প্রশ্ন থাকলে: আগে সেই PDF-এর প্রতিটি আসল প্রশ্ন হুবহু ও ক্রমানুসারে রাখবে; শুধুমাত্র ঘাটতি পূরণ করতে PDF-এর একই বিষয়-অনুপাত, ধরন ও কাঠিন্য বজায় রেখে বাকি প্রশ্ন যোগ করে মোট ১০০টি করবে (যোগ করা প্রশ্নের "source"-এ "Model Supplement" লিখবে)।
   - পুরো আউটপুটটি একটি সম্পূর্ণ কপি-রেডি JSON কোড ব্লকের ভেতরে দাও যাতে এক ক্লিকেই (Copy বাটন চাপলে) পুরা JSON কপি করা যায়!"""
    } else {
        """0. একক প্রশ্নপত্র PDF + ২টি ইংরেজি রেফারেন্স PDF — A-to-Z সব প্রশ্ন ও মোট ১০০টি প্রশ্ন (সর্বোচ্চ গুরুত্বপূর্ণ!):
   - আপলোড করা প্রশ্নপত্র PDF-এর প্রতিটি পাতা প্রথম থেকে শেষ পর্যন্ত স্ক্যান করে A-to-Z সবগুলো প্রশ্ন অক্ষরে অক্ষরে রূপান্তর করবে—একটি প্রশ্নও বাদ দেবে না, সংক্ষিপ্ত করবে না বা এলোমেলো (shuffle) করবে না!
   - যদি সাথে ইংরেজি Rules PDF এবং Memorizing Part PDF দেওয়া থাকে, তবে সেগুলোকে প্রশ্নপত্র হিসেবে নয় বরং শুধু ইংরেজি প্রশ্নের কমন যাচাই ও ব্যাখ্যার রেফারেন্স হিসেবে ব্যবহার করবে।
   - মডেল টেস্ট ও প্রশ্নব্যাংক উভয় ক্ষেত্রেই আউটপুটে মোট ঠিক ১০০টি প্রশ্ন থাকবে (PDF-এ ১০০টির বেশি প্রশ্ন থাকলে একটিও বাদ না দিয়ে সবগুলোই হুবহু রাখবে)।
   - PDF-এ মোট ১০০টির কম প্রশ্ন থাকলে: আগে PDF-এর সব আসল প্রশ্ন হুবহু ও ক্রমানুসারে রাখবে; শুধুমাত্র ঘাটতি পূরণ করতে PDF-এর একই বিষয়-অনুপাত, ধরন ও কাঠিন্য বজায় রেখে বাকি প্রশ্ন যোগ করে মোট ১০০টি করবে (যোগ করা প্রশ্নের "source"-এ "Model Supplement" লিখবে)।
   - পুরো আউটপুটটি একটি সম্পূর্ণ কপি-রেডি JSON কোড ব্লকের ভেতরে দাও যাতে এক ক্লিকেই পুরা JSON কপি করা যায়।"""
    }

    val countRule = when {
        hasCustomCounts && isUnitD -> """   নির্ধারিত বণ্টন — D ইউনিট (মোট ১০০ নম্বর + ঐচ্ছিক বিষয়):
   বাধ্যতামূলক (৮০ নম্বর):
   - বাংলা: ঠিক ${banglaCount ?: 30}টি (ক্রম ১ থেকে ${banglaCount ?: 30}, "subject": "BANGLA")
   - ইংরেজি: ঠিক ${englishCount ?: 30}টি (ক্রম ১ থেকে ${englishCount ?: 30}, "subject": "ENGLISH")
   - বিশ্লেষণ দক্ষতা: ঠিক ${analyticalCount ?: 20}টি (ক্রম ১ থেকে ${analyticalCount ?: 20}, "subject": "MIXED")
   ঐচ্ছিক (যেকোনো ১টি = ২০ নম্বর; প্রতিটি সেকশনে "elective": true দেবে):
   - সাধারণ জ্ঞান: ঠিক ${gkCount ?: 20}টি (ক্রম ১ থেকে ${gkCount ?: 20}, "subject": "GK", "elective": true)
   - গণিত: ঠিক ${mathCount ?: 20}টি (ক্রম ১ থেকে ${mathCount ?: 20}, "subject": "MIXED", "elective": true)
   - অর্থনীতি: ঠিক ${economicsCount ?: 20}টি (ক্রম ১ থেকে ${economicsCount ?: 20}, "subject": "MIXED", "elective": true)
   (তবে PDF-এ যদি প্রকৃত সংখ্যা ভিন্ন হয়, কোনো আসল প্রশ্ন কখনোই বাদ দেবে না—PDF-এর সবগুলো A-to-Z অক্ষত রাখবে।)"""

        hasCustomCounts -> buildString {
            appendLine("   নির্ধারিত বণ্টন (আমার কাস্টম নির্দেশনা অনুযায়ী):")
            banglaCount?.takeIf { it > 0 }?.let { appendLine("   - বাংলা: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"BANGLA\")") }
            englishCount?.takeIf { it > 0 }?.let { appendLine("   - ইংরেজি: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"ENGLISH\")") }
            gkCount?.takeIf { it > 0 }?.let { appendLine("   - সাধারণ জ্ঞান: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"GK\")") }
            analyticalCount?.takeIf { it > 0 }?.let { appendLine("   - বিশ্লেষণ দক্ষতা: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"MIXED\")") }
            mathCount?.takeIf { it > 0 }?.let { appendLine("   - গণিত: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"MIXED\")") }
            economicsCount?.takeIf { it > 0 }?.let { appendLine("   - অর্থনীতি: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"MIXED\")") }
            append("   (PDF-এর আসল প্রশ্ন হুবহু A-to-Z রাখার পর কম থাকলে ঠিক সেই PDF-এর প্যাটার্নে বাকি মানসম্মত প্রশ্ন পূরণ করবে।)")
        }

        isUnitD -> """   নমনীয় বিষয় বণ্টন — D ইউনিট (PDF অনুযায়ী হুবহু, কখনোই জোর করে সংখ্যা বদলাবে না!):
   - প্রথমে PDF-টি বিশ্লেষণ করে গুনবে বাংলা, ইংরেজি, বিশ্লেষণ দক্ষতা এবং ঐচ্ছিক বিষয়গুলোতে (সাধারণ জ্ঞান / গণিত / অর্থনীতি ইত্যাদি) ঠিক কয়টি করে প্রশ্ন আছে।
   - কখনো বাংলা ৩০ / ইংরেজি ৩০ / বিশ্লেষণ ২০ / ঐচ্ছিক ২০, আবার কখনো কম-বেশি হতে পারে — PDF-এ ঠিক যতগুলো প্রশ্ন যে বিষয়ে আছে হুবহু ততগুলোই A-to-Z ক্রমে রাখবে!
   - ঐচ্ছিক সেকশনগুলোতে অবশ্যই "elective": true দেবে।
   - কোনো প্রশ্ন বাদ না দিয়ে মোট ঠিক ১০০টি প্রশ্ন (বা PDF-এ ১০০টির বেশি থাকলে সবগুলোই) নিশ্চিত করবে।"""

        else -> """   নমনীয় বিষয় বণ্টন (প্রতি PDF-এ মোট ১০০টি প্রশ্ন — বাংলা/ইংরেজি/GK সংখ্যা পরিবর্তনশীল!):
   - প্রথমে প্রতিটি প্রশ্নপত্র PDF পুরোপুরি বিশ্লেষণ করে হিসাব করবে: বাংলা কয়টি, ইংরেজি কয়টি, সাধারণ জ্ঞান (বা অন্য বিষয়) কয়টি।
   - সব PDF-এ সমান ভাগ থাকে না! কখনো বাংলা ৩০ + ইংরেজি ৩০ + সাধারণ জ্ঞান ৪০ = ১০০, কখনো বাংলা ৩৫ + ইংরেজি ৩৫ + সাধারণ জ্ঞান ৩০ = ১০০, কখনো বাংলা ২৫ + ইংরেজি ৩৫ + সাধারণ জ্ঞান ৪০ = ১০০ — যেভাবেই থাকুক, PDF-এ যে বিষয়ে যতগুলো প্রশ্ন আছে হুবহু ততগুলোই রাখবে!
   - কখনোই কোনো আসল প্রশ্ন বাদ দেবে না বা জোর করে বিষয় পরিবর্তন করবে না।
   - সব সেকশন মিলিয়ে প্রতি প্রশ্নপত্র PDF-এ মোট ঠিক ১০০টি প্রশ্ন (আর PDF-এ ১০০টির বেশি থাকলে A-to-Z সবগুলো) থাকবে।"""
    }

    val templateJson = buildJsonTemplateOnly(isUnitD = isUnitD, multiPdfMode = multiPdfMode)

    return """তুমি একজন নির্ভুল Multi-PDF-টু-JSON বিশ্ববিদ্যালয় ভর্তি প্রশ্নব্যাংক ও মডেল টেস্ট রূপান্তরকারী (100% Verbatim, A-to-Z Exact-Order Engine)।
এই JSON ফাইলটি সরাসরি অ্যাপের ২টি মোডে ব্যবহার হবে:
  • পরীক্ষা মোড (OMR): পরীক্ষার সময় কোনো ব্যাখ্যা দেখাবে না; সাবমিট করার পর সঠিক উত্তর ও বিস্তারিত ব্যাখ্যা দেখাবে।
  • প্র্যাকটিস মোড (Read-Only): কোনো দাগাদাগি ছাড়াই সব প্রশ্ন ক্রমানুসারে সঠিক উত্তর ও বিস্তারিত ব্যাখ্যা সহ সরাসরি পড়া যাবে।

তাই প্রতিটি প্রশ্ন A-to-Z হুবহু, কোনো এলোমেলো (shuffle) ছাড়া, নির্ভুল উত্তর ও বিষয়ভিত্তিক গভীর বাংলা ব্যাখ্যা সহ তৈরি করতে হবে।

বিশ্লেষণের ধাপ (JSON লেখার আগে মনে মনে অবশ্যই অনুসরণ করবে):
  ধাপ ১ (ফাইল শনাক্তকরণ): আপলোড করা PDF-গুলোর মধ্যে কোনগুলো প্রশ্নপত্র/মডেল টেস্ট/প্রশ্নব্যাংক PDF এবং কোন ২টি ইংরেজি রেফারেন্স PDF (Rules PDF ও Memorizing Part PDF) তা আলাদা করে চিনে নাও।
  ধাপ ২ (বিষয়ভিত্তিক গণনা): প্রতিটি প্রশ্নপত্র PDF-এর প্রথম থেকে শেষ পাতা স্ক্যান করে বাংলা কয়টি, ইংরেজি কয়টি, সাধারণ জ্ঞান কয়টি (বা অতিরিক্ত/ঐচ্ছিক বিষয় কয়টি) এবং মোট প্রশ্ন কয়টি তা গুনো।
  ধাপ ৩ (ক্রম সংরক্ষণ): প্রতিটি PDF-এ যে পাতায়, যে সেকশনে ও যে ক্রমে প্রশ্নগুলো আছে — হুবহু সেই ক্রমেই সাজাও। **কখনোই এলোমেলো (shuffle) করবে না!**
  ধাপ ৪ (বিষয়ভিত্তিক ব্যাখ্যা ও ইংরেজি রেফারেন্স যাচাই):
     - বাংলা, সাধারণ জ্ঞান ও অন্যান্য বিষয়ের ব্যাখ্যা নিজের মতো করে গভীর ও সহজবোধ্য বাংলায় লেখো।
     - প্রতিটি ইংরেজি প্রশ্নকে আমার দেওয়া ২টি রেফারেন্স PDF (Rules PDF ও Memorizing Part PDF)-এর সাথে মিলিয়ে দেখো। কমন পড়লে ঠিক কোন PDF থেকে কমন পড়েছে তা স্পষ্টভাবে উল্লেখ করো; কমন না পড়লে সেটা জানিয়ে নিজের মতো করে বিস্তারিত বাংলা ব্যাখ্যা দাও।
  ধাপ ৫ (চূড়ান্ত চেকলিস্ট): প্রতি প্রশ্নপত্র PDF-এ ঠিক ১০০টি প্রশ্ন (১০০-এর বেশি থাকলে সবগুলোই), কোনো প্রশ্ন বাদ/ডুপ্লিকেট হয়নি, প্রতিটি প্রশ্নে ঠিক ৪টি অপশন + সঠিক correctIndex (0..3) + পূর্ণাঙ্গ explanation + valid escaped JSON আছে কি না যাচাই করো।

কঠোর নিয়মাবলি (একটি অক্ষরও লঙ্ঘন করবে না):
$multiPdfRule
1. শুধুমাত্র বৈধ (valid) JSON আউটপুট দাও। JSON-এর আগে বা পরে কোনো বাড়তি কথা, ভূমিকা, টেবিল বা নোট লিখবে না।
2. 100% A-to-Z Exact Order & Verbatim Fidelity (সর্বোচ্চ অগ্রাধিকার):
   - প্রশ্ন **কখনোই এলোমেলো (shuffle) করবে না**। PDF-এর ১ম প্রশ্ন JSON-এর ১ম প্রশ্ন হবে, ২য়টি ২য় হবে — এভাবে শেষ পর্যন্ত A-to-Z হুবহু থাকবে!
   - প্রতিটি শব্দ, বাক্য ও যতিচিহ্ন (কমা, সেমিকোলন `;`, কোলন `:`, ড্যাশ `— / -`, উদ্ধৃতিচিহ্ন, প্রশ্নবোধক `?`, বিস্ময়সূচক `!`, দাঁড়ি `।`, শূন্যস্থান `_____`) হুবহু কপি করবে।
   - একটি প্রশ্নও paraphrase, সংক্ষিপ্ত বা "..." দিয়ে কাটবে না!
3. আন্ডারলাইন, বোল্ড ও ইটালিক হুবহু সংরক্ষণ (বাধ্যতামূলক):
   - PDF-এর প্যাসেজে, প্রশ্নে, অপশনে বা ব্যাখ্যায় যেকোনো শব্দ, phrase বা বাক্যের নিচে আন্ডারলাইন থাকলে অবশ্যই <u>...</u> দিয়ে মোড়াবে।
     উদাহরণ: "He went to <u>Dhaka, the capital city</u> yesterday." অথবা "নিচের <u>বাক্যটিতে</u> কোন কারক?"
   - বোল্ড থাকলে <b>...</b> এবং ইটালিক থাকলে <i>...</i> রাখবে।
   - শূন্যস্থান সাধারণ আন্ডারস্কোর (_____) হিসেবে রাখবে—শূন্যস্থানকে <u> দিয়ে মোড়াবে না।
4. প্যাসেজ / উদ্দীপকের অবস্থান (হুবহু আগে বা পরে):
   - Reading Passage, Poem, Comprehension বা বাংলা উদ্দীপক থাকলে পুরো প্যাসেজটি "passage" ফিল্ডে হুবহু রাখবে।
   - প্রশ্নের আগে থাকলে: "passagePosition": "before" | প্রশ্নের পরে থাকলে: "passagePosition": "after"।
   - নির্দেশনা/শিরোনাম "passageTitle"-এ রাখবে এবং একই প্যাসেজের সব প্রশ্নে একই "passageGroup" দেবে।
5. বিষয়ভিত্তিক সেকশন ও নমনীয় ১০০-প্রশ্নের হিসাব (অত্যন্ত গুরুত্বপূর্ণ):
   - প্রতিটি বিষয়কে আলাদা "sections" অবজেক্টে PDF-এর আসল ক্রমেই রাখবে।
   - প্রতিটি সেকশনে "sectionNumber" আলাদাভাবে 1, 2, 3, ... থেকে শুরু করবে।
   - B ইউনিট, D ইউনিট বা যেকোনো অতিরিক্ত বিষয় ("বিশ্লেষণ দক্ষতা", "গণিত", "অর্থনীতি", "ICT", "ইতিহাস") সাপোর্টেড।
   - D ইউনিটের ঐচ্ছিক সেকশনগুলোতে অবশ্যই "elective": true দেবে।
$countRule
6. "subject" ফিল্ডের অনুমোদিত মান (শুধুমাত্র এই ৪টির একটি):
   - বাংলার জন্য: "BANGLA"
   - ইংরেজির জন্য: "ENGLISH"
   - সাধারণ জ্ঞানের জন্য: "GK"
   - বিশ্লেষণ দক্ষতা, গণিত, অর্থনীতি বা যেকোনো অতিরিক্ত/কাস্টম বিষয়ের জন্য: "MIXED" (আসল বাংলা নামটি "section" ফিল্ডে লিখবে)।
7. অপশন, সঠিক উত্তর, টপিক ও কাঠিন্য:
   - প্রতিটি প্রশ্নে ঠিক 4টি অপশন থাকবে (অপশনের ভেতরে ক), খ), A., B. প্রিফিক্স রাখবে না)।
   - "correctIndex" অবশ্যই 0, 1, 2 অথবা 3 সংখ্যা হবে (0=ক/A, 1=খ/B, 2=গ/C, 3=ঘ/D)।
   - "difficulty" অবশ্যই "EASY", "MEDIUM" অথবা "HARD" হবে।
   - "topic"-এ প্রশ্নের সঠিক অধ্যায়/টপিকের নাম লিখবে (যেমন: কারক, সন্ধি, Preposition, সংবিধান)।
   - JSON-এর ভেতরের ডাবল কোটেশন সঠিকভাবে escape (\") করবে এবং trailing comma রাখবে না যেন সরাসরি অ্যাপে পেস্ট করেই পার্স হয়।
8. বিষয়ভিত্তিক ব্যাখ্যার বিশেষ নিয়ম (অত্যন্ত গুরুত্বপূর্ণ — হুবহু মানতে হবে!):
   - **বাংলা ("BANGLA"), সাধারণ জ্ঞান ("GK") ও অন্যান্য বিষয় ("MIXED"):** PDF-এ কোনো ব্যাখ্যা থাকলে সেটাকে ভিত্তি করে, না থাকলেও **নিজের মতো করে** পূর্ণাঙ্গ, গভীর ও সহজবোধ্য বাংলা ব্যাখ্যা লিখবে (মূল ব্যাকরণ/নিয়ম/সূত্র/ঐতিহাসিক তথ্য, কেন সঠিক উত্তরটি সঠিক, কাছাকাছি ভুল অপশনগুলো কেন ভুল এবং ভর্তি পরীক্ষার মনে রাখার টিপস সহ ৪–৬ লাইনে)।
   - **ইংরেজি ("ENGLISH") — আমার ২টি রেফারেন্স PDF ক্রস-চেক নিয়ম:**
     আমি প্রশ্নপত্রের সাথে ২টি সহায়ক PDF দেব: **(ক) ইংরেজি Rules PDF** এবং **(খ) ইংরেজি Memorizing Part PDF**। প্রতিটি ইংরেজি প্রশ্ন এই ২টি PDF-এর সাথে ভালোভাবে মিলিয়ে ব্যাখ্যা লিখবে:
       • **Rules PDF থেকে কমন পড়লে:** "explanation"-এর একদম শুরুতে লিখবে: "📌 তোমার রুলস PDF থেকে কমন: [রুল নম্বর / শিরোনাম / পৃষ্ঠা নম্বর ও সংশ্লিষ্ট নিয়মটি]।" — তারপর সেই নিয়মটি কীভাবে প্রশ্নে প্রয়োগ হয়েছে, কেন সঠিক উত্তর সঠিক এবং বাকি ভুল অপশনগুলো কেন ভুল তা সহজ বাংলায় বুঝিয়ে লিখবে।
       • **Memorizing Part PDF থেকে কমন পড়লে:** "explanation"-এর একদম শুরুতে লিখবে: "📌 তোমার মেমোরাইজিং পার্ট PDF থেকে কমন: [অধ্যায় / তালিকা / পৃষ্ঠা নম্বর ও শব্দ/ইডিয়ম/প্রিপোজিশনটি]।" — তারপর তার বাংলা অর্থ, সঠিক ব্যবহার ও বাকি ভুল অপশনগুলোর অর্থসহ ব্যাখ্যা দেবে।
       • **২টি PDF থেকেই কমন পড়লে:** দুটি উৎসই আলাদাভাবে উল্লেখ করে ব্যাখ্যা লিখবে।
       • **২টি PDF-এ কমন না পড়লে:** "explanation"-এর একদম শুরুতে লিখবে: "ℹ️ তোমার রুলস বা মেমোরাইজিং PDF-এ সরাসরি কমন আসেনি।" — তারপর নিজের মতো করে মূল grammar rule/meaning/context, কেন সঠিক উত্তর সঠিক, বাকি অপশনগুলো কেন ভুল ও পরীক্ষার টিপসসহ ৪–৬ লাইনে বিস্তারিত বাংলা ব্যাখ্যা লিখবে।
       • (যদি কোনো রেফারেন্স PDF আপলোড করা না হয়ে থাকে, তবে সরাসরি নিজের মতো করে পূর্ণাঙ্গ বাংলা ব্যাখ্যা লিখবে। **কখনোই বানিয়ে/ভুল রুল নম্বর বা ভুয়া পৃষ্ঠা নম্বর লিখবে না!**)

আউটপুট ফরম্যাট (এক ক্লিকে পুরা JSON কপি করার জন্য হুবহু অনুসরণ করো):
```json
$templateJson
```""" + if (customExtraRules.isNotBlank()) "\n\nলক্ষ্য ফোল্ডার ও অতিরিক্ত নির্দেশনা (অবশ্যই অনুসরণ করো):\n${customExtraRules.trim()}" else ""
}

val PDF_TO_JSON_AI_PROMPT_BN: String = buildPdfToJsonAiPromptBn()

fun readFullClipboardText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount == 0) return ""
    val sb = StringBuilder()
    for (i in 0 until clip.itemCount) {
        val text = clip.getItemAt(i)?.coerceToText(context)?.toString().orEmpty()
        if (text.isNotEmpty()) {
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(text)
        }
    }
    return sb.toString()
}

fun copyTextToClipboard(context: Context, label: String, text: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    cm?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

fun copyAiJsonPrompt(
    context: Context,
    banglaCount: Int? = null,
    englishCount: Int? = null,
    gkCount: Int? = null,
    analyticalCount: Int? = null,
    mathCount: Int? = null,
    economicsCount: Int? = null,
    isUnitD: Boolean = false,
    multiPdfMode: Boolean = true,
    customExtraRules: String = ""
) {
    copyTextToClipboard(
        context = context,
        label = "Rahat Admission Multi-PDF JSON Prompt",
        text = buildPdfToJsonAiPromptBn(
            banglaCount = banglaCount,
            englishCount = englishCount,
            gkCount = gkCount,
            analyticalCount = analyticalCount,
            mathCount = mathCount,
            economicsCount = economicsCount,
            isUnitD = isUnitD,
            multiPdfMode = multiPdfMode,
            customExtraRules = customExtraRules
        ),
        toastMessage = if (multiPdfMode) {
            "একাধিক PDF → ১০০ প্রশ্ন/PDF মাস্টার কমান্ড কপি হয়েছে!"
        } else {
            "PDF → JSON মাস্টার কমান্ড কপি হয়েছে!"
        }
    )
}

fun copyQuestionsFullJsonToClipboard(
    context: Context,
    title: String,
    questions: List<Question>
) {
    if (questions.isEmpty()) {
        Toast.makeText(context, "কপি করার জন্য কোনো প্রশ্ন নেই।", Toast.LENGTH_SHORT).show()
        return
    }
    val json = ImportParsers.exportQuestionsToJson(questions)
    copyTextToClipboard(
        context = context,
        label = title,
        text = json,
        toastMessage = "\"$title\" — পুরা JSON (${questions.size}টি প্রশ্ন) কপি হয়েছে!"
    )
}

@Composable
fun JsonAiPromptCard(
    onOpenGuide: () -> Unit,
    customExtraRules: String = "",
    defaultPreset: PromptDistributionPreset = PromptDistributionPreset.PDF_EXACT,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Multi-PDF → ১০০ প্রশ্ন/PDF JSON কমান্ড",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "একসাথে যতগুলো PDF দেবেন, প্রতিটি আলাদাভাবে বিশ্লেষণ করে ১০০টি করে প্রশ্ন ও কপি-রেডি JSON দেবে।",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        copyAiJsonPrompt(
                            context = context,
                            banglaCount = defaultPreset.banglaCount,
                            englishCount = defaultPreset.englishCount,
                            gkCount = defaultPreset.gkCount,
                            analyticalCount = defaultPreset.analyticalCount,
                            mathCount = defaultPreset.mathCount,
                            economicsCount = defaultPreset.economicsCount,
                            isUnitD = defaultPreset.isUnitD,
                            multiPdfMode = true,
                            customExtraRules = customExtraRules
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_ai_json_prompt_btn")
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("পুরা কমান্ড কপি", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onOpenGuide,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("view_ai_json_prompt_btn")
                ) {
                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("কাস্টমাইজ ও JSON", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun JsonAiPromptDialog(
    customExtraRules: String = "",
    initialPreset: PromptDistributionPreset = PromptDistributionPreset.PDF_EXACT,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var preset by remember(initialPreset) { mutableStateOf(initialPreset) }
    var multiPdfMode by remember { mutableStateOf(true) }
    var bnInput by remember { mutableStateOf("30") }
    var enInput by remember { mutableStateOf("30") }
    var gkInput by remember { mutableStateOf("40") }
    var analyticalInput by remember { mutableStateOf("") }
    var mathInput by remember { mutableStateOf("") }
    var econInput by remember { mutableStateOf("") }

    val activeBn = if (preset == PromptDistributionPreset.CUSTOM) bnInput.toIntOrNull()?.takeIf { it > 0 } else preset.banglaCount
    val activeEn = if (preset == PromptDistributionPreset.CUSTOM) enInput.toIntOrNull()?.takeIf { it > 0 } else preset.englishCount
    val activeGk = if (preset == PromptDistributionPreset.CUSTOM) gkInput.toIntOrNull()?.takeIf { it > 0 } else preset.gkCount
    val activeAnalytical = if (preset == PromptDistributionPreset.CUSTOM) analyticalInput.toIntOrNull()?.takeIf { it > 0 } else preset.analyticalCount
    val activeMath = if (preset == PromptDistributionPreset.CUSTOM) mathInput.toIntOrNull()?.takeIf { it > 0 } else preset.mathCount
    val activeEcon = if (preset == PromptDistributionPreset.CUSTOM) econInput.toIntOrNull()?.takeIf { it > 0 } else preset.economicsCount
    val activeIsUnitD = preset.isUnitD

    val generatedPrompt = remember(activeBn, activeEn, activeGk, activeAnalytical, activeMath, activeEcon, activeIsUnitD, multiPdfMode, customExtraRules) {
        buildPdfToJsonAiPromptBn(
            banglaCount = activeBn,
            englishCount = activeEn,
            gkCount = activeGk,
            analyticalCount = activeAnalytical,
            mathCount = activeMath,
            economicsCount = activeEcon,
            isUnitD = activeIsUnitD,
            multiPdfMode = multiPdfMode,
            customExtraRules = customExtraRules
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Multi-PDF → JSON কাস্টম প্রম্পট",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "ব্যবহারের ৩টি সহজ ধাপ:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "১. একাধিক PDF মোড চালু রেখে একসাথে যতগুলো PDF ইচ্ছা AI-তে দিন।",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "২. AI প্রতিটি PDF আলাদা বিশ্লেষণ করে ঠিক ১০০টি করে প্রশ্ন হুবহু প্যাটার্নে দেবে।",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "৩. নিচের বাটনে চাপ দিলে পুরা কমান্ড অথবা পুরা JSON টেমপ্লেট এক ক্লিকেই কপি হবে।",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                // Multi-PDF vs Single-PDF toggle
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilterChip(
                        selected = multiPdfMode,
                        onClick = { multiPdfMode = true },
                        label = { Text("একাধিক PDF (প্রতিটি = ১০০)", maxLines = 1) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("prompt_mode_multi_pdf")
                    )
                    FilterChip(
                        selected = !multiPdfMode,
                        onClick = { multiPdfMode = false },
                        label = { Text("১টি PDF", maxLines = 1) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("prompt_mode_single_pdf")
                    )
                }

                Text(
                    text = "ইউনিট ও প্রশ্ন বণ্টন বেছে নিন:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    PromptDistributionPreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = { Text(p.labelBn, maxLines = 1) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("prompt_preset_${p.name.lowercase()}")
                        )
                    }
                }
                if (preset == PromptDistributionPreset.CUSTOM) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = bnInput,
                                onValueChange = { bnInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("বাংলা") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = enInput,
                                onValueChange = { enInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("ইংরেজি") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = gkInput,
                                onValueChange = { gkInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("GK") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = analyticalInput,
                                onValueChange = { analyticalInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("বিশ্লেষণ") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = mathInput,
                                onValueChange = { mathInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("গণিত") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = econInput,
                                onValueChange = { econInput = it.filter(Char::isDigit).take(3) },
                                label = { Text("অর্থনীতি") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Dedicated one-tap JSON template copy button
                OutlinedButton(
                    onClick = {
                        copyTextToClipboard(
                            context = context,
                            label = "Rahat Admission JSON Template",
                            text = buildJsonTemplateOnly(isUnitD = activeIsUnitD, multiPdfMode = multiPdfMode),
                            toastMessage = "পুরা JSON টেমপ্লেট কপি হয়েছে!"
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("dialog_copy_json_template_btn")
                ) {
                    Icon(Icons.Outlined.DataObject, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("পুরা JSON ফাইল টেমপ্লেট কপি করুন", maxLines = 1)
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Text(
                            text = generatedPrompt,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    copyAiJsonPrompt(
                        context = context,
                        banglaCount = activeBn,
                        englishCount = activeEn,
                        gkCount = activeGk,
                        analyticalCount = activeAnalytical,
                        mathCount = activeMath,
                        economicsCount = activeEcon,
                        isUnitD = activeIsUnitD,
                        multiPdfMode = multiPdfMode,
                        customExtraRules = customExtraRules
                    )
                },
                modifier = Modifier.testTag("dialog_copy_ai_json_prompt_btn")
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("পুরা কমান্ড কপি")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বন্ধ করুন")
            }
        }
    )
}
