package com.aivisionapp.uhai

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.FileOpen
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
import com.aivisionapp.uhai.ui.CameraState
import com.aivisionapp.uhai.ui.CameraUiState
import com.aivisionapp.uhai.ui.UhaiViewModel
import com.aivisionapp.uhai.ui.rememberCameraState
import com.aivisionapp.uhai.ui.theme.UhaiTheme
import com.aivisionapp.uhai.utils.rememberCameraPermissionState
import kotlinx.coroutines.launch
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aivisionapp.uhai.config.AppConfig
import com.aivisionapp.uhai.gemini.AnimalDetectionItem
import com.aivisionapp.uhai.ui.dialog.AlertConfirmDialog
import com.aivisionapp.uhai.ui.dialog.GeminiApiKeyDialog
import com.aivisionapp.uhai.utils.loadBitmapFromUri


@Composable
fun UhaiApp(
    uhaiViewModel: UhaiViewModel = viewModel(factory = UhaiViewModel.Factory)
) {
    val cameraUiState by uhaiViewModel.cameraUiState.collectAsState()
    val apiErrorMessageResId by uhaiViewModel.apiErrorMessageResId.collectAsState()

    val context: Context = LocalContext.current

    UhaiAppContent(
        cameraUiState = cameraUiState,
        onImageCapturing = { uhaiViewModel.setCapturingState() },
        onImageCaptured = { bitMap -> uhaiViewModel.setCapturedState(bitMap) },
        onImageLoadError = { uhaiViewModel.setImageLoadErrorState() },
        onResetClick = { uhaiViewModel.resetToPreview() },
        onCallDetection = { uhaiViewModel.callGeminiHttpForDetect(AppConfig.getGeminiHttpPrompt(context)) },
        onErrorCameraPhotoCapture = { uhaiViewModel.setCaptureErrorState(null) },
        onErrorPopClose = { uhaiViewModel.resetToPreview() },
        onNewGeminiApiKeyConfirm = { newGeminiApiKey ->
            uhaiViewModel.setGeminiApiKey(newGeminiApiKey)
        },
        apiErrorMessage = apiErrorMessageResId?.let { stringResource(it) },
        onDismissApiErrorAlertDialog = { uhaiViewModel.dismissApiErrorAlertDialog() }
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UhaiAppContent(
    cameraUiState: CameraUiState,
    onImageCapturing: () -> Unit = {},
    onImageCaptured: (Bitmap) -> Unit = {},
    onImageLoadError: () -> Unit = {},
    onResetClick: () -> Unit = {},
    onCallDetection: () -> Unit = {},
    onErrorCameraPhotoCapture: () -> Unit = {},
    onErrorPopClose: () -> Unit = {},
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
            onImageLoadError = onImageLoadError,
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
            AlertConfirmDialog(
                message = apiErrorMessage,
                onDismiss = onDismissApiErrorAlertDialog,
                confirmText = stringResource(R.string.btn_close)
            )
        }
    }
}


@Composable
fun UhaiAppLayout(
    cameraUiState: CameraUiState,
    onImageCapturing: () -> Unit,
    onImageCaptured: (Bitmap) -> Unit,
    onImageLoadError: () -> Unit,
    onResetClick: () -> Unit,
    onCallDetection: () -> Unit,
    onErrorCameraPhotoCapture: () -> Unit,
    onErrorPopClose: () -> Unit,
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
                    onImageLoadError = onImageLoadError,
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
            AlertConfirmDialog(
                message = stringResource(R.string.error_camera_phpto_capture),
                onDismiss = onErrorPopClose,
                confirmText = stringResource(R.string.btn_close)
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

                            cameraUiState.detections.forEach { detection ->
                                detection.box2dList.forEach { box ->
                                    // 0..1000 normalized coords -> actual Bitmap pixel coords
                                    val leftPx = (box.left / 1000f) * imgW
                                    val topPx = (box.top / 1000f) * imgH
                                    val rightPx = (box.right / 1000f) * imgW
                                    val bottomPx = (box.bottom / 1000f) * imgH

                                    // actual Bitmap pixel coords -> screen coords
                                    val left = offsetX + leftPx * viewScale
                                    val top = offsetY + topPx * viewScale
                                    val right = offsetX + rightPx * viewScale
                                    val bottom = offsetY + bottomPx * viewScale

                                    drawRect(
                                        color = AppConfig.BOUNDING_BOX_COLOR,
                                        topLeft = Offset(left, top),
                                        size = Size(
                                            width = (right - left).coerceAtLeast(0f),
                                            height = (bottom - top).coerceAtLeast(0f)
                                        ),
                                        style = Stroke(width = AppConfig.BOUNDING_BOX_STROKE_WIDTH)
                                    )
                                }
                            }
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
    onImageLoadError: () -> Unit,
    onResetClick: () -> Unit,
    onErrorCameraPhotoCapture: () -> Unit,
    onCallDetection: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = loadBitmapFromUri(context, uri)
                if (bitmap != null) {
                    onImageCaptured(bitmap)
                } else {
                    onImageLoadError()
                }
            }
        }
    }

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

    // image file load button
    IconButton(
        onClick = {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        enabled = cameraUiState is CameraUiState.Preview
    ) {
        Icon(
            imageVector = Icons.Rounded.FileOpen,
            contentDescription = stringResource(R.string.btn_select_photo_file)
        )
    }

    // capture button
    IconButton(
        onClick = {
            onImageCapturing()   // progress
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
        stringResource(id = R.string.grid_header_species) to 4f,
        stringResource(id = R.string.grid_header_breed) to 4f,
        stringResource(id = R.string.grid_header_count) to 2f
    )

    // temp
//    val detectionResultList = listOf(
//        AnimalDetectionItem("dog", "Poodle", 1, 0.9, listOf(BoundingBox2D(1, 1, 1, 1))),
//        AnimalDetectionItem("cat", "Persian", 2, 0.8, listOf(BoundingBox2D(1, 1, 1, 1))),
//        AnimalDetectionItem("parrot", "Blue-and-yellow Macaw", 2, 0.9, listOf(BoundingBox2D(1, 1, 1, 1))),
//    )

    val detectionResultList: List<AnimalDetectionItem>? = if (cameraUiState is CameraUiState.Detected) {
        cameraUiState.detections
    } else {
        null
    }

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
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Box(  // species
                            modifier = Modifier
                                .weight(headers.get(0).second)
                                .fillMaxHeight()
                                .background(Color.White)
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            contentAlignment = columnAlignment.get(0)
                        ) {
                            Text(text = rowItems.species)
                        }

                        Box(  // breed
                            modifier = Modifier
                                .weight(headers.get(1).second)
                                .fillMaxHeight()
                                .background(Color.White)
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            contentAlignment = columnAlignment.get(0)
                        ) {
                            Text(text = rowItems.breed)
                        }

                        Box(  // detection count
                            modifier = Modifier
                                .weight(headers.get(2).second)
                                .fillMaxHeight()
                                .background(Color.White)
                                .padding(vertical = 12.dp, horizontal = 12.dp),
                            contentAlignment = columnAlignment.get(1)
                        ) {
                            Text(text = rowItems.count.toString())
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
                    Text(text = if (cameraUiState is CameraUiState.Detected) stringResource(R.string.grid_no_animal_detect) else "")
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