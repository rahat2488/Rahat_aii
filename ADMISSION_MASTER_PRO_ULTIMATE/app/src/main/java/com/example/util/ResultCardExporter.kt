package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.AppConstants
import com.example.data.model.ExamHistory
import com.example.data.model.UserProfile
import com.example.ui.viewmodel.ExamResultSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ResultCardData(
    val title: String,
    val studentName: String,
    val hscRoll: String,
    val hscReg: String,
    val targetUnit: String,
    val score: Double,
    val maxScore: Double,
    val negativeMark: Double,
    val correctCount: Int,
    val wrongCount: Int,
    val skippedCount: Int,
    val elapsedSeconds: Long,
    val englishCorrect: Int,
    val englishTotal: Int,
    val banglaCorrect: Int,
    val banglaTotal: Int,
    val gkCorrect: Int,
    val gkTotal: Int,
    val dateText: String = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())
) {
    companion object {
        fun fromSummary(
            summary: ExamResultSummary,
            profile: UserProfile?,
            negativeMark: Double = 0.25
        ) = ResultCardData(
            title = summary.title,
            studentName = profile?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
            hscRoll = profile?.hscRoll.orEmpty(),
            hscReg = profile?.hscReg.orEmpty(),
            targetUnit = profile?.targetUnit.orEmpty(),
            score = summary.score,
            maxScore = summary.maxScore,
            negativeMark = negativeMark,
            correctCount = summary.correctCount,
            wrongCount = summary.wrongCount,
            skippedCount = summary.skippedCount,
            elapsedSeconds = summary.elapsedSeconds,
            englishCorrect = summary.englishCorrect,
            englishTotal = summary.englishTotal,
            banglaCorrect = summary.banglaCorrect,
            banglaTotal = summary.banglaTotal,
            gkCorrect = summary.gkCorrect,
            gkTotal = summary.gkTotal
        )

        fun fromHistory(
            item: ExamHistory,
            profile: UserProfile?
        ) = ResultCardData(
            title = item.title,
            studentName = profile?.displayName?.ifBlank { "শিক্ষার্থী" } ?: "শিক্ষার্থী",
            hscRoll = profile?.hscRoll.orEmpty(),
            hscReg = profile?.hscReg.orEmpty(),
            targetUnit = profile?.targetUnit.orEmpty(),
            score = item.score,
            maxScore = item.maxScore,
            negativeMark = item.negativeMark,
            correctCount = item.correctCount.toInt(),
            wrongCount = item.wrongCount.toInt(),
            skippedCount = item.skippedCount.toInt(),
            elapsedSeconds = item.elapsedSeconds,
            englishCorrect = item.englishCorrect.toInt(),
            englishTotal = item.englishTotal.toInt(),
            banglaCorrect = item.banglaCorrect.toInt(),
            banglaTotal = item.banglaTotal.toInt(),
            gkCorrect = item.gkCorrect.toInt(),
            gkTotal = item.gkTotal.toInt(),
            dateText = item.createdAt?.toDate()?.let {
                SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(it)
            } ?: SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())
        )
    }
}

object ResultCardExporter {

    private fun renderBitmap(context: Context, data: ResultCardData): Bitmap {
        val w = 1080
        val h = 1120
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                0xFF0A0D12.toInt(), 0xFF152236.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 6f
            color = 0xFFD4A23A.toInt()
        }
        canvas.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 36f, 36f, borderPaint)

        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.org_logo)
        if (logo != null) {
            val scaled = Bitmap.createScaledBitmap(logo, 110, 110, true)
            canvas.drawBitmap(scaled, 70f, 64f, null)
        }

        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF2CB6B.toInt()
            textSize = 40f
            typeface = Typeface.DEFAULT_BOLD
        }
        val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF9F6EE.toInt()
            textSize = 34f
            typeface = Typeface.DEFAULT_BOLD
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = 28f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFA7B0C0.toInt()
            textSize = 25f
        }
        val emeraldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF34B89B.toInt()
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
        }
        val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE05A66.toInt()
            textSize = 32f
            typeface = Typeface.DEFAULT_BOLD
        }

        canvas.drawText(AppConstants.APP_NAME, 204f, 110f, goldPaint)
        canvas.drawText("ডিজিটাল রেজাল্ট কার্ড • ${data.dateText}", 204f, 152f, mutedPaint)

        // Student info box
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF131D2D.toInt() }
        canvas.drawRoundRect(RectF(66f, 208f, w - 66f, 340f), 22f, 22f, cardPaint)
        canvas.drawText("শিক্ষার্থী: ${data.studentName}", 96f, 260f, whitePaint)
        val metaLine = buildString {
            if (data.hscRoll.isNotBlank()) append("রোল: ${data.hscRoll}   ")
            if (data.hscReg.isNotBlank()) append("রেজি: ${data.hscReg}   ")
            if (data.targetUnit.isNotBlank()) append("ইউনিট: ${data.targetUnit}")
            if (isEmpty()) append(AppConstants.ORG_NAME)
        }
        canvas.drawText(metaLine, 96f, 308f, mutedPaint)

        // Exam title
        canvas.drawText(data.title.take(42), 70f, 405f, whitePaint)

        // Big score
        val scorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF2CB6B.toInt()
            textSize = 104f
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
        canvas.drawText("%.2f / %.0f".format(data.score, data.maxScore), 70f, 520f, scorePaint)

        val negDeduction = data.wrongCount * data.negativeMark
        val attempted = (data.correctCount + data.wrongCount).coerceAtLeast(1)
        val accuracy = (data.correctCount * 100.0 / attempted)
        val timeText = "%d মি. %02d সে.".format(data.elapsedSeconds / 60L, data.elapsedSeconds % 60L)
        canvas.drawText(
            "সময়: $timeText   •   সঠিকতা: %.0f%%   •   নেগেটিভ কর্তন: -%.2f".format(accuracy, negDeduction),
            70f,
            572f,
            mutedPaint
        )

        // Stat pills
        canvas.drawRoundRect(RectF(66f, 610f, 370f, 718f), 20f, 20f, cardPaint)
        canvas.drawRoundRect(RectF(390f, 610f, 694f, 718f), 20f, 20f, cardPaint)
        canvas.drawRoundRect(RectF(714f, 610f, w - 66f, 718f), 20f, 20f, cardPaint)

        canvas.drawText("সঠিক: ${data.correctCount}", 118f, 676f, emeraldPaint)
        canvas.drawText("ভুল: ${data.wrongCount}", 458f, 676f, redPaint)
        canvas.drawText("স্কিপ: ${data.skippedCount}", 768f, 676f, bodyPaint)

        // Subject breakdown
        canvas.drawText("বিষয়ভিত্তিক বিশ্লেষণ", 70f, 786f, goldPaint.apply { textSize = 32f })
        var y = 842f
        val barTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF233046.toInt() }
        val subjects = listOf(
            Triple("English", data.englishCorrect to data.englishTotal, 0xFF34B89B.toInt()),
            Triple("বাংলা", data.banglaCorrect to data.banglaTotal, 0xFFF2CB6B.toInt()),
            Triple("সাধারণ জ্ঞান", data.gkCorrect to data.gkTotal, 0xFF60A5FA.toInt())
        )
        subjects.forEach { (label, pair, color) ->
            if (pair.second > 0) {
                val pct = (pair.first.toFloat() / pair.second.toFloat()).coerceIn(0f, 1f)
                canvas.drawText("$label: ${pair.first}/${pair.second} (${(pct * 100).toInt()}%)", 70f, y, bodyPaint)
                canvas.drawRoundRect(RectF(70f, y + 14f, w - 70f, y + 34f), 10f, 10f, barTrack)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                val fillRight = 70f + ((w - 140f) * pct)
                canvas.drawRoundRect(RectF(70f, y + 14f, fillRight.coerceAtLeast(80f), y + 34f), 10f, 10f, fill)
                y += 74f
            }
        }

        // Footer
        canvas.drawText(AppConstants.ORG_NAME + " • " + AppConstants.ORG_TAGLINE, 70f, h - 70f, mutedPaint)
        return bitmap
    }

    fun savePng(context: Context, data: ResultCardData): Boolean {
        return try {
            val bitmap = renderBitmap(context, data)
            val filename = "RahatAI_Result_${System.currentTimeMillis()}.png"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RahatAI")
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun sharePng(context: Context, data: ResultCardData): Boolean {
        return try {
            val bitmap = renderBitmap(context, data)
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "rahat_result_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${data.title} — স্কোর: %.2f/%.0f".format(data.score, data.maxScore))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "রেজাল্ট কার্ড শেয়ার করুন"))
            true
        } catch (_: Exception) {
            false
        }
    }

    fun savePdf(context: Context, data: ResultCardData): Boolean {
        return try {
            val bitmap = renderBitmap(context, data)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val dest = RectF(24f, 40f, 571f, 608f)
            page.canvas.drawColor(0xFF0A0D12.toInt())
            page.canvas.drawBitmap(bitmap, null, dest, null)
            doc.finishPage(page)

            val filename = "RahatAI_Report_${System.currentTimeMillis()}.pdf"
            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, filename)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/RahatAI")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: run { doc.close(); return false }
                context.contentResolver.openOutputStream(uri)?.use { out -> doc.writeTo(out) }
                true
            } else {
                val dir = File(context.filesDir, "reports").apply { mkdirs() }
                FileOutputStream(File(dir, filename)).use { out -> doc.writeTo(out) }
                true
            }
            doc.close()
            saved
        } catch (_: Exception) {
            false
        }
    }

    fun sharePdf(context: Context, data: ResultCardData): Boolean {
        return try {
            val bitmap = renderBitmap(context, data)
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val dest = RectF(24f, 40f, 571f, 608f)
            page.canvas.drawColor(0xFF0A0D12.toInt())
            page.canvas.drawBitmap(bitmap, null, dest, null)
            doc.finishPage(page)

            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "rahat_report_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "${data.title} — ডিজিটাল PDF রিপোর্ট")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "PDF রিপোর্ট শেয়ার করুন"))
            true
        } catch (_: Exception) {
            false
        }
    }
}
