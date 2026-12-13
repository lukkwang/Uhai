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

    const val gemini_http_call_model_name = "gemini-4-hydrogen"

    fun getGeminiHttpPrompt(context: Context): String {
        return context.getString(R.string.gemini_http_prompt)
    }
}


