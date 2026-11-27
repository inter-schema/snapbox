package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.model.UploadStatus
import com.example.ui.SnapBoxViewModel
import com.example.ui.components.ChatGptGuideSheet
import com.example.ui.components.DropboxConnectSheet
import com.example.ui.components.UploadQueueSheet
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SageMint
import com.example.ui.theme.SnapBoxTheme
import com.example.ui.theme.WarmSeashell

object SnapBoxRoutes {
    const val ONBOARDING = "onboarding"
    const val CAMERA = "camera"
    const val SETTINGS = "settings"
}

class MainActivity : ComponentActivity() {

    private val viewModel: SnapBoxViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntentIfOAuth(intent)

        setContent {
            SnapBoxTheme {
                SnapBoxApp(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentIfOAuth(intent)
    }

    private fun handleIntentIfOAuth(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "snapbox" && data.host == "oauth") {
            intent.data = null
            viewModel.handleOAuthRedirect(data)
        }
    }
}

@Composable
fun SnapBoxApp(viewModel: SnapBoxViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showDropboxSheet by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        uris.forEach { uri -> viewModel.onPickFromGallery(uri) }
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBanner()
    }

    if (!uiState.isLoaded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WarmSeashell)
        )
        return
    }

    val navController = rememberNavController()
    // Remember initial route once loaded so that completing onboarding launches Camera immediately
    // on every subsequent app launch without resetting the active NavHost mid-session.
    val initialStartRoute = remember {
        if (uiState.settings.hasCompletedOnboarding) {
            SnapBoxRoutes.CAMERA
        } else {
            SnapBoxRoutes.ONBOARDING
        }
    }

    // Close Dropbox sheet automatically once connected and transition from Onboarding to Camera
    LaunchedEffect(uiState.settings.dropboxConnected) {
        if (uiState.settings.dropboxConnected) {
            showDropboxSheet = false
            if (navController.currentBackStackEntry?.destination?.route == SnapBoxRoutes.ONBOARDING) {
                navController.navigate(SnapBoxRoutes.CAMERA) {
                    popUpTo(SnapBoxRoutes.ONBOARDING) { inclusive = true }
                }
            }
        }
    }

    Scaffold(
        containerColor = WarmSeashell,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SageMint,
                    contentColor = InkEspresso,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    ) { _ ->
        NavHost(
            navController = navController,
            startDestination = initialStartRoute,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(SnapBoxRoutes.ONBOARDING) {
                OnboardingScreen(
                    dropboxConnected = uiState.settings.dropboxConnected,
                    selectedSubject = uiState.settings.selectedSubject,
                    onSelectSubject = viewModel::selectSubject,
                    onOpenDropboxConnect = { showDropboxSheet = true },
                    onStartCamera = {
                        viewModel.completeOnboarding()
                        navController.navigate(SnapBoxRoutes.CAMERA) {
                            popUpTo(SnapBoxRoutes.ONBOARDING) { inclusive = true }
                        }
                    }
                )
            }

            composable(SnapBoxRoutes.CAMERA) {
                CameraScreen(
                    uiState = uiState,
                    onSelectSubject = viewModel::selectSubject,
                    onPhotoCaptured = viewModel::onPhotoCaptured,
                    onBurstBitmapCaptured = viewModel::onBurstBitmapCaptured,
                    onPickGalleryUri = viewModel::onPickFromGallery,
                    onCycleFlashMode = viewModel::cycleFlashMode,
                    onToggleGridLines = viewModel::toggleGridLines,
                    onOpenSettings = {
                        navController.navigate(SnapBoxRoutes.SETTINGS)
                    },
                    onOpenGuide = { showGuideSheet = true },
                    onOpenDropboxConnect = { showDropboxSheet = true },
                    onOpenQueueSheet = { showQueueSheet = true }
                )
            }

            composable(SnapBoxRoutes.SETTINGS) {
                val uploadedCount = uiState.records.count { it.status == UploadStatus.UPLOADED }
                SettingsScreen(
                    settings = uiState.settings,
                    uploadedCount = uploadedCount,
                    onBack = { navController.popBackStack() },
                    onOpenDropboxConnect = { showDropboxSheet = true },
                    onDisconnectDropbox = viewModel::disconnectDropbox,
                    onUpdateBaseFolder = viewModel::updateBaseFolder,
                    onUpdateAutoSubfolder = viewModel::updateAutoSubfolder,
                    onUpdateNamingRule = viewModel::updateNamingRule,
                    onUpdateQualityPreset = viewModel::updateQualityPreset,
                    onUpdateWifiOnly = viewModel::updateWifiOnly,
                    onUpdateDeleteLocal = viewModel::updateDeleteLocal,
                    onOpenGuide = { showGuideSheet = true },
                    onReplayOnboarding = {
                        viewModel.replayOnboarding()
                        navController.navigate(SnapBoxRoutes.ONBOARDING) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
        }
    }

    if (showDropboxSheet) {
        DropboxConnectSheet(
            initialAppKey = uiState.settings.dropboxAppKey,
            isConnecting = uiState.isConnectingDropbox,
            onDismiss = { showDropboxSheet = false },
            onPrepareOAuthUrl = viewModel::prepareDropboxOAuthUrl,
            onExchangeManualCode = viewModel::exchangeManualAuthCode,
            onConnectWithToken = viewModel::connectWithToken
        )
    }

    if (showGuideSheet) {
        val targetPath = buildString {
            append(uiState.settings.baseFolder)
            if (uiState.settings.autoSubjectSubfolder && uiState.settings.selectedSubject.subfolderName.isNotBlank()) {
                append("/")
                append(uiState.settings.selectedSubject.subfolderName)
            }
        }
        ChatGptGuideSheet(
            targetFolderPath = targetPath,
            onDismiss = { showGuideSheet = false }
        )
    }

    if (showQueueSheet) {
        UploadQueueSheet(
            records = uiState.records,
            dropboxConnected = uiState.settings.dropboxConnected,
            onDismiss = { showQueueSheet = false },
            onPickFromGallery = {
                galleryPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRetryRecord = viewModel::retryUpload,
            onRetryAll = viewModel::retryAllPending,
            onDeleteRecord = viewModel::deleteRecord,
            onOpenDropboxConnect = {
                showQueueSheet = false
                showDropboxSheet = true
            }
        )
    }
}
