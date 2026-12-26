package com.arabinote.app.data.remote

import android.util.Base64
import com.arabinote.app.data.model.ClassNoteContent
import com.arabinote.app.data.prefs.AppSettings
import com.arabinote.app.data.prefs.NoteLanguage
import com.arabinote.app.data.prefs.SessionMode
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
                            outputLanguage = settings.outputLanguage,
                            sessionMode = settings.sessionMode,
                            includeHarakat = settings.includeHarakat,
                            includeTransliteration = settings.includeTransliteration,
                            speakerOrTeacher = settings.teacherName,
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

            val model = AppSettings.normalizeModel(settings.modelName)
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
        outputLanguage: NoteLanguage,
        sessionMode: SessionMode,
        includeHarakat: Boolean,
        includeTransliteration: Boolean,
        speakerOrTeacher: String,
        extraContext: String
    ): String {
        val roleDescription = when (sessionMode) {
            SessionMode.CLASS -> "an expert academic note-taker and educator summarizing a class or lecture"
            SessionMode.CONFERENCE -> "an executive conference and meeting note-taker extracting main topics, decisions, speaker insights, and action items"
            SessionMode.LANGUAGE -> "an expert language teacher and linguist capturing vocabulary, grammar rules, pronunciations, and example sentences"
            SessionMode.GENERAL -> "a clear, concise note-taker turning any spoken talk, seminar, or conversation into structured notes"
        }

        val fieldGuidance = when (sessionMode) {
            SessionMode.CONFERENCE -> """
- "summary": 4–6 sentence executive overview of the conference/meeting.
- "keyPoints": Main topics, decisions, and key takeaways.
- "sections": Detailed breakdown by agenda topic or speaker ("heading", "explanationBn" as the detailed notes, "arabicSnippet" for any direct quote or key phrase, otherwise "").
- "vocabulary": Important terms, acronyms, KPIs, or named entities ("arabic" = term/acronym, "pronunciationBn" = category or short tag, "meaningBn" = clear explanation in ${outputLanguage.englishName}, "wordType" = type/topic, "pluralOrRoot" = related context if any).
- "grammarRules": Strategic frameworks, core takeaways, or key decisions ("ruleTitle", "explanationBn", "patternArabic" = formula/model if any, "exampleArabic" = direct quote/metric if any, "exampleMeaningBn" = implication/context).
- "examples": Notable quotes, case studies, or metrics mentioned.
- "boardNotes": Key content extracted from slides, charts, or whiteboard photos.
- "homework": Concrete action items, owners, deadlines, or follow-up tasks.
- "quickReviewQuestions": 3–5 follow-up questions or open points to verify.
            """.trimIndent()
            SessionMode.LANGUAGE -> """
- "summary": 4–6 sentence overview of what was taught in this language session.
- "keyPoints": Key takeaways and learning objectives.
- "sections": Detailed lesson explanations ("arabicSnippet" holds the target-language word/phrase/example).
- "vocabulary": New words taught ("arabic" = original word in target language${if (includeHarakat) ", include full diacritics/harakat for Arabic" else ""}, "pronunciationBn" = ${if (includeTransliteration) "easy pronunciation written in ${outputLanguage.englishName} script" else "empty string"}, "meaningBn" = meaning in ${outputLanguage.englishName}, "wordType" = part of speech, "pluralOrRoot" = plural/conjugation/root if mentioned).
- "grammarRules": Grammar rules or patterns ("patternArabic" = structure/formula, "exampleArabic" = target-language example, "exampleMeaningBn" = translation in ${outputLanguage.englishName}).
- "examples": Important target-language example sentences with pronunciation, meaning, and usage note.
- "boardNotes": Content written on the digital board/slides.
- "homework": Practice tasks or assignments.
- "quickReviewQuestions": 3–5 self-check quiz questions.
            """.trimIndent()
            else -> """
- "summary": 4–6 sentence concise overview of the session's main topics.
- "keyPoints": Most important bullet points and takeaways.
- "sections": Detailed topic-by-topic notes ("heading", "explanationBn" = thorough explanation in ${outputLanguage.englishName}, "arabicSnippet" = key quote, formula, or target-language snippet if applicable, otherwise "").
- "vocabulary": Key terms, definitions, formulas, or vocabulary ("arabic" = key term/word, "pronunciationBn" = short tag or pronunciation if helpful, "meaningBn" = clear definition/meaning in ${outputLanguage.englishName}, "wordType" = category/part of speech, "pluralOrRoot" = extra detail if any).
- "grammarRules": Core concepts, rules, laws, or formulas ("ruleTitle", "explanationBn" = clear explanation, "patternArabic" = formula/pattern/rule notation if any, "exampleArabic" = example if any, "exampleMeaningBn" = explanation/translation).
- "examples": Important examples, case studies, or sample sentences discussed.
- "boardNotes": Important content extracted from slide/board photos.
- "homework": Assignments, action items, or next steps mentioned.
- "quickReviewQuestions": 3–5 short review questions.
            """.trimIndent()
        }

        val sourceLine = buildString {
            if (hasAudio) append("a full audio recording")
            if (hasAudio && boardImageCount > 0) append(" and ")
            if (boardImageCount > 0) append("$boardImageCount slide/whiteboard photo(s)")
        }
        val speakerLine = if (speakerOrTeacher.isNotBlank()) "Speaker / Instructor: $speakerOrTeacher\n" else ""
        val extraLine = if (extraContext.isNotBlank()) "Extra user instructions: $extraContext\n" else ""

        return """
You are $roleDescription.
You are given $sourceLine. The audio or images may be in ANY language or mixed languages.
Listen and inspect carefully, then create clean, well-structured, accurate notes written in **${outputLanguage.englishName} (${outputLanguage.nativeName})**.

Session title (improve it based on the actual topic if generic/blank): "$classTitle"
Session mode: ${sessionMode.label}
$speakerLine$extraLine
Rules:
1. Write all explanations, summaries, headings, key points, action items, and review questions strictly in **${outputLanguage.englishName} (${outputLanguage.nativeName})**.
2. Preserve original terms, formulas, quotes, or foreign words faithfully where helpful. If Arabic words appear and diacritics are enabled (${includeHarakat}), include accurate harakat/tashkeel.
3. Do NOT invent facts that are not clearly supported by the audio or images. If a section has no relevant content, return an empty array `[]`.
4. If slide/board photos are attached, integrate their text, diagrams, formulas, or tables into `boardNotes` and the relevant sections.
5. Output ONLY valid JSON matching the exact schema below (no markdown code fences, no extra prose).

Field guidance:
$fieldGuidance

Required JSON schema (keep these exact JSON key names for app compatibility):
{
  "title": "Concise descriptive title in ${outputLanguage.englishName}",
  "topic": "Main topic/theme in ${outputLanguage.englishName}",
  "summary": "Clear 4-6 sentence summary in ${outputLanguage.englishName}",
  "keyPoints": ["point 1", "point 2"],
  "sections": [
    {
      "heading": "Topic heading",
      "explanationBn": "Detailed notes in ${outputLanguage.englishName}",
      "arabicSnippet": "Optional quote, formula, or original-language snippet"
    }
  ],
  "vocabulary": [
    {
      "arabic": "Key term / word / acronym",
      "pronunciationBn": "Pronunciation or short tag (optional)",
      "meaningBn": "Meaning / definition in ${outputLanguage.englishName}",
      "wordType": "Category / type (optional)",
      "pluralOrRoot": "Extra context / plural / root (optional)"
    }
  ],
  "grammarRules": [
    {
      "ruleTitle": "Concept / Rule / Decision title",
      "explanationBn": "Clear explanation in ${outputLanguage.englishName}",
      "patternArabic": "Optional formula / pattern / framework",
      "exampleArabic": "Optional example / quote",
      "exampleMeaningBn": "Example meaning / context in ${outputLanguage.englishName}"
    }
  ],
  "examples": [
    {
      "arabic": "Example sentence / quote / case study",
      "pronunciationBn": "Optional pronunciation / tag",
      "meaningBn": "Explanation / meaning in ${outputLanguage.englishName}",
      "noteBn": "Brief note (optional)"
    }
  ],
  "boardNotes": ["Key item extracted from slide/board photo"],
  "homework": ["Action item, deadline, or homework"],
  "quickReviewQuestions": ["Review question 1", "Review question 2"]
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
