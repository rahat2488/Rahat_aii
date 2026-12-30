package com.example

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import com.example.data.model.StudyCurriculum
import com.example.data.model.Subject
import com.example.data.parser.ImportParsers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreservationVerificationTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun `app identity and firebase config resources are preserved`() {
        assertEquals("রাহাত অ্যাডমিশন", context.getString(R.string.app_name))
        val dbId = context.getString(R.string.firestore_database_id)
        val siteKey = context.getString(R.string.recaptcha_site_key)
        assertTrue("firestore_database_id should be non-blank", dbId.isNotBlank())
        assertTrue("recaptcha_site_key should be real and non-placeholder", siteKey.isNotBlank() && !siteKey.startsWith("recaptcha-site-key-pending"))
    }

    @Test
    fun `vocab seed assets contain all 1094 entries across days 1 to 16`() {
        val assetFiles = listOf("vocab_d1_4.txt", "vocab_d5_8.txt", "vocab_d9_12.txt", "vocab_d13_16.txt")
        val daysSeen = mutableSetOf<Int>()
        var total = 0
        for (name in assetFiles) {
            context.assets.open(name).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.filter { it.isNotBlank() }.forEach { line ->
                    val parts = line.split('|')
                    assertTrue("Invalid vocab line in $name: $line", parts.size >= 5)
                    val day = parts[1].trim().toInt()
                    assertTrue("Day out of range: $day", day in 1..16)
                    assertTrue("Blank word in $name: $line", parts[3].isNotBlank())
                    assertTrue("Blank meaning in $name: $line", parts[4].isNotBlank())
                    daysSeen += day
                    total++
                }
            }
        }
        assertEquals(1094, total)
        assertEquals((1..16).toSet(), daysSeen)
    }

    @Test
    fun `study curriculum preserves 22 routine days and 20 vocab days`() {
        assertEquals(22, StudyCurriculum.routine22Days.size)
        assertEquals(20, StudyCurriculum.vocab20Days.size)
        assertTrue(StudyCurriculum.vocabCategories.isNotEmpty())
        val firstDayUnits = StudyCurriculum.subtopicsForDay(StudyCurriculum.routine22Days.first())
        assertTrue("Day 1 should contain subtopics", firstDayUnits.isNotEmpty())
    }

    @Test
    fun `import parsers handle json csv txt and export round trip`() {
        val sampleJson = """
            [
              {
                "text": "ঢাকা বিশ্ববিদ্যালয় কত সালে প্রতিষ্ঠিত হয়?",
                "optionA": "১৯২০",
                "optionB": "১৯২১",
                "optionC": "১৯২২",
                "optionD": "১৯২৩",
                "correctIndex": 1,
                "explanation": "১ জুলাই ১৯২১ সালে প্রতিষ্ঠিত হয়।",
                "subject": "GK"
              }
            ]
        """.trimIndent()

        val jsonRes = ImportParsers.parseJson(sampleJson, Subject.GK, 1, emptySet())
        assertEquals(1, jsonRes.drafts.size)
        assertEquals(1, jsonRes.drafts.first().correctIndex)
        assertTrue(jsonRes.errorsBn.isEmpty())

        val exported = ImportParsers.exportQuestionsToJson(
            listOf(
                Question(
                    id = "q_1",
                    text = jsonRes.drafts.first().text,
                    optionA = jsonRes.drafts.first().optionA,
                    optionB = jsonRes.drafts.first().optionB,
                    optionC = jsonRes.drafts.first().optionC,
                    optionD = jsonRes.drafts.first().optionD,
                    correctIndex = 1,
                    explanation = jsonRes.drafts.first().explanation,
                    subject = Subject.GK.name,
                    dayNumber = 1
                )
            )
        )
        assertTrue(exported.contains("১৯২১"))
        val roundTrip = ImportParsers.parseJson(exported, Subject.GK, 1, emptySet())
        assertEquals(1, roundTrip.drafts.size)

        val csv = """
            text,optionA,optionB,optionC,optionD,answer
            "Synonym of brave?","Coward","Bold","Weak","Slow","B"
        """.trimIndent()
        val csvRes = ImportParsers.parseCsv(csv, Subject.ENGLISH, 1, emptySet())
        assertEquals(1, csvRes.drafts.size)
        assertEquals(1, csvRes.drafts.first().correctIndex)

        val txt = """
            1. Capital of Bangladesh?
            A) Chattogram
            B) Dhaka
            C) Rajshahi
            D) Khulna
            Answer: B
        """.trimIndent()
        val txtRes = ImportParsers.parseTxt(txt, Subject.GK, 1, emptySet())
        assertEquals(1, txtRes.drafts.size)
        assertEquals(1, txtRes.drafts.first().correctIndex)
    }

    @Test
    fun `question markup encodes and extracts passage cleanly`() {
        val encoded = QuestionMarkup.encodeQuestionFields(
            stem = "What is the main idea?",
            passage = "Education builds a nation.",
            passageTitle = "Reading",
            explanation = "Clearly stated in line 1.",
            baseTags = listOf("reading")
        )
        val extracted = QuestionMarkup.extractFromQuestionFields(encoded.text, encoded.explanation)
        assertTrue(extracted.passage.contains("Education builds a nation."))
        assertTrue(extracted.stem.contains("What is the main idea?"))
        assertFalse(QuestionMarkup.stripMarkupForPlainText("<u>word</u>").contains("<u>"))
    }

    @Test
    fun `manifest preserves required permissions widgets and receivers`() {
        val pm = context.packageManager
        val pkg = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
        )
        val perms = pkg.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains("android.permission.INTERNET"))
        assertTrue(perms.contains("android.permission.ACCESS_NETWORK_STATE"))
        assertTrue(perms.contains("android.permission.POST_NOTIFICATIONS"))
        assertTrue(perms.contains("android.permission.RECEIVE_BOOT_COMPLETED"))
        assertFalse("Must not request RECORD_AUDIO", perms.contains("android.permission.RECORD_AUDIO"))

        val receivers = pkg.receivers?.map { it.name }.orEmpty()
        assertTrue(receivers.any { it.endsWith("ExamCountdownWidgetProvider") })
        assertTrue(receivers.any { it.endsWith("StudyProgressWidgetProvider") })
        assertTrue(receivers.any { it.endsWith("DailyReminderReceiver") })
        assertTrue(receivers.any { it.endsWith("BootReceiver") })

        val providers = pkg.providers?.map { it.authority }.orEmpty()
        assertTrue(providers.any { it.endsWith(".fileprovider") })
    }
}
