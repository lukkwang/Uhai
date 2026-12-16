package com.aivisionapp.uhai.config

import android.content.Context
import androidx.compose.ui.graphics.Color
import com.aivisionapp.uhai.R

object AppConfig {
    // camera
    const val CAMERA_CAPTURE_SIZE_X = 1080
    const val CAMERA_CAPTURE_SIZE_Y = 1080
    const val jpegQuality = 90

    // object detection box
    val BOUNDING_BOX_COLOR = Color.Red
    const val BOUNDING_BOX_STROKE_WIDTH = 3f

    // network timeout
    const val CONNECTION_TIMEOUT = 10L
    const val READ_TIMEOUT = 30L
    const val WRITE_TIMEOUT = 30L

    // Gemini Http API
    const val gemini_http_url = "https://generativelanguage.googleapis.com/"
    //const val gemini_http_call_model_name = "gemini-4-hydrogen"
    //const val gemini_http_call_model_name = "gemini-3.8-flash"
    const val gemini_http_call_model_name = "gemini-3.5-flash-lite"

    fun getGeminiHttpPrompt(context: Context): String {
        return context.getString(R.string.gemini_animal_detection_prompt)
    }
}


