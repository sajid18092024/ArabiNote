package com.arabinote.app.data.remote

import android.util.Base64
import com.arabinote.app.data.model.ClassNoteContent
import com.arabinote.app.data.prefs.AppSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

data class GeneratedNoteResult(
    val content: ClassNoteContent,
    val rawText: String
)

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(240, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    suspend fun generateClassNote(
        settings: AppSettings,
        classTitle: String,
        audioFile: File?,
        boardImageFiles: List<File>,
        extraContext: String = "",
        onProgress: (String) -> Unit
    ): GeneratedNoteResult = withContext(Dispatchers.IO) {
        val apiKey = settings.apiKey.trim()
        if (apiKey.isEmpty()) {
            throw IllegalStateException("Gemini API Key পাওয়া যায়নি। Settings থেকে আপনার Google AI Studio ফ্রি API Key বসান।")
        }

        if ((audioFile == null || !audioFile.exists()) && boardImageFiles.isEmpty()) {
            throw IllegalStateException("কোনো অডিও রেকর্ডিং বা বোর্ডের ছবি পাওয়া যায়নি।")
        }

        val uploadedFiles = mutableListOf<UploadedFile>()
        try {
            val parts = mutableListOf<JsonObject>()

            // 1. Upload audio via Gemini Resumable File API (safe for long classes)
            if (audioFile != null && audioFile.exists() && audioFile.length() > 0L) {
                onProgress("ক্লাসের অডিও আপলোড হচ্ছে...")
                val mimeType = detectAudioMimeType(audioFile)
                val uploaded = uploadFileResumable(apiKey, audioFile, mimeType)
                uploadedFiles.add(uploaded)

                onProgress("অডিও প্রসেস করা হচ্ছে...")
                val readyFile = waitUntilFileActive(apiKey, uploaded)
                parts.add(
                    buildJsonObject {
                        put(
                            "file_data",
                            buildJsonObject {
                                put("mime_type", readyFile.mimeType)
                                put("file_uri", readyFile.uri)
                            }
                        )
                    }
                )
            }

            // 2. Attach board images (inline base64 if small, otherwise File API)
            boardImageFiles.forEachIndexed { index, imgFile ->
                if (imgFile.exists() && imgFile.length() > 0L) {
                    onProgress("বোর্ডের ছবি (${index + 1}/${boardImageFiles.size}) যোগ হচ্ছে...")
                    val mime = detectImageMimeType(imgFile)
                    if (imgFile.length() <= 3_500_000L) {
                        val b64 = Base64.encodeToString(imgFile.readBytes(), Base64.NO_WRAP)
                        parts.add(
                            buildJsonObject {
                                put(
                                    "inline_data",
                                    buildJsonObject {
                                        put("mime_type", mime)
                                        put("data", b64)
                                    }
                                )
                            }
                        )
                    } else {
                        val uploaded = uploadFileResumable(apiKey, imgFile, mime)
                        uploadedFiles.add(uploaded)
                        val ready = waitUntilFileActive(apiKey, uploaded)
                        parts.add(
                            buildJsonObject {
                                put(
                                    "file_data",
                                    buildJsonObject {
                                        put("mime_type", ready.mimeType)
                                        put("file_uri", ready.uri)
                                    }
                                )
                            }
                        )
                    }
                }
            }

            // 3. Add prompt instructions
            parts.add(
                buildJsonObject {
                    put(
                        "text",
                        buildPrompt(
                            classTitle = classTitle,
                            hasAudio = audioFile != null && audioFile.exists(),
                            boardImageCount = boardImageFiles.count { it.exists() },
                            includeHarakat = settings.includeHarakat,
                            includeTransliteration = settings.includeTransliteration,
                            teacherName = settings.teacherName,
                            extraContext = extraContext
                        )
                    )
                }
            )

            // 4. Call generateContent
            onProgress("বিস্তারিত আরবি ও বাংলা নোট তৈরি হচ্ছে...")
            val requestBodyJson = buildJsonObject {
                put(
                    "contents",
                    buildJsonArray {
                        add(
                            buildJsonObject {
                                put("role", "user")
                                put("parts", JsonArray(parts))
                            }
                        )
                    }
                )
                put(
                    "generationConfig",
                    buildJsonObject {
                        put("temperature", 0.25)
                        put("response_mime_type", "application/json")
                    }
                )
            }

            val model = settings.modelName.ifBlank { AppSettings.DEFAULT_MODEL }
            val endpoint = "$BASE_URL/v1beta/models/$model:generateContent?key=$apiKey"
            val request = Request.Builder()
                .url(endpoint)
                .post(requestBodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val rawResponse = client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException(extractFriendlyApiError(response.code, body))
                }
                body
            }

            val textOutput = extractCandidateText(rawResponse)
            val parsed = parseClassNoteContent(textOutput, classTitle)

            GeneratedNoteResult(content = parsed, rawText = textOutput)
        } finally {
            // Best-effort cleanup of uploaded temp files from Gemini storage
            uploadedFiles.forEach { file ->
                try {
                    deleteRemoteFile(apiKey, file.name)
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun uploadFileResumable(
        apiKey: String,
        file: File,
        mimeType: String
    ): UploadedFile {
        val initMetadata = buildJsonObject {
            put(
                "file",
                buildJsonObject {
                    put("display_name", file.name)
                }
            )
        }.toString()

        val startRequest = Request.Builder()
            .url("$BASE_URL/upload/v1beta/files?key=$apiKey")
            .header("X-Goog-Upload-Protocol", "resumable")
            .header("X-Goog-Upload-Command", "start")
            .header("X-Goog-Upload-Header-Content-Length", file.length().toString())
            .header("X-Goog-Upload-Header-Content-Type", mimeType)
            .post(initMetadata.toRequestBody(JSON_MEDIA_TYPE))
            .build()

        val uploadUrl = client.newCall(startRequest).execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string().orEmpty()
                throw IOException("ফাইল আপলোড শুরু করা যায়নি: ${extractFriendlyApiError(response.code, errBody)}")
            }
            response.header("X-Goog-Upload-URL")
                ?: throw IOException("Upload URL পাওয়া যায়নি।")
        }

        val uploadRequest = Request.Builder()
            .url(uploadUrl)
            .header("Content-Length", file.length().toString())
            .header("X-Goog-Upload-Offset", "0")
            .header("X-Goog-Upload-Command", "upload, finalize")
            .post(file.asRequestBody(mimeType.toMediaType()))
            .build()

        client.newCall(uploadRequest).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("ফাইল আপলোড ব্যর্থ হয়েছে: ${extractFriendlyApiError(response.code, body)}")
            }
            val root = json.parseToJsonElement(body).jsonObject
            val fileObj = root["file"]?.jsonObject ?: root
            return UploadedFile(
                name = fileObj["name"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                uri = fileObj["uri"]?.jsonPrimitive?.contentOrNull
                    ?: throw IOException("Uploaded file URI পাওয়া যায়নি।"),
                mimeType = fileObj["mimeType"]?.jsonPrimitive?.contentOrNull ?: mimeType,
                state = fileObj["state"]?.jsonPrimitive?.contentOrNull ?: "ACTIVE"
            )
        }
    }

    private suspend fun waitUntilFileActive(apiKey: String, uploaded: UploadedFile): UploadedFile {
        var current = uploaded
        var attempts = 0
        while (current.state.equals("PROCESSING", ignoreCase = true) && attempts < 60) {
            delay(2000)
            attempts++
            val req = Request.Builder()
                .url("$BASE_URL/v1beta/${current.name}?key=$apiKey")
                .get()
                .build()
            client.newCall(req).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("ফাইল স্ট্যাটাস চেক ব্যর্থ হয়েছে: ${extractFriendlyApiError(response.code, body)}")
                }
                val fileObj = json.parseToJsonElement(body).jsonObject
                current = current.copy(
                    state = fileObj["state"]?.jsonPrimitive?.contentOrNull ?: "ACTIVE",
                    uri = fileObj["uri"]?.jsonPrimitive?.contentOrNull ?: current.uri
                )
            }
        }
        if (current.state.equals("FAILED", ignoreCase = true)) {
            throw IOException("Gemini অডিও ফাইলটি প্রসেস করতে পারেনি। অনুগ্রহ করে আবার চেষ্টা করুন।")
        }
        return current
    }

    private fun deleteRemoteFile(apiKey: String, fileName: String) {
        if (fileName.isBlank()) return
        val req = Request.Builder()
            .url("$BASE_URL/v1beta/$fileName?key=$apiKey")
            .delete()
            .build()
        client.newCall(req).execute().close()
    }

    private fun extractCandidateText(rawResponse: String): String {
        val root = json.parseToJsonElement(rawResponse).jsonObject
        val candidates = root["candidates"]?.jsonArray
        if (candidates.isNullOrEmpty()) {
            throw IOException("Gemini থেকে কোনো উত্তর পাওয়া যায়নি। অডিওটি স্পষ্ট কি না যাচাই করুন।")
        }
        val first = candidates[0].jsonObject
        val parts = first["content"]?.jsonObject?.get("parts")?.jsonArray
        val text = parts?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
            ?.joinToString("\n")
            ?.trim()
            .orEmpty()
        if (text.isEmpty()) {
            throw IOException("নোটের কনটেন্ট খালি এসেছে।")
        }
        return text
    }

    private fun parseClassNoteContent(rawText: String, fallbackTitle: String): ClassNoteContent {
        val cleaned = rawText
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        return try {
            val parsed = json.decodeFromString<ClassNoteContent>(cleaned)
            if (parsed.title.isBlank()) parsed.copy(title = fallbackTitle) else parsed
        } catch (_: Exception) {
            ClassNoteContent(
                title = fallbackTitle,
                topic = "আরবি ক্লাস নোট",
                summary = cleaned.take(1200)
            )
        }
    }

    private fun extractFriendlyApiError(code: Int, body: String): String {
        val detail = try {
            val obj = json.parseToJsonElement(body).jsonObject
            obj["error"]?.jsonObject?.get("message")?.jsonPrimitive?.contentOrNull ?: body
        } catch (_: Exception) {
            body
        }
        return when (code) {
            400 -> "ভুল রিকোয়েস্ট বা ফরম্যাট (HTTP 400): $detail"
            401, 403 -> "আপনার API Key সঠিক নয় বা অনুমতি নেই (HTTP $code)। Settings-এ গিয়ে Key যাচাই করুন।"
            429 -> "ফ্রি টিয়ারের লিমিট সাময়িকভাবে শেষ (HTTP 429)। কিছুক্ষণ পর আবার চেষ্টা করুন।"
            else -> "সার্ভার ত্রুটি (HTTP $code): ${detail.take(220)}"
        }
    }

    private fun detectAudioMimeType(file: File): String = when (file.extension.lowercase()) {
        "m4a", "mp4" -> "audio/mp4"
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "ogg" -> "audio/ogg"
        "aac" -> "audio/aac"
        "webm" -> "audio/webm"
        else -> "audio/mp4"
    }

    private fun detectImageMimeType(file: File): String = when (file.extension.lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        else -> "image/jpeg"
    }

    private fun buildPrompt(
        classTitle: String,
        hasAudio: Boolean,
        boardImageCount: Int,
        includeHarakat: Boolean,
        includeTransliteration: Boolean,
        teacherName: String,
        extraContext: String
    ): String {
        val harakatRule = if (includeHarakat) {
            "প্রতিটি আরবি শব্দ ও বাক্যে অবশ্যই সঠিক হরকত (تَشْكِيل / জবর-জের-পেশ-সুকুন-তাশদীদ) যুক্ত করবে।"
        } else {
            "সাধারণ ও স্পষ্ট আরবি বানানে লিখবে।"
        }
        val translitRule = if (includeTransliteration) {
            "প্রতিটি নতুন শব্দ ও উদাহরণ বাক্যের বাংলা উচ্চারণ (pronunciationBn) সহজভাবে লিখে দেবে।"
        } else {
            "pronunciationBn ফাঁকা স্ট্রিং (\"\") রাখতে পারো।"
        }
        val sourceLine = buildString {
            if (hasAudio) append("ক্লাসের পূর্ণ অডিও রেকর্ডিং")
            if (hasAudio && boardImageCount > 0) append(" এবং ")
            if (boardImageCount > 0) append("ডিজিটাল বোর্ডের $boardImageCount টি ছবি")
        }
        val teacherLine = if (teacherName.isNotBlank()) "শিক্ষকের নাম: $teacherName।\n" else ""
        val extraLine = if (extraContext.isNotBlank()) "শিক্ষার্থীর অতিরিক্ত নির্দেশনা: $extraContext\n" else ""

        return """
তুমি একজন দক্ষ আরবি ভাষা ও ব্যাকরণ (নাহু-সরফ) শিক্ষক এবং নোট-মেকার।
তোমাকে $sourceLine দেওয়া হয়েছে। এটি মনোযোগ দিয়ে শুনে/দেখে একজন বাংলাভাষী শিক্ষার্থীর জন্য অত্যন্ত গুছানো, বিস্তারিত এবং পরীক্ষায় পড়ার উপযোগী ক্লাস নোট তৈরি করো।

ক্লাসের শিরোনাম (যদি খালি বা সাধারণ হয় তবে বিষয় অনুযায়ী সুন্দর নাম দাও): "$classTitle"
$teacherLine$extraLine
নিয়মাবলি:
1. $harakatRule
2. ব্যাখ্যা ও অর্থ সম্পূর্ণ সহজ, প্রাঞ্জল বাংলা ভাষায় লিখবে।
3. $translitRule
4. বোর্ডের ছবি থাকলে তাতে লেখা আরবি শব্দ, টেবিল, নিয়ম ও উদাহরণগুলো অবশ্যই boardNotes ও সংশ্লিষ্ট সেকশনে যুক্ত করবে।
5. কোনো তথ্য অস্পষ্ট হলে অনুমান করে ভুল কিছু লিখবে না; যা নিশ্চিতভাবে শোনা/দেখা গেছে তা বিস্তারিতভাবে সাজিয়ে লিখবে।
6. শুধু বৈধ JSON আউটপুট দেবে (কোনো Markdown code fence বা অতিরিক্ত কথা ছাড়া)।

JSON স্কিমা:
{
  "title": "ক্লাসের সুন্দর শিরোনাম (বাংলা/আরবি)",
  "topic": "মূল বিষয়বস্তু (যেমন: ইসম, ফেইল, হরফ / মুবতাদা ও খবর)",
  "summary": "আজকের পুরো ক্লাসের ৪-৬ লাইনের পরিষ্কার সারসংক্ষেপ (বাংলায়)",
  "keyPoints": ["মূল পয়েন্ট ১", "মূল পয়েন্ট ২"],
  "sections": [
    {
      "heading": "আলোচনার শিরোনাম",
      "explanationBn": "বিস্তারিত বাংলা ব্যাখ্যা",
      "arabicSnippet": "প্রাসঙ্গিক আরবি উদাহরণ বা বাক্যাংশ"
    }
  ],
  "vocabulary": [
    {
      "arabic": "আরবি শব্দ (হরকতসহ)",
      "pronunciationBn": "বাংলা উচ্চারণ",
      "meaningBn": "বাংলা অর্থ",
      "wordType": "ইসম / ফেইল / হরফ ইত্যাদি",
      "pluralOrRoot": "বহুবচন বা মূল ধাতু (যদি থাকে)"
    }
  ],
  "grammarRules": [
    {
      "ruleTitle": "গ্রামার নিয়মের নাম",
      "explanationBn": "নিয়মটির সহজ বাংলা ব্যাখ্যা",
      "patternArabic": "গঠন বা সূত্র (আরবিতে, থাকলে)",
      "exampleArabic": "উদাহরণ বাক্য (আরবি)",
      "exampleMeaningBn": "উদাহরণের বাংলা অর্থ"
    }
  ],
  "examples": [
    {
      "arabic": "ক্লাসে বলা গুরুত্বপূর্ণ আরবি বাক্য",
      "pronunciationBn": "বাংলা উচ্চারণ",
      "meaningBn": "বাংলা অর্থ",
      "noteBn": "সংক্ষিপ্ত ব্যাকরণগত বা ব্যবহারিক নোট"
    }
  ],
  "boardNotes": ["ডিজিটাল বোর্ডে লেখা গুরুত্বপূর্ণ পয়েন্ট বা উদাহরণ"],
  "homework": ["শিক্ষক যদি কোনো বাড়ির কাজ বা প্র্যাকটিস বলে থাকেন"],
  "quickReviewQuestions": ["নিজেকে যাচাই করার জন্য ৩-৫টি সংক্ষিপ্ত প্রশ্ন"]
}
        """.trimIndent()
    }

    private data class UploadedFile(
        val name: String,
        val uri: String,
        val mimeType: String,
        val state: String
    )

    companion object {
        private const val BASE_URL = "https://generativelanguage.googleapis.com"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
