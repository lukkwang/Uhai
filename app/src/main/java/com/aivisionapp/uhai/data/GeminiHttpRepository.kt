package com.aivisionapp.uhai.data

import android.util.Base64
import android.util.Log
import com.aivisionapp.uhai.config.AppConfig
import com.aivisionapp.uhai.network.GeminiContent
import com.aivisionapp.uhai.network.GeminiGenerateContentRequest
import com.aivisionapp.uhai.network.GeminiHttpService
import com.aivisionapp.uhai.network.GeminiInlineData
import com.aivisionapp.uhai.network.GeminiPart
import org.json.JSONObject

data class BoundingBox2D(
    val top: Int,
    val left: Int,
    val bottom: Int,
    val right: Int
)

data class AnimalDetectionItem(
    val species: String,
    val breed: String,
    val count: Int,
    val confidence: Double,
    val box2d: List<BoundingBox2D>
)

data class AnimalDetectionResult(
    val detections: List<AnimalDetectionItem>
)

interface GeminiHttpRepository {
    suspend fun generateText(
        prompt: String,
        apiKey: String,
        model: String = AppConfig.gemini_http_call_model_name
    ): String

    suspend fun generateWithImage(
        prompt: String,
        imageBytes: ByteArray,
        mimeType: String = "image/jpeg",
        apiKey: String,
        model: String = AppConfig.gemini_http_call_model_name
    ): AnimalDetectionResult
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

    override suspend fun generateWithImage(
        prompt: String,
        imageBytes: ByteArray,
        mimeType: String,
        apiKey: String,
        model: String
    ): AnimalDetectionResult {
        val encodedImage = Base64.encodeToString(imageBytes, Base64.NO_WRAP)

        val request = GeminiGenerateContentRequest(
            contents = listOf(
                GeminiContent(
                    parts = listOf(
                        GeminiPart(text = prompt),
                        GeminiPart(
                            inlineData = GeminiInlineData(
                                mimeType = mimeType,
                                data = encodedImage
                            )
                        )
                    )
                )
            )
        )

        val response = geminiHttpService.generateContent(
            model = model,
            apiKey = apiKey,
            request = request
        )

        val rawText = response.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.firstOrNull()
            ?.text
            ?: ""

        //Log.d("gemeni api row json result", rawText)

        return parseAnimalDetectionResult(rawText)
    }

    private fun parseBoundingBoxes(obj: JSONObject): List<BoundingBox2D> {
        val boxes = mutableListOf<BoundingBox2D>()
        val boxArray = obj.optJSONArray("box_2d")

        if (boxArray != null) {
            for (j in 0 until boxArray.length()) {
                val boxObj = boxArray.optJSONObject(j) ?: continue
                boxes.add(
                    BoundingBox2D(
                        top = boxObj.optInt("top", 0),
                        left = boxObj.optInt("left", 0),
                        bottom = boxObj.optInt("bottom", 0),
                        right = boxObj.optInt("right", 0)
                    )
                )
            }
        } else {
            obj.optJSONObject("box_2d")?.let { singleBox ->
                boxes.add(
                    BoundingBox2D(
                        top = singleBox.optInt("top", 0),
                        left = singleBox.optInt("left", 0),
                        bottom = singleBox.optInt("bottom", 0),
                        right = singleBox.optInt("right", 0)
                    )
                )
            }
        }

        return boxes
    }

    private fun parseAnimalDetectionResult(rawText: String): AnimalDetectionResult {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        if (cleaned.isEmpty() || !cleaned.startsWith("{")) {
            Log.w("GeminiJsonParse", "Invalid or empty JSON payload: length=${rawText.length}, raw=$rawText")
            return AnimalDetectionResult(detections = emptyList())
        }

        return try {
            val root = JSONObject(cleaned)
            val array = root.optJSONArray("detections")
            val items = mutableListOf<AnimalDetectionItem>()

            if (array != null) {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val boxes = parseBoundingBoxes(obj)

                    items.add(
                        AnimalDetectionItem(
                            species = obj.optString("species", "unknown"),
                            breed = obj.optString("breed", "Unknown"),
                            count = obj.optInt("count", 0),
                            confidence = obj.optDouble("confidence", 0.0),
                            box2d = boxes
                        )
                    )
                }
            }

            AnimalDetectionResult(detections = items)
        } catch (e: Exception) {
            Log.e("GeminiJsonParse", "Failed to parse JSON: $cleaned", e)
            AnimalDetectionResult(detections = emptyList())
        }
    }
}
