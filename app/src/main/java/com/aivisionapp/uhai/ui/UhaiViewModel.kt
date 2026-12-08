package com.aivisionapp.uhai.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.aivisionapp.uhai.UhaiApplication
import com.aivisionapp.uhai.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow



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
        //val detections: List<DetectionResult> = emptyList()
    ) : CameraUiState
    data class Error(  // there are two error cases : phpoto capture error (no bitmap),  detecint error
        val bitmap: Bitmap?,  // only exist when state is Detected
        val messageResId: Int  // Error Message Resource ID
    ) : CameraUiState
}


class UhaiViewModel : ViewModel()
{
    private val _uiState = MutableStateFlow<com.aivisionapp.uhai.ui.CameraUiState>(com.aivisionapp.uhai.ui.CameraUiState.Preview)
    val uiState: StateFlow<com.aivisionapp.uhai.ui.CameraUiState> = _uiState.asStateFlow()


    fun setCapturingState() {
        _uiState.value = com.aivisionapp.uhai.ui.CameraUiState.Capturing
    }

    // Called when an image is successfully captured and loaded into memory
    fun setCapturedState(bitmap: Bitmap) {
        _uiState.value = com.aivisionapp.uhai.ui.CameraUiState.Captured(bitmap)
    }

    // Called when the delete/retake button is pressed to return to preview mode
    fun resetToPreview() {
        _uiState.value = com.aivisionapp.uhai.ui.CameraUiState.Preview
    }

    fun setErrorState(bitmap: Bitmap?) {
        _uiState.value = com.aivisionapp.uhai.ui.CameraUiState.Error(
            bitmap = bitmap,
            messageResId = if (bitmap != null) R.string.error_object_detect else R.string.error_camera_phpto_capture
        )
    }


//    fun setErrorToPrevState(bitmap: Bitmap) {
//        if (bitmap != null)
//            _uiState.value = CameraUiState.Captured(bitmap)
//        else
//            _uiState.value = CameraUiState.Preview
//    }


    // when user click the AI object detection button
//    fun runObjectDetection() {
//        val currentState = _uiState.value
//
//        if (currentState !is com.aivisionapp.kitu.ui.CameraUiState.Captured) return
//
//        val currentBitmap = currentState.bitmap
//
//        _uiState.value = com.aivisionapp.kitu.ui.CameraUiState.Detecting(currentBitmap)  // show circle progress
//
//        viewModelScope.launch {
//            try {
//                val finalDetections = yoloDetector.detect(currentBitmap)
//
//                _uiState.value = com.aivisionapp.kitu.ui.CameraUiState.Detected(  // uiState must be changed by main thread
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
                UhaiViewModel()
            }
        }
    }
}