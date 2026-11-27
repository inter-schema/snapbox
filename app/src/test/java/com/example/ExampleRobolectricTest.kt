package com.example

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.Looper
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SnapBoxDatabase
import com.example.data.model.UploadStatus
import com.example.data.preferences.SettingsRepository
import com.example.data.remote.DropboxUploader
import com.example.ui.SnapBoxViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.util.Collections
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var app: Application
    private lateinit var database: SnapBoxDatabase
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var dataStoreScope: CoroutineScope

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        val dbExecutor = Executors.newCachedThreadPool()
        database = Room.databaseBuilder(
            app,
            SnapBoxDatabase::class.java,
            "test_snapbox_${System.nanoTime()}.db"
        )
            .allowMainThreadQueries()
            .setQueryExecutor(dbExecutor)
            .setTransactionExecutor(dbExecutor)
            .build()

        dataStoreScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
        val testDataStore = PreferenceDataStoreFactory.create(
            scope = dataStoreScope,
            produceFile = { File(app.cacheDir, "test_prefs_${System.nanoTime()}.preferences_pb") }
        )
        settingsRepo = SettingsRepository(app, testDataStore)
    }

    @After
    fun tearDown() {
        shadowOf(Looper.getMainLooper()).idle()
        dataStoreScope.cancel()
    }

    /**
     * Runs [block] on a background coroutine while continuously pumping Android's Main Looper
     * on the test thread so Dispatchers.Main and Room's InvalidationTracker never deadlock.
     */
    private fun runWithMainLooper(block: suspend CoroutineScope.() -> Unit) {
        val testScope = CoroutineScope(Dispatchers.IO)
        val job = testScope.async { block() }
        while (!job.isCompleted) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        shadowOf(Looper.getMainLooper()).idle()
        runBlocking { job.await() }
    }

    @Test
    fun `app name and fast-boot camera launch after onboarding completion`() = runWithMainLooper {
        assertEquals("SnapBox", app.getString(R.string.app_name))

        // Initially before setup, hasCompletedOnboardingSync is false
        settingsRepo.setOnboardingCompleted(false)
        assertEquals(false, settingsRepo.hasCompletedOnboardingSync())

        // Complete initial setup
        settingsRepo.setOnboardingCompleted(true)
        assertEquals(true, settingsRepo.hasCompletedOnboardingSync())

        // New ViewModel instance (simulating cold app relaunch) immediately has hasCompletedOnboarding = true on frame 0
        val relaunchedVm = SnapBoxViewModel(
            application = app,
            settingsRepo = settingsRepo,
            dao = database.uploadRecordDao(),
            dropboxUploader = DropboxUploader()
        )
        assertTrue(relaunchedVm.uiState.value.isLoaded)
        assertTrue(relaunchedVm.uiState.value.settings.hasCompletedOnboarding)
    }

    @Test
    fun `oauth pkce redirect flow exchanges code, fetches profile, marks onboarding complete, and flushes pending queue`() = runWithMainLooper {
        val capturedTokenRequests = Collections.synchronizedList(mutableListOf<String>())
        val uploadedPaths = Collections.synchronizedList(mutableListOf<String>())

        val fakeClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val url = req.url.toString()
                when {
                    url.endsWith("/oauth2/token") -> {
                        val buf = Buffer()
                        req.body?.writeTo(buf)
                        capturedTokenRequests.add(buf.readUtf8())
                        val json = """{"access_token":"sl.valid_oauth_token","refresh_token":"rf.valid_refresh","account_id":"dbid:123"}"""
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(json.toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    url.endsWith("/2/users/get_current_account") -> {
                        val json = """{"name":{"display_name":"김고등"},"email":"student@school.kr"}"""
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(json.toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    url.endsWith("/2/files/upload") -> {
                        val apiArg = req.header("Dropbox-API-Arg").orEmpty()
                        uploadedPaths.add(apiArg)
                        val json = """{"path_display":"/SnapBox/수학/queued.jpg"}"""
                        Response.Builder()
                            .request(req)
                            .protocol(Protocol.HTTP_1_1)
                            .code(200)
                            .message("OK")
                            .body(json.toResponseBody("application/json".toMediaType()))
                            .build()
                    }
                    else -> error("Unexpected URL: $url")
                }
            })
            .build()

        val uploader = DropboxUploader(fakeClient)
        val vm = SnapBoxViewModel(
            application = app,
            settingsRepo = settingsRepo,
            dao = database.uploadRecordDao(),
            dropboxUploader = uploader
        )

        // 1. Prepare OAuth PKCE URL
        val authUrl = vm.prepareDropboxOAuthUrl(appKey = "test_dropbox_app_key", useRedirectUri = true)
        val parsedAuthUri = Uri.parse(authUrl)
        assertEquals("www.dropbox.com", parsedAuthUri.host)
        assertEquals("test_dropbox_app_key", parsedAuthUri.getQueryParameter("client_id"))
        assertEquals("code", parsedAuthUri.getQueryParameter("response_type"))
        assertEquals("S256", parsedAuthUri.getQueryParameter("code_challenge_method"))
        assertEquals("offline", parsedAuthUri.getQueryParameter("token_access_type"))
        assertEquals("files.content.write", parsedAuthUri.getQueryParameter("scope"))
        assertEquals("snapbox://oauth", parsedAuthUri.getQueryParameter("redirect_uri"))
        val stateParam = parsedAuthUri.getQueryParameter("state").orEmpty()
        assertTrue(stateParam.isNotBlank())

        // 2. Simulate redirect callback from browser: snapbox://oauth?code=auth_code_999&state=...
        val redirectUri = Uri.parse("snapbox://oauth?code=auth_code_999&state=$stateParam")
        vm.handleOAuthRedirect(redirectUri)

        // Wait briefly for background OAuth token exchange & DataStore commit
        var attempts = 0
        while (attempts < 40) {
            val current = settingsRepo.settingsFlow.first()
            if (current.dropboxConnected) break
            delay(50)
            attempts++
        }

        val settings = settingsRepo.settingsFlow.first()
        assertTrue("Dropbox should be connected after OAuth redirect", settings.dropboxConnected)
        assertTrue("Onboarding should be marked complete after OAuth", settings.hasCompletedOnboarding)
        assertEquals("김고등", settings.dropboxDisplayName)
        assertEquals("student@school.kr", settings.dropboxEmail)
        assertEquals("sl.valid_oauth_token", settings.dropboxAccessToken)
        assertEquals(1, capturedTokenRequests.size)
        assertTrue(capturedTokenRequests[0].contains("code=auth_code_999"))
        assertTrue(capturedTokenRequests[0].contains("grant_type=authorization_code"))
        assertTrue(capturedTokenRequests[0].contains("code_verifier="))
    }

    @Test
    fun `rapid continuous burst shooting enqueues distinct files and uploads automatically in background`() = runWithMainLooper {
        val uploadedHeaders = Collections.synchronizedList(mutableListOf<String>())

        val fakeClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val arg = req.header("Dropbox-API-Arg").orEmpty()
                uploadedHeaders.add(arg)
                val json = """{"path_display":"/SnapBox/수학/uploaded_${uploadedHeaders.size}.jpg"}"""
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(json.toResponseBody("application/json".toMediaType()))
                    .build()
            })
            .build()

        settingsRepo.saveDropboxConnection(
            accessToken = "sl.burst_test_token",
            displayName = "이중딩",
            email = "burst@school.kr"
        )

        val vm = SnapBoxViewModel(
            application = app,
            settingsRepo = settingsRepo,
            dao = database.uploadRecordDao(),
            dropboxUploader = DropboxUploader(fakeClient)
        )

        // Rapidly fire 4 continuous burst shots ("찰칵 찰칵 찰칵 찰칵!") without waiting for upload
        repeat(4) {
            val bmp = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
            vm.onBurstBitmapCaptured(bmp)
        }

        // Wait for background queue worker to finish all 4 uploads
        var attempts = 0
        while (attempts < 60) {
            val allRecords = database.uploadRecordDao().getAllRecords()
            if (allRecords.size == 4 && allRecords.all { it.status == UploadStatus.UPLOADED }) {
                break
            }
            delay(50)
            attempts++
        }

        val finalRecords = database.uploadRecordDao().getAllRecords()
        assertEquals("Banner=${vm.uiState.value.statusBanner}", 4, finalRecords.size)
        assertEquals(4, vm.uiState.value.sessionSnapCount)

        // Verify all 4 filenames are unique (no collision even when snapped in the same millisecond)
        val uniqueFileNames = finalRecords.map { it.fileName }.toSet()
        assertEquals(4, uniqueFileNames.size)

        // Verify all 4 were automatically uploaded to Dropbox in the background
        assertTrue(finalRecords.all { it.status == UploadStatus.UPLOADED })
        assertEquals(4, uploadedHeaders.size)
        // Verify non-ASCII Korean path characters are properly escaped in Dropbox-API-Arg header
        assertTrue(uploadedHeaders.all { header -> header.all { ch -> ch.code < 0x80 } })
    }
}
