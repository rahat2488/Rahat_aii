package com.example.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object VocabSeedLoader {
    private val assetFiles = listOf(
        "vocab_d1_4.txt",
        "vocab_d5_8.txt",
        "vocab_d9_12.txt",
        "vocab_d13_16.txt"
    )

    suspend fun ensureSeeded(context: Context, vocabDao: VocabDao) = withContext(Dispatchers.IO) {
        if (vocabDao.seedCount() >= 1094) return@withContext
        val entries = ArrayList<VocabEntity>(1100)
        for (fileName in assetFiles) {
            context.assets.open(fileName).bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.forEach { raw ->
                    val line = raw.trim()
                    if (line.isNotEmpty()) {
                        val parts = line.split('|')
                        if (parts.size >= 5) {
                            val serial = parts[0].toIntOrNull() ?: return@forEach
                            val day = parts[1].toIntOrNull() ?: 1
                            val category = parts[2].trim()
                            val word = parts[3].trim()
                            val meaning = parts[4].trim()
                            val errata = parts.getOrNull(5)?.trim().orEmpty()
                            entries.add(
                                VocabEntity(
                                    id = "v_seed_$serial",
                                    serial = serial,
                                    dayNumber = day,
                                    category = category,
                                    word = word,
                                    meaning = meaning,
                                    errata = errata,
                                    isCustom = false
                                )
                            )
                        }
                    }
                }
            }
        }
        if (entries.isNotEmpty()) {
            vocabDao.insertAll(entries)
        }
    }
}
