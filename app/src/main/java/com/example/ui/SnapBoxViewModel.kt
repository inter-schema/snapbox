package com.example.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SnapBoxDatabase
import com.example.data.local.UploadRecordDao
import com.example.data.local.UploadRecordEntity
import com.example.data.model.CameraFlashMode
import com.example.data.model.FileNamingRule
import com.example.data.model.QualityPreset
import com.example.data.model.SubjectFolder
import com.example.data.model.UploadStatus
import com.example.data.model.UserSettings
import com.example.data.preferences.SettingsRepository
import com.example.data.remote.DropboxHttpException
import com.example.data.remote.DropboxUploader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

data class SnapBoxUiState(
    val isLoaded: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val records: List<UploadRecordEntity> = emptyList(),
    val flashMode: CameraFlashMode = CameraFlashMode.AUTO,
    val latestRecordId: Long? = null,
    val isConnectingDropbox: Boolean = false,
    val statusBanner: String? = null,
    val sessionSnapCount: Int = 0
) {
    val latestRecord: UploadRecordEntity?
        get() = records.firstOrNull { it.id == latestRecordId } ?: records.firstOrNull()

    val activeUploadingCount: Int
        get() = records.count {
            it.status == UploadStatus.UPLOADING || it.status == UploadStatus.PENDING
        }

    val pendingCount: Int
        get() = records.count {
            it.status == UploadStatus.PENDING ||
                it.status == UploadStatus.UPLOADING ||
                it.status == UploadStatus.WAITING_WIFI ||
                it.status == UploadStatus.FAILED
        }
}

class SnapBoxViewModel @JvmOverloads constructor(
    application: Application,
    private val settingsRepo: SettingsRepository = SettingsRepository(application),
    private val dao: UploadRecordDao = SnapBoxDatabase.getInstance(application).uploadRecordDao(),
    private val dropboxUploader: DropboxUploader = DropboxUploader()
) : AndroidViewModel(application) {

    private val flashModeFlow = MutableStateFlow(CameraFlashMode.AUTO)
    private val latestRecordIdFlow = MutableStateFlow<Long?>(null)
    private val isConnectingFlow = MutableStateFlow(false)
    private val bannerFlow = MutableStateFlow<String?>(null)
    private val loadedFlow = MutableStateFlow(true)
    private val sessionSnapCountFlow = MutableStateFlow(0)

    private val sequenceCounter = AtomicInteger(0)
    private val consumedOAuthCodes = mutableSetOf<String>()
    private val queueTriggerChannel = Channel<Unit>(Channel.CONFLATED)

    val uiState: StateFlow<SnapBoxUiState> = combine(
        settingsRepo.settingsFlow,
        dao.observeAll(),
        flashModeFlow,
        latestRecordIdFlow,
        isConnectingFlow,
        bannerFlow,
        loadedFlow,
        sessionSnapCountFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SnapBoxUiState(
            isLoaded = values[6] as Boolean,
            settings = values[0] as UserSettings,
            records = values[1] as List<UploadRecordEntity>,
            flashMode = values[2] as CameraFlashMode,
            latestRecordId = values[3] as Long?,
            isConnectingDropbox = values[4] as Boolean,
            statusBanner = values[5] as String?,
            sessionSnapCount = values[7] as Int
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SnapBoxUiState(
            isLoaded = true,
            settings = UserSettings(
                hasCompletedOnboarding = settingsRepo.hasCompletedOnboardingSync()
            )
        )
    )

    init {
        // Start the dedicated background upload queue worker
        viewModelScope.launch(Dispatchers.IO) {
            val existingCount = runCatching { dao.getTotalCount() }.getOrDefault(0)
            sequenceCounter.compareAndSet(0, existingCount)
            // Resume any interrupted uploads from previous session
            queueTriggerChannel.trySend(Unit)
            for (trigger in queueTriggerChannel) {
                drainUploadQueue()
            }
        }
    }

    fun clearBanner() {
        bannerFlow.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsRepo.setOnboardingCompleted(true)
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            settingsRepo.setOnboardingCompleted(false)
        }
    }

    fun selectSubject(subject: SubjectFolder) {
        viewModelScope.launch {
            settingsRepo.setSelectedSubject(subject)
        }
    }

    fun cycleFlashMode() {
        flashModeFlow.value = when (flashModeFlow.value) {
            CameraFlashMode.AUTO -> CameraFlashMode.ON
            CameraFlashMode.ON -> CameraFlashMode.OFF
            CameraFlashMode.OFF -> CameraFlashMode.AUTO
        }
    }

    fun toggleGridLines() {
        viewModelScope.launch {
            settingsRepo.setShowGridLines(!uiState.value.settings.showGridLines)
        }
    }

    fun updateBaseFolder(folder: String) {
        viewModelScope.launch {
            settingsRepo.setBaseFolder(folder)
            bannerFlow.value = "기본 저장 폴더가 변경되었어요"
        }
    }

    fun updateAutoSubfolder(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setAutoSubjectSubfolder(enabled)
        }
    }

    fun updateQualityPreset(preset: QualityPreset) {
        viewModelScope.launch {
            settingsRepo.setQualityPreset(preset)
        }
    }

    fun updateNamingRule(rule: FileNamingRule) {
        viewModelScope.launch {
            settingsRepo.setFileNamingRule(rule)
        }
    }

    fun updateWifiOnly(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setWifiOnlyUpload(enabled)
            if (!enabled) {
                retryAllPending()
            }
        }
    }

    fun updateDeleteLocal(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepo.setDeleteLocalAfterUpload(enabled)
        }
    }

    suspend fun prepareDropboxOAuthUrl(
        appKey: String,
        useRedirectUri: Boolean = true
    ): String {
        val cleanKey = appKey.trim()
        val verifier = dropboxUploader.generateCodeVerifier()
        val state = dropboxUploader.generateState()
        settingsRepo.savePkcePending(
            appKey = cleanKey,
            codeVerifier = verifier,
            state = state,
            useRedirectUri = useRedirectUri
        )
        return dropboxUploader.buildPkceAuthUrl(
            appKey = cleanKey,
            codeVerifier = verifier,
            state = state,
            useRedirectUri = useRedirectUri
        )
    }

    fun handleOAuthRedirect(uri: Uri) {
        val error = uri.getQueryParameter("error_description") ?: uri.getQueryParameter("error")
        if (!error.isNullOrBlank()) {
            bannerFlow.value = "Dropbox 연결이 취소되었어요: $error"
            return
        }
        val code = uri.getQueryParameter("code")?.trim().orEmpty()
        if (code.isBlank()) return
        if (!consumedOAuthCodes.add(code)) {
            // Already handled this authorization code
            return
        }
        val incomingState = uri.getQueryParameter("state")?.trim().orEmpty()

        viewModelScope.launch(Dispatchers.IO) {
            isConnectingFlow.value = true
            val pending = settingsRepo.getPkcePending()
            if (pending.appKey.isBlank() || pending.codeVerifier.isBlank()) {
                isConnectingFlow.value = false
                bannerFlow.value = "인증 세션이 만료되었어요. 다시 연결을 시도해 주세요."
                return@launch
            }
            if (pending.state.isNotBlank() && incomingState.isNotBlank() && pending.state != incomingState) {
                isConnectingFlow.value = false
                bannerFlow.value = "보안 상태값(state)이 일치하지 않아요. 다시 시도해 주세요."
                return@launch
            }

            completeCodeExchange(
                appKey = pending.appKey,
                code = code,
                codeVerifier = pending.codeVerifier,
                useRedirectUri = true
            )
            isConnectingFlow.value = false
        }
    }

    fun exchangeManualAuthCode(appKeyInput: String, rawAuthCode: String) {
        val code = rawAuthCode.trim()
        if (code.isBlank()) {
            bannerFlow.value = "인증 코드를 입력해 주세요."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            isConnectingFlow.value = true
            val pending = settingsRepo.getPkcePending()
            val effectiveAppKey = appKeyInput.trim().ifBlank { pending.appKey }
            if (effectiveAppKey.isBlank() || pending.codeVerifier.isBlank()) {
                isConnectingFlow.value = false
                bannerFlow.value = "먼저 '1단계: 인증 페이지 열기' 버튼을 눌러 코드를 발급받아 주세요."
                return@launch
            }
            completeCodeExchange(
                appKey = effectiveAppKey,
                code = code,
                codeVerifier = pending.codeVerifier,
                useRedirectUri = pending.useRedirectUri
            )
            isConnectingFlow.value = false
        }
    }

    private suspend fun completeCodeExchange(
        appKey: String,
        code: String,
        codeVerifier: String,
        useRedirectUri: Boolean
    ) {
        val tokenResult = dropboxUploader.exchangeCodeForToken(
            appKey = appKey,
            code = code,
            codeVerifier = codeVerifier,
            useRedirectUri = useRedirectUri
        )
        tokenResult.fold(
            onSuccess = { auth ->
                val account = dropboxUploader.fetchCurrentAccount(auth.accessToken).getOrNull()
                settingsRepo.saveDropboxConnection(
                    accessToken = auth.accessToken,
                    displayName = account?.displayName ?: "Dropbox 연결됨",
                    email = account?.email ?: "",
                    appKey = appKey,
                    refreshToken = auth.refreshToken
                )
                bannerFlow.value = "Dropbox 연결 완료! 이제 찍으면 바로 대기열에서 자동 전송돼요."
                dao.resetRetryableToPending()
                queueTriggerChannel.trySend(Unit)
            },
            onFailure = { err ->
                bannerFlow.value = err.message ?: "Dropbox 인증 코드 교환에 실패했어요."
            }
        )
    }

    fun connectWithToken(rawToken: String) {
        val token = rawToken.trim()
        if (token.isBlank()) {
            bannerFlow.value = "액세스 토큰을 입력해 주세요."
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            isConnectingFlow.value = true
            dropboxUploader.fetchCurrentAccount(token).fold(
                onSuccess = { account ->
                    settingsRepo.saveDropboxConnection(
                        accessToken = token,
                        displayName = account.displayName,
                        email = account.email
                    )
                    bannerFlow.value = "${account.displayName} 계정으로 연결되었어요!"
                    dao.resetRetryableToPending()
                    queueTriggerChannel.trySend(Unit)
                },
                onFailure = { err ->
                    bannerFlow.value = err.message ?: "토큰 확인에 실패했어요."
                }
            )
            isConnectingFlow.value = false
        }
    }

    fun disconnectDropbox() {
        viewModelScope.launch {
            settingsRepo.disconnectDropbox()
            bannerFlow.value = "Dropbox 연결이 해제되었어요."
        }
    }

    /**
     * Ultra-fast continuous capture entry point for bitmap frames (e.g. burst shooting from viewfinder)
     * so rapid "찰칵 찰칵" taps immediately enqueue into the background upload queue without waiting.
     */
    fun onBurstBitmapCaptured(bitmap: Bitmap) {
        sessionSnapCountFlow.value += 1
        val seq = sequenceCounter.incrementAndGet()

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val currentSettings = settingsRepo.settingsFlow.first()
                val subject = currentSettings.selectedSubject
                val snapsDir = File(getApplication<Application>().filesDir, "snaps").apply { mkdirs() }
                val fileName = buildUniqueFileName(snapsDir, subject, currentSettings.fileNamingRule, seq)
                val targetFile = File(snapsDir, fileName)

                val scaled = if (
                    currentSettings.qualityPreset.maxDimensionPx > 0 &&
                    maxOf(bitmap.width, bitmap.height) > currentSettings.qualityPreset.maxDimensionPx
                ) {
                    val scale = currentSettings.qualityPreset.maxDimensionPx.toFloat() /
                        maxOf(bitmap.width, bitmap.height).toFloat()
                    val newW = (bitmap.width * scale).toInt().coerceAtLeast(1)
                    val newH = (bitmap.height * scale).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(bitmap, newW, newH, true)
                } else {
                    bitmap
                }

                FileOutputStream(targetFile).use { out ->
                    scaled.compress(
                        Bitmap.CompressFormat.JPEG,
                        currentSettings.qualityPreset.jpegQuality.coerceIn(50, 100),
                        out
                    )
                }
                if (scaled !== bitmap) {
                    scaled.recycle()
                }

                enqueueCapturedFile(targetFile, fileName, subject, currentSettings)
            }.onFailure { err ->
                bannerFlow.value = "촬영 처리 오류: ${err.javaClass.simpleName}: ${err.message}"
            }
        }
    }

    /**
     * File-based capture entry point. Enqueues into the Room upload queue immediately
     * and wakes up the background upload worker so shooting never waits for uploading.
     */
    fun onPhotoCaptured(rawFile: File) {
        sessionSnapCountFlow.value += 1
        val seq = sequenceCounter.incrementAndGet()

        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val currentSettings = settingsRepo.settingsFlow.first()
                val subject = currentSettings.selectedSubject
                val snapsDir = File(getApplication<Application>().filesDir, "snaps").apply { mkdirs() }
                val fileName = buildUniqueFileName(snapsDir, subject, currentSettings.fileNamingRule, seq)
                val processedFile = File(snapsDir, fileName)

                // Move/copy rawFile into snapsDir immediately so the queue item exists right away
                if (rawFile.exists() && rawFile.absolutePath != processedFile.absolutePath) {
                    rawFile.copyTo(processedFile, overwrite = true)
                    rawFile.delete()
                }

                enqueueCapturedFile(processedFile, fileName, subject, currentSettings)
            }.onFailure { err ->
                bannerFlow.value = "파일 처리 오류: ${err.javaClass.simpleName}: ${err.message}"
            }
        }
    }

    private suspend fun enqueueCapturedFile(
        localFile: File,
        fileName: String,
        subject: SubjectFolder,
        settings: UserSettings
    ) {
        val dropboxPath = buildDropboxPath(settings, subject, fileName)
        val initialStatus = when {
            !settings.dropboxConnected || settings.dropboxAccessToken.isBlank() -> UploadStatus.PENDING
            settings.wifiOnlyUpload && !isOnWifi() -> UploadStatus.WAITING_WIFI
            else -> UploadStatus.PENDING
        }
        val initialNote = when {
            !settings.dropboxConnected || settings.dropboxAccessToken.isBlank() ->
                "대기열 저장됨 · Dropbox 연결 시 자동 전송"
            settings.wifiOnlyUpload && !isOnWifi() ->
                "Wi-Fi 연결 시 자동 전송됩니다"
            else -> null
        }

        val entity = UploadRecordEntity(
            localPath = localFile.absolutePath,
            fileName = fileName,
            subjectLabel = subject.displayName,
            dropboxPath = dropboxPath,
            fileSizeBytes = localFile.length(),
            statusName = initialStatus.name,
            errorMessage = initialNote
        )
        val insertedId = dao.insert(entity)
        latestRecordIdFlow.value = insertedId
        // Wake up background upload worker without waiting
        queueTriggerChannel.trySend(Unit)
    }

    fun onPickFromGallery(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<Application>()
            val tempFile = File(app.cacheDir, "picked_${System.nanoTime()}.jpg")
            val copied = runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    tempFile.outputStream().use { output -> input.copyTo(output) }
                }
                tempFile.exists() && tempFile.length() > 0L
            }.getOrDefault(false)

            if (copied) {
                onPhotoCaptured(tempFile)
            } else {
                bannerFlow.value = "선택한 사진을 불러오지 못했어요."
            }
        }
    }

    fun retryUpload(record: UploadRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(record.copy(statusName = UploadStatus.PENDING.name, errorMessage = null))
            queueTriggerChannel.trySend(Unit)
        }
    }

    fun retryAllPending() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.resetRetryableToPending()
            queueTriggerChannel.trySend(Unit)
        }
    }

    fun deleteRecord(record: UploadRecordEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(record.localPath)
            if (file.exists()) file.delete()
            dao.delete(record)
        }
    }

    /**
     * Background FIFO upload queue processor.
     * Drains all PENDING photos sequentially in the background while the user continues snapping.
     */
    private suspend fun drainUploadQueue() {
        while (true) {
            val currentSettings = settingsRepo.settingsFlow.first()
            if (!currentSettings.dropboxConnected || currentSettings.dropboxAccessToken.isBlank()) {
                return
            }
            val pendingBatch = dao.getNextPendingRecords()
            if (pendingBatch.isEmpty()) {
                return
            }

            for (record in pendingBatch) {
                val latestSettings = settingsRepo.settingsFlow.first()
                if (!latestSettings.dropboxConnected || latestSettings.dropboxAccessToken.isBlank()) {
                    return
                }
                if (latestSettings.wifiOnlyUpload && !isOnWifi()) {
                    dao.update(
                        record.copy(
                            statusName = UploadStatus.WAITING_WIFI.name,
                            errorMessage = "Wi-Fi 연결 시 자동 전송됩니다"
                        )
                    )
                    continue
                }
                processAndUploadRecord(record, latestSettings)
            }
        }
    }

    private suspend fun processAndUploadRecord(record: UploadRecordEntity, settings: UserSettings) {
        val localFile = File(record.localPath)
        if (!localFile.exists()) {
            dao.update(
                record.copy(
                    statusName = UploadStatus.FAILED.name,
                    errorMessage = "로컬 파일을 찾을 수 없어요"
                )
            )
            return
        }

        dao.update(record.copy(statusName = UploadStatus.UPLOADING.name, errorMessage = null))

        // Optimize image dimensions/JPEG quality in background before uploading
        runCatching {
            dropboxUploader.processImageFile(
                sourceFile = localFile,
                targetFile = localFile,
                maxDimensionPx = settings.qualityPreset.maxDimensionPx,
                jpegQuality = settings.qualityPreset.jpegQuality
            )
        }

        var activeToken = settings.dropboxAccessToken
        var result = dropboxUploader.uploadImageFile(
            accessToken = activeToken,
            localFile = localFile,
            dropboxPath = record.dropboxPath
        )

        // If access token expired (HTTP 401) and we have a refresh token, automatically refresh and retry once
        val failure = result.exceptionOrNull()
        if (failure is DropboxHttpException && failure.code == 401) {
            val (appKey, refreshToken) = settingsRepo.getRefreshTokenInfo()
            if (appKey.isNotBlank() && refreshToken.isNotBlank()) {
                val refreshed = dropboxUploader.refreshAccessToken(appKey, refreshToken).getOrNull()
                if (!refreshed.isNullOrBlank()) {
                    settingsRepo.updateAccessToken(refreshed)
                    activeToken = refreshed
                    result = dropboxUploader.uploadImageFile(
                        accessToken = activeToken,
                        localFile = localFile,
                        dropboxPath = record.dropboxPath
                    )
                }
            }
        }

        result.fold(
            onSuccess = { uploadedPath ->
                val finalSize = localFile.length()
                if (settings.deleteLocalAfterUpload && localFile.exists()) {
                    localFile.delete()
                }
                dao.update(
                    record.copy(
                        dropboxPath = uploadedPath,
                        fileSizeBytes = finalSize,
                        statusName = UploadStatus.UPLOADED.name,
                        errorMessage = null
                    )
                )
            },
            onFailure = { err ->
                dao.update(
                    record.copy(
                        statusName = UploadStatus.FAILED.name,
                        errorMessage = err.message ?: "전송 중 문제가 발생했어요"
                    )
                )
            }
        )
    }

    private fun buildUniqueFileName(
        snapsDir: File,
        subject: SubjectFolder,
        rule: FileNamingRule,
        seq: Int
    ): String {
        val now = Date()
        val subjectSlug = if (subject == SubjectFolder.ALL) "공부" else subject.subfolderName
        var attempt = seq
        while (true) {
            val seqFormatted = String.format(Locale.US, "%03d", attempt)
            val candidate = when (rule) {
                FileNamingRule.DATE_SUBJECT_SEQ -> {
                    val datePart = SimpleDateFormat("yyyyMMdd", Locale.KOREA).format(now)
                    "${datePart}_${subjectSlug}_${seqFormatted}.jpg"
                }
                FileNamingRule.SUBJECT_TIME -> {
                    val timePart = SimpleDateFormat("HHmmss", Locale.KOREA).format(now)
                    "${subjectSlug}_${timePart}_${seqFormatted}.jpg"
                }
            }
            if (!File(snapsDir, candidate).exists()) {
                return candidate
            }
            attempt = sequenceCounter.incrementAndGet()
        }
    }

    private fun buildDropboxPath(
        settings: UserSettings,
        subject: SubjectFolder,
        fileName: String
    ): String {
        val cleanBase = settings.baseFolder.trimEnd('/').ifBlank { "/SnapBox" }
        return if (settings.autoSubjectSubfolder && subject.subfolderName.isNotBlank()) {
            "$cleanBase/${subject.subfolderName}/$fileName"
        } else {
            "$cleanBase/$fileName"
        }
    }

    private fun isOnWifi(): Boolean {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
    }
}
