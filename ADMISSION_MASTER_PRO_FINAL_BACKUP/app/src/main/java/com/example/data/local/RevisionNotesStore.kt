package com.example.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val USER_NOTES_FILE = "user_revision_notes.json"

object RevisionNotesStore {

    suspend fun loadAll(context: Context): List<RevisionNote> = withContext(Dispatchers.IO) {
        val custom = runCatching {
            val file = File(context.filesDir, USER_NOTES_FILE)
            if (!file.exists()) return@runCatching emptyList()
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        RevisionNote(
                            id = obj.optString("id"),
                            subject = obj.optString("subject", "GK"),
                            title = obj.optString("title"),
                            frontPrompt = obj.optString("frontPrompt"),
                            content = obj.optString("content"),
                            tag = obj.optString("tag"),
                            isBuiltIn = false,
                            updatedAtMillis = obj.optLong("updatedAtMillis", System.currentTimeMillis())
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        custom + curatedNotes
    }

    suspend fun saveCustomNotes(context: Context, allNotes: List<RevisionNote>) = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            allNotes.filterNot { it.isBuiltIn }.forEach { n ->
                arr.put(
                    JSONObject().apply {
                        put("id", n.id)
                        put("subject", n.subject)
                        put("title", n.title)
                        put("frontPrompt", n.frontPrompt)
                        put("content", n.content)
                        put("tag", n.tag)
                        put("updatedAtMillis", n.updatedAtMillis)
                    }
                )
            }
            File(context.filesDir, USER_NOTES_FILE).writeText(arr.toString())
        }
    }

    private val curatedNotes: List<RevisionNote> = listOf(
        // --- বাংলা ---
        RevisionNote(
            id = "bn_1",
            subject = "BANGLA",
            title = "বাংলা সাহিত্যের যুগবিভাগ",
            frontPrompt = "প্রাচীন, মধ্য ও আধুনিক যুগের সময়কাল কত?",
            content = "• প্রাচীন যুগ: ৬৫০ – ১২০০ খ্রিস্টাব্দ (একমাত্র নিদর্শন: চর্যাপদ)\n• অন্ধকার যুগ: ১২০১ – ১৩৫০ খ্রিস্টাব্দ\n• মধ্য যুগ: ১২০১ – ১৮০০ খ্রিস্টাব্দ (শ্রীকৃষ্ণকীর্তন, বৈষ্ণব পদাবলি, মঙ্গলকাব্য)\n• আধুনিক যুগ: ১৮০১ – বর্তমান (ফোর্ট উইলিয়াম কলেজ প্রতিষ্ঠা: ১৮০০)",
            tag = "যুগবিভাগ",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "bn_2",
            subject = "BANGLA",
            title = "চর্যাপদ শর্টকাট নোট",
            frontPrompt = "চর্যাপদের আবিষ্কারক, প্রকাশসাল ও মোট পদসংখ্যা কত?",
            content = "• আবিষ্কারক: হরপ্রসাদ শাস্ত্রী (১৯০৭ সালে নেপালের রাজদরবার)\n• প্রকাশ: ১৯১৬ সালে বঙ্গীয় সাহিত্য পরিষদ থেকে\n• মোট পদ: ৫০টি (সাড়ে ৪৬টি পাওয়া গেছে; ২৩নং পদটি খণ্ডিত)\n• মোট কবি: ২৩ জন (সর্বাধিক পদ রচয়িতা: কাহ্নপা - ১৩টি)",
            tag = "প্রাচীন যুগ",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "bn_3",
            subject = "BANGLA",
            title = "রবীন্দ্রনাথ ও নজরুল গুরুত্বপূর্ণ সাল",
            frontPrompt = "নোবেল প্রাপ্তি ও বিখ্যাত রচনার সাল মনে রাখার কৌশল",
            content = "• রবীন্দ্রনাথ: জন্ম ১৮৬১, মৃত্যু ১৯৪১; গীতাঞ্জলি প্রকাশ ১৯১০, নোবেল ১৯১৩\n• কাজী নজরুল: জন্ম ১৮৯৯, মৃত্যু ১৯৭৬; 'বিদ্রোহী' কবিতা ১৯২২, ধূমকেতু পত্রিকা ১৯২২\n• জসীমউদ্দীন: 'কবর' কবিতা ১৯২৫ (ছাত্রাবস্থায়), নকশী কাঁথার মাঠ ১৯২৯",
            tag = "সাহিত্যিক সাল",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "bn_4",
            subject = "BANGLA",
            title = "সমাস চেনার ১ মিনিট শর্টকাট",
            frontPrompt = "কোন সমাসে কোন পদের অর্থ প্রধান থাকে?",
            content = "• দ্বন্দ্ব: উভয় পদের অর্থ প্রধান (মা-বাবা)\n• কর্মধারয়, তৎপুরুষ, দ্বিগু: পরপদের অর্থ প্রধান\n• অব্যয়ীভাব: পূর্বপদের অর্থ প্রধান (যথা-উপ-প্রতি)\n• বহুব্রীহি: ভিন্ন/তৃতীয় পদের অর্থ প্রধান (বীণাপাণি = সরস্বতী)",
            tag = "ব্যাকরণ",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "bn_5",
            subject = "BANGLA",
            title = "ণ-ত্ব ও ষ-ত্ব বিধানের মূল সূত্র",
            frontPrompt = "কখন ণ ও ষ বসে এবং কখন বসে না?",
            content = "• ঋ, র, ষ-এর পরের ন → ণ হয় (যেমন: ঋণ, বর্ণ, ভাষণ)\n• স্বভাবতই ণ: চাণক্য, মাণিক্য, গণ, বাণিজ্য, লবণ, কল্যাণ...\n• বিদেশি, তদ্ভব ও সমাসবদ্ধ শব্দে সাধারণত ণ/ষ হয় না (যেমন: কর্নেল, ইরান, দুর্নাম)\n• অ, আ ভিন্ন অন্য স্বরধ্বনির পর স → ষ হয় (আবিষ্কার, পরিষ্কার)",
            tag = "বানান",
            isBuiltIn = true
        ),
        // --- ENGLISH ---
        RevisionNote(
            id = "en_1",
            subject = "ENGLISH",
            title = "Subject-Verb Agreement Traps",
            frontPrompt = "Singular নাকি Plural verb হবে?",
            content = "• Each / Every / Everyone / Neither / Either → ALWAYS Singular verb\n• The number of + Plural N → Singular verb\n• A number of + Plural N → Plural verb\n• With / Along with / As well as / Together with → Verb follows FIRST subject\n• Neither...nor / Either...or → Verb follows NEAREST subject",
            tag = "Grammar",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "en_2",
            subject = "ENGLISH",
            title = "Conditionals (Zero to 3rd)",
            frontPrompt = "If-clause এর ৪টি প্রধান স্ট্রাকচার কী কী?",
            content = "• Zero: If + V1, V1 (চিরন্তন সত্য)\n• 1st: If + V1, will/can + V1\n• 2nd: If + V2 / were, would/could + V1\n• 3rd: If + had + V3, would/could have + V3\n• Inverted 3rd: Had + Sub + V3, would have + V3",
            tag = "Grammar",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "en_3",
            subject = "ENGLISH",
            title = "High-Frequency Prepositions",
            frontPrompt = "পরীক্ষায় সবচেয়ে বেশি আসা ৫টি Preposition জোড়া",
            content = "• Abide BY (rule) | Abide IN (place)\n• Die OF (disease) | Die FROM (overwork/hunger) | Die FOR (country)\n• Senior/Junior/Superior/Inferior/Prior + TO (not than!)\n• Consist OF (গঠিত) | Consist IN (নিহিত)\n• Look forward TO + V-ing | Used TO + V-ing | With a view TO + V-ing",
            tag = "Preposition",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "en_4",
            subject = "ENGLISH",
            title = "Subjunctive Mood Shortcut",
            frontPrompt = "Suggest / Demand / Insist / Crucial এর পরে verb কেমন হয়?",
            content = "Structure: [Verb/Adj] + THAT + Subject + BASE VERB (V1 without s/es/ed/ing)\n• Example: The doctor suggested that he TAKE rest (not takes!).\n• Negative: ...that she NOT be late.\n• Trigger words: advise, demand, insist, recommend, require, urgent, essential, vital, imperative.",
            tag = "DU Standard",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "en_5",
            subject = "ENGLISH",
            title = "Causative Verbs Formula",
            frontPrompt = "Make, Let, Help, Have, Get এর পর কী বসে?",
            content = "• Make / Let / Have + Person + V1 (bare infinitive)\n• Get + Person + TO + V1\n• Have / Get + Thing + V3 (Past Participle)\n• Help + Person + V1 / to + V1 (both correct)",
            tag = "Grammar",
            isBuiltIn = true
        ),
        // --- সাধারণ জ্ঞান (GK) ---
        RevisionNote(
            id = "gk_1",
            subject = "GK",
            title = "মুক্তিযুদ্ধের গুরুত্বপূর্ণ তারিখ (১৯৭১)",
            frontPrompt = "৭ মার্চ, ১৭ এপ্রিল, ২৬ মার্চ ও ১৬ ডিসেম্বরের মূল তথ্য",
            content = "• ৭ মার্চ: বঙ্গবন্ধুর ঐতিহাসিক ভাষণ (২০১৭ সালে UNESCO স্বীকৃতি)\n• ২৫ মার্চ: অপারেশন সার্চলাইট (কালরাত্রি)\n• ১০ এপ্রিল: মুজিবনগর সরকার গঠন | ১৭ এপ্রিল: শপথ গ্রহণ (বৈদ্যনাথতলা)\n• মোট সেক্টর: ১১টি (নৌ-সেক্টর ১০নং, নিয়মিত কমান্ডার ছিল না)\n• বীরশ্রেষ্ঠ: ৭ জন | বীর উত্তম: ৬৮ জন (সংশোধিত তালিকা অনুসারে)",
            tag = "মুক্তিযুদ্ধ",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "gk_2",
            subject = "GK",
            title = "বাংলাদেশের সংবিধানের মূল অনুচ্ছেদ",
            frontPrompt = "মৌলিক অধিকার, শিক্ষার অধিকার ও জরুরি অবস্থার অনুচ্ছেদ কত?",
            content = "• সংবিধান কার্যকর: ১৬ ডিসেম্বর ১৯৭২ (হস্তলিখিত, ৯৩ পৃষ্ঠা)\n• অনুচ্ছেদ ১৭: অবৈতনিক ও বাধ্যতামূলক শিক্ষা\n• অনুচ্ছেদ ২৬–৪৭ক: মৌলিক অধিকার (অনুচ্ছেদ ৪৪: রিট করার অধিকার)\n• অনুচ্ছেদ ৩৯: চিন্তা, বিবেক ও বাক-স্বাধীনতা\n• অনুচ্ছেদ ১৪১ক: জরুরি অবস্থা ঘোষণা",
            tag = "সংবিধান",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "gk_3",
            subject = "GK",
            title = "বাংলাদেশের ভাষা আন্দোলন (১৯৪৮–১৯৫২)",
            frontPrompt = "রাষ্ট্রভাষা দিবস ও ইউনেস্কো স্বীকৃতির তারিখ কত?",
            content = "• ১৯৪৭: তমদ্দুন মজলিস গঠন (অধ্যাপক আবুল কাসেম)\n• ১৯৪৮: ১১ মার্চ ধর্মঘট; ১৯ মার্চ জিন্নাহর ভাষণ\n• ১৯৫২: ২১ ফেব্রুয়ারি (৮ ফাল্গুন ১৩৫৮, বৃহস্পতিবার) ১৪৪ ধারা ভঙ্গ\n• ১৯৯৯: ১৭ নভেম্বর UNESCO কর্তৃক আন্তর্জাতিক মাতৃভাষা দিবস ঘোষণা\n• ২০০০: প্রথমবারের মতো বিশ্বব্যাপী ২১ ফেব্রুয়ারি পালিত",
            tag = "ইতিহাস",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "gk_4",
            subject = "GK",
            title = "জাতিসংঘ ও আন্তর্জাতিক সংস্থা",
            frontPrompt = "জাতিসংঘ প্রতিষ্ঠা, সদর দপ্তর ও বাংলাদেশের সদস্যপদ",
            content = "• প্রতিষ্ঠা: ২৪ অক্টোবর ১৯৪৫ (সদস্য: ১৯৩টি)\n• বাংলাদেশ সদস্যপদ: ১৭ সেপ্টেম্বর ১৯৭৪ (১৩৬তম সদস্য)\n• সদর দপ্তর: নিউইয়র্ক (শুধু ICJ বা আন্তর্জাতিক আদালত: হেগ, নেদারল্যান্ডস)\n• নিরাপত্তা পরিষদের স্থায়ী সদস্য (৫): যুক্তরাষ্ট্র, যুক্তরাজ্য, ফ্রান্স, রাশিয়া, চীন",
            tag = "আন্তর্জাতিক",
            isBuiltIn = true
        ),
        RevisionNote(
            id = "gk_5",
            subject = "GK",
            title = "বাংলাদেশের নদী ও ভৌগোলিক উপনাম",
            frontPrompt = "প্রধান নদীগুলোর উৎপত্তি ও প্রবেশপথ",
            content = "• পদ্মা: হিমালয়ের গঙ্গোত্রী হিমবাহ → চাঁপাইনবাবগঞ্জ দিয়ে প্রবেশ\n• যমুনা/ব্রহ্মপুত্র: তিব্বতের মানস সরোবর → কুড়িগ্রাম দিয়ে প্রবেশ\n• মেঘনা: ভারতের বরাক নদী (সুরমা+কুশিয়ারা) → সিলেট দিয়ে প্রবেশ\n• বৃহত্তম জেলা: রাঙ্গামাটি | ক্ষুদ্রতম জেলা: নারায়ণগঞ্জ\n• একমাত্র প্রবাল দ্বীপ: সেন্ট মার্টিন (নারিকেল জিঞ্জিরা)",
            tag = "ভূগোল",
            isBuiltIn = true
        )
    )
}
