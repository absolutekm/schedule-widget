package com.example.schedulewidget

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

object VisionImporter {

    private const val ENDPOINT = "https://api.openai.com/v1/chat/completions"

    private const val PROMPT = """
Ты — парсер школьного расписания. На фото — расписание уроков по дням недели.
Верни СТРОГО JSON без пояснений, без markdown-обёрток, в формате:
{
  "mon":[{"n":1,"start":"08:00","end":"08:40","room":"42","subject":"Русский язык"}],
  "tue":[],"wed":[],"thu":[],"fri":[],"sat":[],"sun":[]
}
Правила:
- дни: mon=Пн, tue=Вт, wed=Ср, thu=Чт, fri=Пт, sat=Сб, sun=Вс
- если день пустой — []
- время в HH:MM
- кабинет как строка, если нет — ""
- предмет как в расписании
- ничего кроме JSON
"""

    suspend fun import(apiKey: String, bitmap: Bitmap): Map<String, List<Lesson>> =
        withContext(Dispatchers.IO) {

            val b64 = bitmapToBase64(bitmap)
            val payload = JsonObject().apply {
                addProperty("model", "gpt-4o-mini")
                addProperty("max_tokens", 2000)
                add("messages", JsonArray().apply {
                    add(JsonObject().apply {
                        addProperty("role", "user")
                        add("content", JsonArray().apply {
                            add(JsonObject().apply {
                                addProperty("type", "text")
                                addProperty("text", PROMPT)
                            })
                            add(JsonObject().apply {
                                addProperty("type", "image_url")
                                add("image_url", JsonObject().apply {
                                    addProperty("url", "data:image/jpeg;base64,$b64")
                                })
                            })
                        })
                    })
                })
            }

            val client = OkHttpClient()
            val req = Request.Builder()
                .url(ENDPOINT)
                .addHeader("Authorization", "Bearer $apiKey")
                .addHeader("Content-Type", "application/json")
                .post(Gson().toJson(payload).toRequestBody("application/json".toMediaType()))
                .build()

            val resp = client.newCall(req).execute()
            val body = resp.body?.string() ?: ""
            if (!resp.isSuccessful) {
                Log.e("VisionImporter", "HTTP ${resp.code}: $body")
                throw Exception("API вернул ${resp.code}: ${body.take(200)}")
            }

            val root = JSONObject(body)
            val content = root.getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")

            parseScheduleJson(content)
        }

    private fun bitmapToBase64(bmp: Bitmap): String {
        val out = ByteArrayOutputStream()
        val scaled = Bitmap.createScaledBitmap(bmp, 1024, (1024f * bmp.height / bmp.width).toInt(), true)
        scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun parseScheduleJson(raw: String): Map<String, List<Lesson>> {
        var s = raw.trim()
        if (s.startsWith("```")) {
            s = s.substringAfter("\n").substringBeforeLast("```")
        }
        val root = JSONObject(s)
        val result = mutableMapOf<String, List<Lesson>>()
        for (day in listOf("mon","tue","wed","thu","fri","sat","sun")) {
            val arr = root.optJSONArray(day) ?: JSONArray()
            val list = mutableListOf<Lesson>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Lesson(
                        n = o.optInt("n", i + 1),
                        start = o.optString("start", "08:00"),
                        end = o.optString("end", "08:40"),
                        room = o.optString("room", ""),
                        subject = o.optString("subject", "")
                    )
                )
            }
            result[day] = list
        }
        return result
    }
}