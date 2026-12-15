package com.aivisionapp.uhai.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.datastore.preferences.core.Preferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aivisionapp.uhai.UhaiApplication
import com.aivisionapp.uhai.config.AppConfig
import com.aivisionapp.uhai.data.GeminiHttpRepository
import com.aivisionapp.uhai.data.local.SettingsDataStore
import com.aivisionapp.uhai.data.local.SettingsKeys
import com.aivisionapp.uhai.data.resolveErrorMessage
import com.aivisionapp.uhai.gemini.AnimalDetectionItem
import com.aivisionapp.uhai.gemini.AnimalDetectionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.aivisionapp.uhai.utils.CryptoManager
import kotlinx.coroutines.flow.first
import java.io.ByteArrayOutputStream


sealed interface CameraUiState {
    object Preview : CameraUiState
    object Capturing : CameraUiState  // camera photo capture start (cover the preview by solid color)
    data class Captured(
        val bitmap: Bitmap,
        val errorMessage: String? = null
    ) : CameraUiState  // camera photo capture end
    data class Detecting(val bitmap: Bitmap) : CameraUiState
    data class Detected(
        val bitmap: Bitmap,
        val detections: List<AnimalDetectionItem> = emptyList()
    ) : CameraUiState
    data class Error(  // there are two error cases : phpoto capture error (no bitmap),  detected error
        val bitmap: Bitmap?,  // only exist when state is Detected
    ) : CameraUiState
}


class UhaiViewModel(
    private val geminiHttpRepository: GeminiHttpRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel()
{
    private val _cameraUiState = MutableStateFlow<com.aivisionapp.uhai.ui.CameraUiState>(com.aivisionapp.uhai.ui.CameraUiState.Preview)
    val cameraUiState: StateFlow<com.aivisionapp.uhai.ui.CameraUiState> = _cameraUiState.asStateFlow()

    private val _apiErrorMessage = MutableStateFlow<String?>(null)
    val apiErrorMessage: StateFlow<String?> = _apiErrorMessage.asStateFlow()

    // ########## camera ##########
    fun setCapturingState() {
        _cameraUiState.value = com.aivisionapp.uhai.ui.CameraUiState.Capturing
    }

    // Called when an image is successfully captured and loaded into memory
    fun setCapturedState(bitmap: Bitmap) {
        _cameraUiState.value = com.aivisionapp.uhai.ui.CameraUiState.Captured(bitmap)
    }

    // Called when the delete/retake button is pressed to return to preview mode
    fun resetToPreview() {
        _cameraUiState.value = com.aivisionapp.uhai.ui.CameraUiState.Preview
    }

    fun setErrorState(bitmap: Bitmap?) {
        _cameraUiState.value = com.aivisionapp.uhai.ui.CameraUiState.Error(
            bitmap = bitmap
        )
    }

    // ########## settings ##########
    fun setGeminiApiKey(geminiApiKey: String) {
        updateSetting(SettingsKeys.GEMINI_API_KEY, CryptoManager.encrypt(geminiApiKey))
    }

    private fun <T> updateSetting(key: Preferences.Key<T>, value: T) {
        viewModelScope.launch {
            settingsDataStore.saveSetting(key, value)
        }
    }

    private fun bitmapToJpegBytes(bitmap: Bitmap, quality: Int = 85): ByteArray {
        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, stream)
            stream.toByteArray()
        }
    }

    // ########## AI object detection (by Gemini) call ##########
    fun callGeminiHttpForDetect(geminiPrompt: String)
    {
        val currentState = _cameraUiState.value

        if (currentState !is CameraUiState.Captured) return

        val currentBitmap = currentState.bitmap

        _cameraUiState.value = CameraUiState.Detecting(currentBitmap)  // show circle progress

        viewModelScope.launch {
            try {
                val currentSettings = settingsDataStore.settingsFlow.first()
                val geminiApiKey = if (currentSettings.geminiApiKey.isNotBlank())
                    CryptoManager.decrypt(currentSettings.geminiApiKey)
                else
                    ""

                val animalDetectionResult: AnimalDetectionResult = geminiHttpRepository.generateWithImage(
                    prompt = geminiPrompt,
                    imageBytes = bitmapToJpegBytes(currentBitmap),
                    mimeType = "image/jpeg",
                    apiKey = geminiApiKey,
                    model = AppConfig.gemini_http_call_model_name
                )

                Log.d("AnimalResult", animalDetectionResult.toString())

                _cameraUiState.value = CameraUiState.Detected(
                    bitmap = currentBitmap,
                    detections = animalDetectionResult.detections
                )

                //Log.d("Gemini call success result", parsedReply)
            } catch (e: Exception) {
                //Log.e("Gemini call Error", resolveErrorMessage(e), e)
                setErrorState(currentBitmap)
                _apiErrorMessage.value = resolveErrorMessage(e)
            }
        }
    }

    fun dismissApiErrorAlertDialog() {
        _apiErrorMessage.value = null

        val currentBitmap = when (val current = _cameraUiState.value) {
            is CameraUiState.Captured -> current.bitmap
            is CameraUiState.Detecting -> current.bitmap
            is CameraUiState.Detected -> current.bitmap
            is CameraUiState.Error -> current.bitmap
            else -> null
        }

        if (currentBitmap != null) {
            _cameraUiState.value = CameraUiState.Captured(bitmap = currentBitmap)
        } else if (_cameraUiState.value !is CameraUiState.Preview) {
            _cameraUiState.value = CameraUiState.Preview
        }
    }

//    fun setErrorToPrevState(bitmap: Bitmap) {
//        if (bitmap != null)
//            _cameraUiState.value = CameraUiState.Captured(bitmap)
//        else
//            _cameraUiState.value = CameraUiState.Preview
//    }


    // when user click the AI object detection button
//    fun runObjectDetection() {
//        val currentState = _cameraUiState.value
//
//        if (currentState !is com.aivisionapp.kitu.ui.CameraUiState.Captured) return
//
//        val currentBitmap = currentState.bitmap
//
//        _cameraUiState.value = com.aivisionapp.kitu.ui.CameraUiState.Detecting(currentBitmap)  // show circle progress
//
//        viewModelScope.launch {
//            try {
//                val finalDetections = yoloDetector.detect(currentBitmap)
//
//                _cameraUiState.value = com.aivisionapp.kitu.ui.CameraUiState.Detected(  // uiState must be changed by main thread
//                    bitmap = currentBitmap,
//                    detections = finalDetections
//                )
//
//                //Log.d("YOLO", "Object detection completed. Detected items: ${finalDetections.size}")
//            } catch (e: Exception) {
//                setErrorState(currentBitmap)
//
//                Log.e("YOLO", "object detection failed", e)
//            }
//        }
//    }


    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as UhaiApplication)

                val geminiHttpRepository = application.container.geminiHttpRepository
                val settingsDataStore = application.settingsDataStore

                UhaiViewModel(geminiHttpRepository, settingsDataStore)
            }
        }
    }
}