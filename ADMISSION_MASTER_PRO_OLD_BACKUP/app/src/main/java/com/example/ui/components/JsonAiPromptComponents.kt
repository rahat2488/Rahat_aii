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
    PDF_EXACT("PDF অনুযায়ী হুবহু", null, null, null),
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

    val singlePaper = """{
  "title": "PDF-এর আসল নাম / মডেল টেস্ট নং",
  "fileName": "paper_1.pdf",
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
          "explanation": "সংক্ষিপ্ত বাংলা ব্যাখ্যা।",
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
        """0. একাধিক PDF একসাথে বিশ্লেষণ ও প্রতিটি PDF = ঠিক ১০০টি প্রশ্ন (সর্বোচ্চ গুরুত্বপূর্ণ!):
   - আমি একসাথে ১টি, ২টি, ৩টি, ৫টি বা যতগুলোই PDF / ছবি আপলোড করি না কেন, প্রতিটি PDF আলাদাভাবে (একটি একটি করে) পুরোপুরি বিশ্লেষণ করবে—কোনো PDF বাদ দেবে না বা একাধিক PDF একসাথে মিশিয়ে ফেলবে না!
   - প্রতিটি PDF-এর জন্য আলাদা অবজেক্ট বানিয়ে "batch": [ ... ] অ্যারের ভেতরে রাখবে, যেখানে প্রতিটি PDF-এ ঠিক ১০০টি করে প্রশ্ন থাকবে (হুবহু সেই PDF-এর প্যাটার্ন, বিষয়, ক্রম ও আন্ডারলাইন অনুসারে)।
   - কোনো PDF-এ ১০০টির কম প্রশ্ন থাকলে PDF-এর সব প্রশ্ন হুবহু রাখার পর বাকিগুলো ঠিক সেই PDF-এর ধরন ও কাঠিন্য বজায় রেখে মানসম্মত প্রশ্ন হিসেবে পূরণ করে মোট ১০০টি করবে (যদি আমি শুধু আসল প্রশ্ন চাই বলি, তবে শুধু আসলগুলো রাখবে)।
   - পুরো আউটপুটটি একটি সম্পূর্ণ কপি-রেডি JSON কোড ব্লকের ভেতরে দাও যাতে এক ক্লিকেই (Copy button চাপলে) পুরা JSON ফাইলটি কপি করা যায়!"""
    } else {
        """0. একক PDF / ১০০ প্রশ্নের নিয়ম:
   - আপলোড করা PDF-এর সব প্রশ্ন অক্ষরে অক্ষরে বিশ্লেষণ করে ঠিক PDF-এর প্যাটার্ন, বিষয়, ক্রম ও আন্ডারলাইন অনুসারে একটি সম্পূর্ণ কপি-রেডি JSON দাও যাতে এক ক্লিকেই পুরা JSON ফাইলটি কপি করা যায়।"""
    }

    val countRule = when {
        isUnitD -> """   নির্ধারিত বণ্টন — D ইউনিট (প্রতি PDF-এ মোট ১০০ নম্বর + ঐচ্ছিক বিষয়):
   বাধ্যতামূলক (৮০ নম্বর):
   - বাংলা: ঠিক ${banglaCount ?: 30}টি (ক্রম ১ থেকে ${banglaCount ?: 30}, "subject": "BANGLA")
   - ইংরেজি: ঠিক ${englishCount ?: 30}টি (ক্রম ১ থেকে ${englishCount ?: 30}, "subject": "ENGLISH")
   - বিশ্লেষণ দক্ষতা: ঠিক ${analyticalCount ?: 20}টি (ক্রম ১ থেকে ${analyticalCount ?: 20}, "subject": "MIXED")
   ঐচ্ছিক (যেকোনো ১টি = ২০ নম্বর; প্রতিটি সেকশনে "elective": true দেবে):
   - সাধারণ জ্ঞান: ঠিক ${gkCount ?: 20}টি (ক্রম ১ থেকে ${gkCount ?: 20}, "subject": "GK", "elective": true)
   - গণিত: ঠিক ${mathCount ?: 20}টি (ক্রম ১ থেকে ${mathCount ?: 20}, "subject": "MIXED", "elective": true)
   - অর্থনীতি: ঠিক ${economicsCount ?: 20}টি (ক্রম ১ থেকে ${economicsCount ?: 20}, "subject": "MIXED", "elective": true)
   (PDF-এ যেসব ঐচ্ছিক বিষয় আছে সবগুলো হুবহু রাখবে; কোনো প্রশ্ন বাদ দেবে না।)"""

        hasCustomCounts -> buildString {
            appendLine("   নির্ধারিত বণ্টন (প্রতি PDF-এ আমার নির্দেশনা অনুযায়ী):")
            banglaCount?.takeIf { it > 0 }?.let { appendLine("   - বাংলা: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"BANGLA\")") }
            englishCount?.takeIf { it > 0 }?.let { appendLine("   - ইংরেজি: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"ENGLISH\")") }
            gkCount?.takeIf { it > 0 }?.let { appendLine("   - সাধারণ জ্ঞান: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"GK\")") }
            analyticalCount?.takeIf { it > 0 }?.let { appendLine("   - বিশ্লেষণ দক্ষতা: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"MIXED\")") }
            mathCount?.takeIf { it > 0 }?.let { appendLine("   - গণিত: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"MIXED\")") }
            economicsCount?.takeIf { it > 0 }?.let { appendLine("   - অর্থনীতি: ঠিক ${it}টি (ক্রম ১ থেকে $it, \"subject\": \"MIXED\")") }
            append("   (PDF-এর আসল প্রশ্ন হুবহু রাখার পর কম থাকলে ঠিক সেই PDF-এর প্যাটার্নে বাকি মানসম্মত প্রশ্ন পূরণ করবে।)")
        }

        else -> "   প্রতিটি PDF-এ যে কয়টি বিষয় ও প্রশ্ন আছে (যেমন বাংলা ৩০টি, ইংরেজি ৩০টি, সাধারণ জ্ঞান ৪০টি = ১০০টি, অথবা PDF অনুযায়ী D ইউনিটের বাংলা ৩০ + ইংরেজি ৩০ + বিশ্লেষণ ২০ + ঐচ্ছিক ২০) ঠিক ততগুলোই হুবহু রাখবে—কোনো প্রশ্ন বাদ দেবে না, সংক্ষিপ্ত করবে না। মোট ১০০টির কম হলে PDF-এর ধরন অনুযায়ী বাকি প্রশ্ন পূরণ করে ঠিক ১০০টি করে দাও।"
    }

    val templateJson = buildJsonTemplateOnly(isUnitD = isUnitD, multiPdfMode = multiPdfMode)

    return """তুমি একজন নির্ভুল Multi-PDF-টু-JSON প্রশ্নব্যাংক রূপান্তরকারী (100% Verbatim Copy-to-Copy Engine)। আমি যে ১টি বা একাধিক PDF / ছবি / প্রশ্নপত্র আপলোড করেছি, প্রতিটি PDF আলাদাভাবে অক্ষরে অক্ষরে (copy-to-copy) বিশ্লেষণ করে নিচের JSON ফরম্যাটে রূপান্তর করো।

কঠোর নিয়মাবলি (একটি অক্ষরও পরিবর্তন বা বাদ দেবে না):
$multiPdfRule
1. শুধুমাত্র বৈধ (valid) JSON আউটপুট দাও। JSON-এর আগে বা পরে কোনো বাড়তি কথা, ভূমিকা বা নোট লিখবে না।
2. 100% Copy-to-Copy Verbatim fidelity (সর্বোচ্চ অগ্রাধিকার):
   - প্রতিটি PDF/প্রশ্নপত্রে যেমন আছে হুবহু তেমনই কপি করবে—একটি শব্দও paraphrase, সংক্ষিপ্ত বা পুনর্লিখন করবে না।
   - প্রতিটি যতিচিহ্ন (punctuation) হুবহু রাখবে: কমা (,), সেমিকোলন (;), কোলন (:), ড্যাশ (— / -), উদ্ধৃতিচিহ্ন (" " / ' '), প্রশ্নবোধক (?), বিস্ময়সূচক (!), দাঁড়ি (।), এবং শূন্যস্থান (_____ )।
   - প্রশ্ন যত বড়ই হোক (৫-১০ লাইন বা প্যাসেজসহ) পুরো লেখা অক্ষত রাখবে—কখনোই "..." দিয়ে কাটবে না!
3. আন্ডারলাইন, বোল্ড ও ইটালিক হুবহু সংরক্ষণ (বাধ্যতামূলক):
   - PDF-এর প্যাসেজে, প্রশ্নে, অপশনে বা ব্যাখ্যায় যেকোনো শব্দ, phrase, clause, বাক্য এমনকি কমা বা যতিচিহ্নের নিচে আন্ডারলাইন থাকলে অবশ্যই সেই অংশটিকে <u>...</u> দিয়ে মোড়াবে!
     উদাহরণ: "He went to <u>Dhaka, the capital city</u> yesterday." অথবা "নিচের <u>বাক্যটিতে</u> কোন কারক?"
   - মোটা (bold) লেখা থাকলে <b>...</b> এবং বাঁকা (italic) লেখা থাকলে <i>...</i> রাখবে।
   - শূন্যস্থান সাধারণ আন্ডারস্কোর (_____) হিসেবে রাখবে—শূন্যস্থানকে <u> দিয়ে মোড়াবে না।
4. প্যাসেজ / উদ্দীপকের অবস্থান (প্রশ্নের আগে বা পরে — হুবহু):
   - Reading Passage, Poem, Comprehension বা বাংলা উদ্দীপক থাকলে পুরো প্যাসেজটি একটি অক্ষরও বাদ না দিয়ে "passage" ফিল্ডে রাখবে (<u>...</u>, <b>...</b> ও প্রতিটি কমা/দাঁড়ি সহ!)।
   - প্যাসেজটি প্রশ্নের আগে থাকলে: "passagePosition": "before" | প্রশ্নের পরে থাকলে: "passagePosition": "after"
   - প্যাসেজের নির্দেশনা বা শিরোনাম "passageTitle" ফিল্ডে রাখবে।
   - একই প্যাসেজের অধীনের সব প্রশ্নে একই "passageGroup" দেবে।
5. বিষয়ভিত্তিক সেকশন ও ক্রম (অত্যন্ত গুরুত্বপূর্ণ):
   - প্রতিটি বিষয়কে আলাদা "sections" অবজেক্টে রাখবে এবং প্রতি সেকশনে "sectionNumber" আলাদাভাবে 1, 2, 3, ... থেকে শুরু করবে।
   - B ইউনিট, D ইউনিট বা যেকোনো অতিরিক্ত বিষয় ("বিশ্লেষণ দক্ষতা", "গণিত", "অর্থনীতি", "ICT", "ইতিহাস") সাপোর্টেড।
   - D ইউনিটের ঐচ্ছিক সেকশনগুলোতে অবশ্যই "elective": true দেবে।
$countRule
6. "subject" ফিল্ডের অনুমোদিত মান (শুধুমাত্র এই ৪টির একটি):
   - বাংলার জন্য: "BANGLA"
   - ইংরেজির জন্য: "ENGLISH"
   - সাধারণ জ্ঞানের জন্য: "GK"
   - বিশ্লেষণ দক্ষতা, গণিত, অর্থনীতি বা যেকোনো অতিরিক্ত/কাস্টম বিষয়ের জন্য: "MIXED" (আসল বাংলা নামটি "section" ফিল্ডে লিখবে)।
7. অপশন, সঠিক উত্তর ও কাঠিন্য:
   - প্রতিটি প্রশ্নে ঠিক 4টি অপশন থাকবে (অপশনের ভেতরে ক), খ), A., B. প্রিফিক্স রাখবে না)।
   - "correctIndex" অবশ্যই 0, 1, 2 অথবা 3 সংখ্যা হবে (0=ক/A, 1=খ/B, 2=গ/C, 3=ঘ/D)।
   - "difficulty" অবশ্যই "EASY", "MEDIUM" অথবা "HARD" হবে।
   - "explanation"-এ PDF-এ থাকা ব্যাখ্যা হুবহু রাখবে; না থাকলে ১-২ লাইনের সঠিক বাংলা ব্যাখ্যা লিখবে।
   - JSON-এর ভেতরের ডাবল কোটেশন সঠিকভাবে escape (\") করবে যেন সরাসরি অ্যাপে পেস্ট করে পার্স করা যায়।

আউটপুট ফরম্যাট (এক ক্লিকে পুরা JSON কপি করার জন্য হুবহু অনুসরণ করো):
```json
$templateJson
```""" + if (customExtraRules.isNotBlank()) "\n\nঅ্যাডমিনের অতিরিক্ত নির্দেশনা (অবশ্যই অনুসরণ করো):\n${customExtraRules.trim()}" else ""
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
