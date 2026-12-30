package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.example.data.model.Question
import com.example.data.model.QuestionMarkup
import java.io.File
import java.io.FileOutputStream

object QuestionSheetPdfExporter {

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val clean = QuestionMarkup.stripMarkupForPlainText(text).replace("\n", " ").trim()
        if (clean.isBlank()) return emptyList()
        val words = clean.split(Regex("\\s+"))
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) <= maxWidth) {
                current.clear()
                current.append(candidate)
            } else {
                if (current.isNotEmpty()) lines.add(current.toString())
                current = StringBuilder(word)
            }
        }
        if (current.isNotEmpty()) lines.add(current.toString())
        return lines
    }

    fun exportAndSharePdf(
        context: Context,
        title: String,
        questions: List<Question>
    ): Result<String> = runCatching {
        if (questions.isEmpty()) error("এক্সপোর্ট করার মতো কোনো প্রশ্ন নেই।")

        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        val maxTextWidth = pageWidth - margin * 2

        val doc = PdfDocument()
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 10.5f
        }
        val optPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 9.8f
        }
        val ansPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 9f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = 48f

        fun drawHeader() {
            canvas.drawText(title, margin, y, titlePaint)
            y += 16f
            canvas.drawText("রাহাত অ্যাডমিশন • মোট প্রশ্ন: ${questions.size}টি (উত্তরপত্রসহ)", margin, y, mutedPaint)
            y += 10f
            canvas.drawLine(margin, y, pageWidth - margin, y, mutedPaint)
            y += 18f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 44f) {
                canvas.drawText("পৃষ্ঠা $pageNum", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        drawHeader()

        val labels = listOf("ক", "খ", "গ", "ঘ")
        questions.take(150).forEachIndexed { idx, q ->
            val qLines = wrapText("${idx + 1}. ${q.extractedParts().stem}", bodyPaint, maxTextWidth)
            val opts = q.options()
            val estimatedHeight = (qLines.size * 14f) + 48f
            ensureSpace(estimatedHeight)

            qLines.forEach { line ->
                canvas.drawText(line, margin, y, bodyPaint)
                y += 14f
            }
            val row1 = "ক) ${opts.getOrElse(0) { "" }}     খ) ${opts.getOrElse(1) { "" }}"
            val row2 = "গ) ${opts.getOrElse(2) { "" }}     ঘ) ${opts.getOrElse(3) { "" }}"
            wrapText(row1, optPaint, maxTextWidth - 8f).forEach {
                canvas.drawText(it, margin + 8f, y, optPaint)
                y += 13f
            }
            wrapText(row2, optPaint, maxTextWidth - 8f).forEach {
                canvas.drawText(it, margin + 8f, y, optPaint)
                y += 13f
            }
            y += 8f
        }

        // Answer key section
        ensureSpace(48f)
        y += 8f
        canvas.drawLine(margin, y, pageWidth - margin, y, mutedPaint)
        y += 18f
        canvas.drawText("উত্তরপত্র (Answer Key)", margin, y, titlePaint)
        y += 18f

        val perRow = 5
        val colWidth = maxTextWidth / perRow
        questions.take(150).chunked(perRow).forEachIndexed { rowIdx, chunk ->
            ensureSpace(18f)
            chunk.forEachIndexed { cIdx, q ->
                val num = rowIdx * perRow + cIdx + 1
                val lbl = labels.getOrElse(q.safeCorrectIndex()) { "ক" }
                canvas.drawText("$num. $lbl", margin + (cIdx * colWidth), y, ansPaint)
            }
            y += 15f
        }

        canvas.drawText("পৃষ্ঠা $pageNum", pageWidth - margin - 40f, pageHeight - 20f, mutedPaint)
        doc.finishPage(page)

        val dir = File(context.cacheDir, "shared_results").apply { mkdirs() }
        val safeName = "rahat_question_sheet_${System.currentTimeMillis()}.pdf"
        val file = File(dir, safeName)
        FileOutputStream(file).use { out -> doc.writeTo(out) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "PDF প্রশ্নপত্র শেয়ার করুন").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        "PDF প্রশ্নপত্র সফলভাবে তৈরি হয়েছে!"
    }
}
