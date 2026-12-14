package com.aivisionapp.uhai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import androidx.camera.compose.CameraXViewfinder
import androidx.camera.core.CameraSelector
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.Preview as CameraXPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aivisionapp.uhai.gemini.DetectionResult
import com.aivisionapp.uhai.ui.CameraState
import com.aivisionapp.uhai.ui.CameraUiState
import com.aivisionapp.uhai.ui.UhaiViewModel
import com.aivisionapp.uhai.ui.rememberCameraState
import com.aivisionapp.uhai.ui.theme.UhaiTheme
import com.aivisionapp.uhai.utils.rememberCameraPermissionState
import kotlinx.coroutines.launch
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import com.aivisionapp.uhai.config.AppConfig
import com.aivisionapp.uhai.ui.dialog.AlertDialog
import com.aivisionapp.uhai.ui.dialog.GeminiApiKeyDialog
import com.aivisionapp.uhai.utils.loadBitmapFromSdcard


@Composable
fun UhaiApp(
    uhaiViewModel: UhaiViewModel = viewModel(factory = UhaiViewModel.Factory)
) {
    val cameraUiState by uhaiViewModel.cameraUiState.collectAsState()
    val apiErrorMessage by uhaiViewModel.apiErrorMessage.collectAsState()

    val context: Context = LocalContext.current

    UhaiAppContent(
        cameraUiState = cameraUiState,
        onImageCapturing = { uhaiViewModel.setCapturingState() },
        onImageCaptured = { bitMap -> uhaiViewModel.setCapturedState(bitMap) },
        onResetClick = { uhaiViewModel.resetToPreview() },
        onCallDetection = { uhaiViewModel.callGeminiHttpForDetect(AppConfig.getGeminiHttpPrompt(context), loadBitmapFromSdcard(context, "/sdcard/Android/data/com.aivisionapp.uhai/files/Pictures/Ara_ararauna_Luc_Viatour.jpg")) },
        onErrorCameraPhotoCapture = { uhaiViewModel.setErrorState(null) },
        onErrorPopClose = { bitMap: Bitmap? ->
            if (bitMap != null) {
                uhaiViewModel.setCapturedState(bitMap)
            } else {
                uhaiViewModel.resetToPreview()
            }
        },
        onNewGeminiApiKeyConfirm = { newGeminiApiKey ->
            uhaiViewModel.setGeminiApiKey(newGeminiApiKey)
        },
        apiErrorMessage = apiErrorMessage,
        onDismissApiErrorAlertDialog = { uhaiViewModel.dismissApiErrorAlertDialog() }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UhaiAppContent(
    cameraUiState: CameraUiState,
    onImageCapturing: () -> Unit = {},
    onImageCaptured: (Bitmap) -> Unit = {},
    onResetClick: () -> Unit = {},
    onCallDetection: () -> Unit = {},
    onErrorCameraPhotoCapture: () -> Unit = {},
    onErrorPopClose: (Bitmap?) -> Unit = {},
    onNewGeminiApiKeyConfirm: (String) -> Unit = {},
    apiErrorMessage: String? = null,
    onDismissApiErrorAlertDialog: () -> Unit = {}

) {
    var showApiKeyDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = { showApiKeyDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.btn_settings)
                        )
                    }
                }
            )
        }
    ) { innerPadding ->

        UhaiAppLayout(
            cameraUiState = cameraUiState,
            onImageCapturing = onImageCapturing,
            onImageCaptured = onImageCaptured,
            onResetClick = onResetClick,
            onCallDetection = onCallDetection,
            onErrorCameraPhotoCapture = onErrorCameraPhotoCapture,
            onErrorPopClose = onErrorPopClose,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                //.padding(16.dp)
        )

        if (showApiKeyDialog) {
            GeminiApiKeyDialog(
                onDismiss = { showApiKeyDialog = false },
                onConfirm = { newGeminiApiKey ->
                    onNewGeminiApiKeyConfirm(newGeminiApiKey)
                }
            )
        }

        if (apiErrorMessage != null) {
            AlertDialog(
                message = apiErrorMessage,
                onDismiss = onDismissApiErrorAlertDialog
            )
        }
    }
}


@Composable
fun UhaiAppLayout(
    cameraUiState: CameraUiState,
    onImageCapturing: () -> Unit,
    onImageCaptured: (Bitmap) -> Unit,
    onResetClick: () -> Unit,
    onCallDetection: () -> Unit,
    onErrorCameraPhotoCapture: () -> Unit,
    onErrorPopClose: (Bitmap?) -> Unit,
    modifier: Modifier = Modifier
) {
    val cameraState = rememberCameraState()
    var showObjectDetectPossibleGuidePopupFlag by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize())
        {
            // camera
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(400.dp)
                    .background(Color.DarkGray)
            ) {
                // check Permissions ans preview
                if (rememberCameraPermissionState() && !LocalInspectionMode.current) {  // perssion is true and preview is false
                    cameraArea(
                        cameraUiState = cameraUiState,
                        cameraState = cameraState,
                        modifier = modifier
                    )
                } else {
                    Text(
                        text = stringResource(R.string.permission_camera),
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            // toolbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .background(Color.LightGray),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                toolBarArea(
                    cameraUiState,
                    cameraState = cameraState,
                    onImageCapturing = onImageCapturing,
                    onImageCaptured = onImageCaptured,
                    onResetClick = onResetClick,
                    onErrorCameraPhotoCapture = onErrorCameraPhotoCapture,
                    onCallDetection = onCallDetection,
                )
            }

            // grid
            gridArea(
                cameraUiState,
                onOpenObjectGuide = { showObjectDetectPossibleGuidePopupFlag = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)  // occpy all remain area
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        if (cameraUiState is CameraUiState.Error) {
            AlertDialog(
                onDismissRequest = {
                    onErrorPopClose(cameraUiState.bitmap)
                },
                text = {
                    Text(stringResource(R.string.error_camera_phpto_capture))
                },
                confirmButton = {
                    Button(onClick = {
                        onErrorPopClose(cameraUiState.bitmap)
                    }) {
                        Text(stringResource(R.string.btn_close))
                    }
                }
            )
        }
    }  // Box(modifier = modifier.fillMaxSize())
}  // fun UhaiAppLayout


@Composable
fun cameraArea(
    cameraUiState: CameraUiState,
    cameraState: CameraState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var surfaceRequest by remember { mutableStateOf<SurfaceRequest?>(null) }

    LaunchedEffect(lifecycleOwner, cameraUiState) {
        if (cameraUiState is CameraUiState.Preview) {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = CameraXPreview.Builder().build().also {
                    it.setSurfaceProvider { request ->
                        surfaceRequest = request
                    }
                }

                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    cameraState.imageCapture
                )
            } catch (exc: Exception) {
                Log.e("Camera", "Camera binding fail", exc)
            }
        }
    }

    when (cameraUiState) {
        is CameraUiState.Preview -> {
            surfaceRequest?.let { request ->
                CameraXViewfinder(
                    surfaceRequest = request,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        is CameraUiState.Capturing -> {
            val flashAlpha by animateFloatAsState(
                targetValue = if (cameraUiState == CameraUiState.Capturing) 1f else 0f,
                animationSpec = tween(durationMillis = 150),
                label = "ShutterFlash"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(flashAlpha)
                    .background(Color.White)
                //.background(Color.White.copy(alpha = 0.8f))
            )
        }
        is CameraUiState.Captured,
        is CameraUiState.Error,
        is CameraUiState.Detecting,
        is CameraUiState.Detected -> {
            val bitmap = when (cameraUiState) {
                is CameraUiState.Captured -> cameraUiState.bitmap
                is CameraUiState.Error -> cameraUiState.bitmap
                is CameraUiState.Detecting -> cameraUiState.bitmap
                is CameraUiState.Detected -> cameraUiState.bitmap
                else -> null
            }

            if (bitmap != null) {  // CameraUiState.Captured or CameraUiState.Detected
                Box(modifier = Modifier.fillMaxSize()) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = stringResource(R.string.btn_take_photo),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    if (cameraUiState is CameraUiState.Detected) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val imgW = bitmap.width.toFloat()
                            val imgH = bitmap.height.toFloat()

                            // same transformation as Image's contentScale = ContentScale.Crop
                            val viewScale = maxOf(size.width / imgW, size.height / imgH)
                            val drawnW = imgW * viewScale
                            val drawnH = imgH * viewScale
                            val offsetX = (size.width - drawnW) / 2f
                            val offsetY = (size.height - drawnH) / 2f

//                            uiState.detections.forEach { detection ->
//                                detection.boundingBoxList.forEach { box ->
//                                    val left = offsetX + box.left * viewScale
//                                    val top = offsetY + box.top * viewScale
//                                    val right = offsetX + box.right * viewScale
//                                    val bottom = offsetY + box.bottom * viewScale
//
//                                    drawRect(
//                                        color = AppConfig.BOUNDING_BOX_COLOR,
//                                        topLeft = Offset(left, top),
//                                        size = Size(
//                                            width = (right - left).coerceAtLeast(0f),
//                                            height = (bottom - top).coerceAtLeast(0f)
//                                        ),
//                                        style = Stroke(width = AppConfig.BOUNDING_BOX_STROKE_WIDTH)
//                                    )
//                                }
//                            }
                        }
                    }
                }
            }

            if (cameraUiState is CameraUiState.Detecting) {  // circular pregress
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(100.dp),
                        strokeWidth = 10.dp
                    )
                }
            }
        }
    }  // when (uiState)
}  // fun cameraArea(


@Composable
fun toolBarArea(
    cameraUiState: CameraUiState,
    cameraState: CameraState,
    onImageCapturing: () -> Unit,
    onImageCaptured: (Bitmap) -> Unit,
    onResetClick: () -> Unit,
    onErrorCameraPhotoCapture: () -> Unit,
    onCallDetection: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()

    // close button
    IconButton(
        onClick = onResetClick,
        enabled = cameraUiState is CameraUiState.Captured || cameraUiState is CameraUiState.Detected
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.btn_close)
        )
    }

    // capture button
    IconButton(
        onClick = {
            onImageCapturing()   // cover the preview by solid color until capture is completee
            coroutineScope.launch {
                try {
                    val bitmap = cameraState.takeCapture()
                    onImageCaptured(bitmap)
                } catch (e: Exception) {
                    onErrorCameraPhotoCapture()
                }
            }
        },
        enabled = cameraUiState is CameraUiState.Preview
    ) {
        Icon(
            imageVector = Icons.Default.PhotoCamera,
            contentDescription = stringResource(R.string.btn_take_photo)
        )
    }

    // AI object detection (by Gemini) call button
    IconButton(
        onClick = onCallDetection,
        enabled = cameraUiState is CameraUiState.Captured
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = stringResource(R.string.btn_object_detection)
        )
    }
}


@Composable
fun gridArea(
    cameraUiState: CameraUiState,
    onOpenObjectGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val headers = listOf(
        stringResource(id = R.string.grid_header_object) to 8f,
        stringResource(id = R.string.grid_header_count) to 2f
    )

    // temp
    val detectionResultList = listOf(
        DetectionResult(1, "A-2", "1", mutableListOf(RectF(1.0f, 1.0f, 1.0f, 1.0f))),
        DetectionResult(2, "B-2", "2", mutableListOf(RectF(1.0f, 1.0f, 1.0f, 1.0f))),
        DetectionResult(3, "C-2", "3", mutableListOf(RectF(1.0f, 1.0f, 1.0f, 1.0f))),
    )

//    val detectionResultList: List<DetectionResult>? = if (cameraUiState is CameraUiState.Detected) {
//        cameraUiState.detections
//    } else {
//        null
//    }

    val columnAlignment = listOf(
        Alignment.CenterStart,
        Alignment.CenterEnd
    )

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .background(Color.LightGray),
        //.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.DarkGray)
                .padding(vertical = 1.dp, horizontal = 1.dp),
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            headers.forEachIndexed {i, (headerTitle, headerWeight) ->
                Box(
                    modifier = Modifier
                        .weight(headerWeight)
                        //.height(40.dp)
                        .background(Color.LightGray),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = headerTitle
                            //color = Color.White,
                            //fontWeight = FontWeight.Bold
                        )

                        if (headerTitle == stringResource(R.string.grid_header_object))
                        {
                            Spacer(modifier = Modifier.width(2.dp))
                            IconButton(
                                onClick = onOpenObjectGuide,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "객체 설명 팝업 열기",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // body
        if (detectionResultList != null && detectionResultList.size > 0)
        {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(1.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                detectionResultList.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Box(  // object name
                            modifier = Modifier
                                .weight(headers.get(0).second)
                                .background(Color.White)
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            contentAlignment = columnAlignment.get(0)
                        ) {
                            Text(text = rowItems.name)
                        }

                        Box(  // detection count
                            modifier = Modifier
                                .weight(headers.get(1).second)
                                .background(Color.White)
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            contentAlignment = columnAlignment.get(1)
                        ) {
                            Text(text = rowItems.count)
                        }
                    }
                }
            }
        }
        else
        {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.dp)
                    .navigationBarsPadding()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Gray)
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Text(text = if (cameraUiState is CameraUiState.Detected) stringResource(R.string.grid_no_object_found) else "")
                }
            }
        }
    }  // Column
}  // fun gridArea(modifier: Modifier = Modifier)



@Preview(showBackground = true, showSystemUi = true)
@Composable
fun UhaiAppPreview() {
    UhaiTheme {
        UhaiAppContent(
            cameraUiState = CameraUiState.Preview
        )
    }
}