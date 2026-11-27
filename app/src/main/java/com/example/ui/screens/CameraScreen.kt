package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.BurstMode
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.UploadRecordEntity
import com.example.data.model.CameraFlashMode
import com.example.data.model.SubjectFolder
import com.example.data.model.UploadStatus
import com.example.ui.SnapBoxUiState
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.BlushPink
import com.example.ui.theme.ChampagneCream
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralOnAccent
import com.example.ui.theme.ErrorSoftContainer
import com.example.ui.theme.ErrorTerracotta
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MelonCoral
import com.example.ui.theme.MistyRose
import com.example.ui.theme.NightCharcoal
import com.example.ui.theme.PeachApricot
import com.example.ui.theme.RoseOutline
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageMint
import com.example.ui.theme.WarmLinen
import com.example.ui.theme.WarmSeashell
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@Composable
fun CameraScreen(
    uiState: SnapBoxUiState,
    onSelectSubject: (SubjectFolder) -> Unit,
    onPhotoCaptured: (File) -> Unit,
    onBurstBitmapCaptured: (Bitmap) -> Unit,
    onPickGalleryUri: (android.net.Uri) -> Unit,
    onCycleFlashMode: () -> Unit,
    onToggleGridLines: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenDropboxConnect: () -> Unit,
    onOpenQueueSheet: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        uris.forEach { uri -> onPickGalleryUri(uri) }
    }

    val previewView = remember { PreviewView(context) }
    val captureExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { captureExecutor.shutdown() }
    }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var cameraControl by remember { mutableStateOf<Camera?>(null) }
    var isHardwareCaptureBusy by remember { mutableStateOf(false) }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    val settings = uiState.settings
    val targetFolderLabel = buildString {
        append(settings.baseFolder)
        if (settings.autoSubjectSubfolder && settings.selectedSubject.subfolderName.isNotBlank()) {
            append("/")
            append(settings.selectedSubject.subfolderName)
        }
    }

    LaunchedEffect(uiState.flashMode, imageCapture) {
        imageCapture?.flashMode = when (uiState.flashMode) {
            CameraFlashMode.AUTO -> ImageCapture.FLASH_MODE_AUTO
            CameraFlashMode.ON -> ImageCapture.FLASH_MODE_ON
            CameraFlashMode.OFF -> ImageCapture.FLASH_MODE_OFF
        }
    }

    LaunchedEffect(currentZoom, cameraControl) {
        cameraControl?.cameraControl?.setZoomRatio(currentZoom)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmSeashell)
            .windowInsetsPadding(WindowInsets.statusBars)
            .testTag("camera_screen_root")
    ) {
        // 1. Top Floating Status & Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (settings.dropboxConnected) SageMint else PeachApricot,
                border = BorderStroke(
                    1.dp,
                    if (settings.dropboxConnected) SageDeep.copy(alpha = 0.25f) else AmberDeep.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onOpenDropboxConnect)
                    .testTag("camera_dropbox_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (settings.dropboxConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = if (settings.dropboxConnected) SageDeep else AmberDeep,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (settings.dropboxConnected) {
                            "자동전송 ON · $targetFolderLabel"
                        } else {
                            "Dropbox 미연결 · 탭하여 연결"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (settings.dropboxConnected) SageDeep else InkEspresso,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = MistyRose,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onOpenGuide,
                        modifier = Modifier.testTag("camera_guide_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.open_guide),
                            tint = InkEspresso
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = WarmLinen,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("camera_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.open_settings),
                            tint = InkEspresso
                        )
                    }
                }
            }
        }

        // 2. Subject Quick-Switcher Strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SubjectFolder.entries, key = { it.name }) { subject ->
                val isSelected = subject == settings.selectedSubject
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) MelonCoral else MistyRose,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) CoralAccent else RoseOutline.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { onSelectSubject(subject) }
                        .testTag("camera_subject_${subject.name.lowercase()}")
                ) {
                    Text(
                        text = subject.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) InkEspresso else InkMuted,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 3. Rounded Camera Viewfinder Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(NightCharcoal)
                .border(1.5.dp, BlushPink, RoundedCornerShape(28.dp))
        ) {
            if (hasCameraPermission && cameraError == null) {
                DisposableEffect(lifecycleOwner) {
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val executor = ContextCompat.getMainExecutor(context)
                    val listener = Runnable {
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().apply {
                                surfaceProvider = previewView.surfaceProvider
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            imageCapture = capture
                            cameraProvider.unbindAll()
                            cameraControl = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture
                            )
                        }.onFailure { err ->
                            cameraError = err.localizedMessage ?: "카메라를 시작할 수 없어요."
                        }
                    }
                    cameraProviderFuture.addListener(listener, executor)
                    onDispose {
                        runCatching { cameraProviderFuture.get().unbindAll() }
                    }
                }

                AndroidView(
                    factory = {
                        previewView.apply {
                            scaleType = PreviewView.ScaleType.FILL_CENTER
                            setOnTouchListener { v, event ->
                                if (event.action == MotionEvent.ACTION_UP) {
                                    val point = meteringPointFactory.createPoint(event.x, event.y)
                                    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF)
                                        .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                        .build()
                                    cameraControl?.cameraControl?.startFocusAndMetering(action)
                                    v.performClick()
                                }
                                true
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Study framing grid & corner alignment brackets
                DocumentFramingOverlay(
                    showGridLines = settings.showGridLines,
                    modifier = Modifier.fillMaxSize()
                )

                // Top-left Continuous Shooting & Queue Ready Badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = NightCharcoal.copy(alpha = 0.62f),
                    border = BorderStroke(1.dp, WarmSeashell.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BurstMode,
                            contentDescription = null,
                            tint = MelonCoral,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (uiState.sessionSnapCount > 0) {
                                "연속 촬영 ${uiState.sessionSnapCount}장 · 대기열 자동 전송"
                            } else {
                                "연속 촬영 ON · 찰칵 찍으면 백그라운드 전송"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmSeashell
                        )
                    }
                }

                // Top-right Zoom Switcher Pills inside viewfinder
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(1f to "1x", 1.5f to "1.5x", 2f to "2x").forEach { (zoomVal, label) ->
                        val active = currentZoom == zoomVal
                        Surface(
                            shape = CircleShape,
                            color = if (active) MelonCoral else NightCharcoal.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (active) CoralAccent else WarmSeashell.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .clickable { currentZoom = zoomVal }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) InkEspresso else WarmSeashell,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            } else {
                // Camera Permission / Fallback Card
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ChampagneCream)
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MelonCoral,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            tint = InkEspresso,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = cameraError ?: stringResource(R.string.camera_permission_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = InkEspresso
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.camera_permission_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                    Spacer(Modifier.height(20.dp))
                    if (cameraError == null) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAccent,
                                contentColor = CoralOnAccent
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_request_camera_permission")
                        ) {
                            Text(
                                text = stringResource(R.string.camera_permission_button),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, RoseOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = CoralAccent
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("앨범에서 문제 사진 여러 장 올리기", color = InkEspresso)
                    }
                }
            }

            // Quick 80ms Shutter Flash Feedback (non-blocking)
            androidx.compose.animation.AnimatedVisibility(
                visible = showShutterFlash,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(WarmSeashell.copy(alpha = 0.65f))
                )
            }

            // Live Upload Queue Progress / Result Floating Card at bottom of viewfinder
            val latest = uiState.latestRecord
            androidx.compose.animation.AnimatedVisibility(
                visible = latest != null,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(12.dp)
            ) {
                if (latest != null) {
                    LiveUploadStatusPill(
                        record = latest,
                        activeQueueCount = uiState.activeUploadingCount,
                        totalQueueCount = uiState.records.size,
                        onClick = onOpenQueueSheet
                    )
                }
            }
        }

        // 4. Bottom Shutter Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Queue / Recent Captures Thumbnail Button
            BadgedBox(
                badge = {
                    if (uiState.pendingCount > 0) {
                        Badge(
                            containerColor = CoralAccent,
                            contentColor = CoralOnAccent
                        ) {
                            Text("${uiState.pendingCount}")
                        }
                    }
                }
            ) {
                val latestFile = uiState.latestRecord?.localPath?.let { File(it) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WarmLinen,
                    border = BorderStroke(1.5.dp, RoseOutline),
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenQueueSheet)
                        .testTag("btn_open_queue")
                ) {
                    if (latestFile != null && latestFile.exists()) {
                        AsyncImage(
                            model = latestFile,
                            contentDescription = "최근 촬영 내역",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "전송 내역 보기",
                                tint = InkEspresso
                            )
                        }
                    }
                }
            }

            // Center: Tactile Pastel Coral Shutter Button (Zero-Lag Continuous Burst Ready)
            ShutterButton(
                enabled = hasCameraPermission && cameraError == null,
                onClick = {
                    showShutterFlash = true
                    scope.launch {
                        delay(80)
                        showShutterFlash = false
                    }

                    // 1. Instant zero-lag frame capture from live PreviewView if available,
                    //    enabling rapid "찰칵 찰칵" burst shooting without waiting for Camera HAL or upload!
                    val liveBitmap = previewView.bitmap
                    if (liveBitmap != null) {
                        onBurstBitmapCaptured(liveBitmap)
                        return@ShutterButton
                    }

                    // 2. Fallback to CameraX ImageCapture on background executor
                    val capture = imageCapture ?: return@ShutterButton
                    if (isHardwareCaptureBusy) return@ShutterButton
                    isHardwareCaptureBusy = true
                    val rawFile = File(context.cacheDir, "snap_raw_${System.nanoTime()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(rawFile).build()
                    capture.takePicture(
                        outputOptions,
                        captureExecutor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                isHardwareCaptureBusy = false
                                onPhotoCaptured(rawFile)
                            }

                            override fun onError(exception: ImageCaptureException) {
                                isHardwareCaptureBusy = false
                            }
                        }
                    )
                }
            )

            // Right: Flash & Grid Quick Toggles
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (uiState.flashMode == CameraFlashMode.ON) PeachApricot else WarmLinen,
                    border = BorderStroke(1.dp, RoseOutline),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onCycleFlashMode,
                        modifier = Modifier.testTag("btn_flash_toggle")
                    ) {
                        Icon(
                            imageVector = when (uiState.flashMode) {
                                CameraFlashMode.AUTO -> Icons.Rounded.FlashAuto
                                CameraFlashMode.ON -> Icons.Rounded.FlashOn
                                CameraFlashMode.OFF -> Icons.Rounded.FlashOff
                            },
                            contentDescription = "플래시 ${uiState.flashMode.label}",
                            tint = InkEspresso
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (settings.showGridLines) SageMint else WarmLinen,
                    border = BorderStroke(1.dp, RoseOutline),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onToggleGridLines,
                        modifier = Modifier.testTag("btn_grid_toggle")
                    ) {
                        Icon(
                            imageVector = if (settings.showGridLines) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                            contentDescription = "안내 격자 토글",
                            tint = if (settings.showGridLines) SageDeep else InkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShutterButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.88f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "shutter_scale"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(80.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(MelonCoral.copy(alpha = if (enabled) 1f else 0.45f))
            .border(3.dp, WarmSeashell, CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("btn_shutter")
    ) {
        Box(
            modifier = Modifier
                .size(62.dp)
                .clip(CircleShape)
                .background(if (enabled) CoralAccent else InkMuted.copy(alpha = 0.4f))
                .border(2.5.dp, WarmSeashell, CircleShape)
        )
    }
}

@Composable
private fun DocumentFramingOverlay(
    showGridLines: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        if (showGridLines) {
            val gridColor = WarmSeashell.copy(alpha = 0.28f)
            drawLine(gridColor, Offset(w / 3f, 0f), Offset(w / 3f, h), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(w * 2f / 3f, 0f), Offset(w * 2f / 3f, h), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(0f, h / 3f), Offset(w, h / 3f), strokeWidth = 1.5f)
            drawLine(gridColor, Offset(0f, h * 2f / 3f), Offset(w, h * 2f / 3f), strokeWidth = 1.5f)
        }

        val pad = 34.dp.toPx()
        val len = 24.dp.toPx()
        val bracketColor = MelonCoral.copy(alpha = 0.85f)
        val stroke = 3.dp.toPx()

        drawLine(bracketColor, Offset(pad, pad), Offset(pad + len, pad), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(pad, pad), Offset(pad, pad + len), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad - len, pad), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(w - pad, pad), Offset(w - pad, pad + len), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(pad, h - pad), Offset(pad + len, h - pad), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(pad, h - pad), Offset(pad, h - pad - len), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad - len, h - pad), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(w - pad, h - pad), Offset(w - pad, h - pad - len), stroke, StrokeCap.Round)
    }
}

@Composable
private fun LiveUploadStatusPill(
    record: UploadRecordEntity,
    activeQueueCount: Int,
    totalQueueCount: Int,
    onClick: () -> Unit
) {
    val bg = when (record.status) {
        UploadStatus.UPLOADED -> SageMint
        UploadStatus.FAILED -> ErrorSoftContainer
        UploadStatus.UPLOADING -> ChampagneCream
        UploadStatus.PENDING, UploadStatus.WAITING_WIFI -> PeachApricot
    }
    val accent = when (record.status) {
        UploadStatus.UPLOADED -> SageDeep
        UploadStatus.FAILED -> ErrorTerracotta
        UploadStatus.UPLOADING -> CoralAccent
        UploadStatus.PENDING, UploadStatus.WAITING_WIFI -> AmberDeep
    }
    val file = File(record.localPath)
    val subtitleText = when {
        activeQueueCount > 1 -> "대기열 ${activeQueueCount}장 자동 전송 중 · 계속 찰칵 찍으세요!"
        record.status == UploadStatus.UPLOADING -> "백그라운드 전송 중 · 바로 다음 사진 촬영 가능"
        else -> record.errorMessage ?: "${record.status.label} · 총 ${totalQueueCount}장"
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bg.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, WarmSeashell),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("live_upload_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (file.exists()) {
                AsyncImage(
                    model = file,
                    contentDescription = record.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.labelLarge,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when (record.status) {
                UploadStatus.UPLOADING -> CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = accent,
                    strokeWidth = 2.2.dp
                )
                UploadStatus.UPLOADED -> Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = accent
                )
                UploadStatus.FAILED -> Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = accent
                )
                UploadStatus.WAITING_WIFI -> Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = null,
                    tint = accent
                )
                UploadStatus.PENDING -> Icon(
                    imageVector = Icons.Rounded.CloudDone,
                    contentDescription = null,
                    tint = accent
                )
            }
        }
    }
}
