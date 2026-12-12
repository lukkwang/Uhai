package com.aivisionapp.uhai.data

import android.util.Log
import com.aivisionapp.uhai.config.AppConfig
import com.aivisionapp.uhai.network.GeminiContent
import com.aivisionapp.uhai.network.GeminiGenerateContentRequest
import com.aivisionapp.uhai.network.GeminiHttpService
import com.aivisionapp.uhai.network.GeminiPart
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface GeminiHttpRepository {
    suspend fun generateText(
        prompt: String,
        apiKey: String,
        model: String = AppConfig.gemini_http_call_model_name
    ): String
}


class NetworkGeminiHttpRepository(
    private val geminiHttpService: GeminiHttpService
) : GeminiHttpRepository {
    override suspend fun generateText(
        prompt: String,
        apiKey: String,
        model: String
    ): String {
        val request = GeminiGenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(GeminiPart(text = prompt))
                )
            )
        )

        val response = geminiHttpService.generateContent(
            model = model,
            apiKey = apiKey,
            request = request
        )

//        val prettyJson = Json {
//            prettyPrint = true
//            ignoreUnknownKeys = true
//        }
//
//        Log.d("Gemini call json resonse:", prettyJson.encodeToString(response))

        return response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?: ""
    }
}
