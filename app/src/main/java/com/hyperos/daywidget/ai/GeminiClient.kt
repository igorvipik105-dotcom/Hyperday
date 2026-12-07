package com.hyperos.daywidget.ai

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit

object GeminiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun ask(
        apiKey: String,
        model: String,
        promptText: String,
        bitmap: Bitmap?
    ): String = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext "Укажи Gemini API ключ во вкладке «Настройки»."
        }

        val parts = JSONArray()
        val systemPrompt = """
            Ты быстрый школьный помощник. Отвечай на русском языке чётко и без воды.
            Формат ответа:
            БЫСТРЫЙ ОТВЕТ: [сразу точный ответ / решение]
            ПОДРОБНО: [краткое пояснение в 2-4 шага]
            Запрос ученика: ${promptText.ifBlank { "Реши задание с фото и дай быстрый ответ." }}
        """.trimIndent()

        parts.put(JSONObject().put("text", systemPrompt))

        if (bitmap != null) {
            val base64 = compressToBase64(bitmap, 1024)
            parts.put(
                JSONObject().put(
                    "inline_data",
                    JSONObject()
                        .put("mime_type", "image/jpeg")
                        .put("data", base64)
                )
            )
        }

        val bodyJson = JSONObject().put(
            "contents",
            JSONArray().put(JSONObject().put("parts", parts))
        )

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val request = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return@withContext "Ошибка API (${response.code}): $raw"
            }
            val json = JSONObject(raw)
            json.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                ?: "Пустой ответ от модели"
        }
    }

    private fun compressToBase64(src: Bitmap, maxDim: Int): String {
        val ratio = minOf(maxDim.toFloat() / src.width, maxDim.toFloat() / src.height, 1f)
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}
