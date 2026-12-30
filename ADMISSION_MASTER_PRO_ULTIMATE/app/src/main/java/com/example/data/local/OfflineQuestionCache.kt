package com.example.data.local

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.example.data.model.Question
import com.example.data.model.VaultFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private const val OFFLINE_CACHE_FILE = "offline_questions_cache.json"

/**
 * Lightweight local JSON cache so students can browse and practice downloaded
 * Question Bank & Model Test sets even without an active internet connection.
 */
object OfflineQuestionCache {

    suspend fun saveQuestions(context: Context, questions: List<Question>) = withContext(Dispatchers.IO) {
        if (questions.isEmpty()) return@withContext
        runCatching {
            val arr = JSONArray()
            questions.forEach { q ->
                val obj = JSONObject().apply {
                    put("id", q.id)
                    put("text", q.text)
                    put("optionA", q.optionA)
                    put("optionB", q.optionB)
                    put("optionC", q.optionC)
                    put("optionD", q.optionD)
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                    put("subject", q.subject)
                    put("topic", q.topic)
                    put("dayNumber", q.dayNumber)
                    put("source", q.source)
                    put("difficulty", q.difficulty)
                    put("vaultFileId", q.vaultFileId)
                    put("tags", JSONArray(q.tags))
                    put("visibility", q.visibility)
                    put("createdBy", q.createdBy)
                    put("fingerprint", q.fingerprint)
                }
                arr.put(obj)
            }
            val file = File(context.filesDir, OFFLINE_CACHE_FILE)
            file.writeText(arr.toString())
        }
    }

    suspend fun loadQuestions(context: Context): List<Question> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(context.filesDir, OFFLINE_CACHE_FILE)
            if (!file.exists()) return@runCatching emptyList()
            val arr = JSONArray(file.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val tagsArr = obj.optJSONArray("tags")
                    val tags = if (tagsArr != null) {
                        (0 until tagsArr.length()).mapNotNull { idx -> tagsArr.optString(idx).takeIf { it.isNotBlank() } }
                    } else emptyList()
                    add(
                        Question(
                            id = obj.optString("id"),
                            text = obj.optString("text"),
                            optionA = obj.optString("optionA"),
                            optionB = obj.optString("optionB"),
                            optionC = obj.optString("optionC"),
                            optionD = obj.optString("optionD"),
                            correctIndex = obj.optLong("correctIndex", 0L),
                            explanation = obj.optString("explanation"),
                            subject = obj.optString("subject", "MIXED"),
                            topic = obj.optString("topic"),
                            dayNumber = obj.optLong("dayNumber", 0L),
                            source = obj.optString("source"),
                            difficulty = obj.optString("difficulty", "MEDIUM"),
                            vaultFileId = obj.optString("vaultFileId"),
                            tags = tags,
                            visibility = obj.optString("visibility", "org"),
                            createdBy = obj.optString("createdBy"),
                            fingerprint = obj.optString("fingerprint")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun getCacheSizeKb(context: Context): Long {
        val file = File(context.filesDir, OFFLINE_CACHE_FILE)
        return if (file.exists()) (file.length() / 1024L).coerceAtLeast(1L) else 0L
    }

    suspend fun clearCache(context: Context) = withContext(Dispatchers.IO) {
        runCatching { File(context.filesDir, OFFLINE_CACHE_FILE).delete() }
    }
}

fun isCurrentlyOnline(context: Context): Boolean {
    val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

fun observeConnectivity(context: Context): Flow<Boolean> = callbackFlow {
    val cm = context.getSystemService(ConnectivityManager::class.java)
    if (cm == null) {
        trySend(true)
        awaitClose { }
        return@callbackFlow
    }
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            trySend(true)
        }

        override fun onLost(network: Network) {
            trySend(isCurrentlyOnline(context))
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        }
    }
    trySend(isCurrentlyOnline(context))
    val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
    runCatching { cm.registerNetworkCallback(request, callback) }
    awaitClose { runCatching { cm.unregisterNetworkCallback(callback) } }
}

private const val OFFLINE_VAULT_FILE = "offline_vault_cache.json"

suspend fun saveVaultFilesCache(context: Context, files: List<VaultFile>) = withContext(Dispatchers.IO) {
    if (files.isEmpty()) return@withContext
    runCatching {
        val arr = JSONArray()
        files.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("id", f.id)
                    put("title", f.title)
                    put("fileName", f.fileName)
                    put("fileType", f.fileType)
                    put("category", f.category)
                    put("subject", f.subject)
                    put("dayNumber", f.dayNumber)
                    put("questionCount", f.questionCount)
                    put("visibility", f.visibility)
                    put("createdBy", f.createdBy)
                }
            )
        }
        File(context.filesDir, OFFLINE_VAULT_FILE).writeText(arr.toString())
    }
}

suspend fun loadVaultFilesCache(context: Context): List<VaultFile> = withContext(Dispatchers.IO) {
    runCatching {
        val file = File(context.filesDir, OFFLINE_VAULT_FILE)
        if (!file.exists()) return@runCatching emptyList()
        val arr = JSONArray(file.readText())
        buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    VaultFile(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        fileName = obj.optString("fileName"),
                        fileType = obj.optString("fileType", "JSON"),
                        category = obj.optString("category", "QUESTION_BANK"),
                        subject = obj.optString("subject", "MIXED"),
                        dayNumber = obj.optLong("dayNumber", 0L),
                        questionCount = obj.optLong("questionCount", 0L),
                        visibility = obj.optString("visibility", "org"),
                        createdBy = obj.optString("createdBy")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}
