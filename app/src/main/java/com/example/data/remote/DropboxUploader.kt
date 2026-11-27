package com.example.data.remote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.TimeUnit

data class DropboxAccountInfo(
    val displayName: String,
    val email: String
)

data class DropboxAuthResult(
    val accessToken: String,
    val refreshToken: String = "",
    val accountId: String = ""
)

class DropboxUploader(
    private val client: OkHttpClient = defaultOkHttpClient()
) {

    fun generateCodeVerifier(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun generateState(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun computeCodeChallenge(codeVerifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(codeVerifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
    }

    fun buildPkceAuthUrl(
        appKey: String,
        codeVerifier: String,
        state: String = "",
        useRedirectUri: Boolean = true,
        scope: String = "files.content.write"
    ): String {
        val codeChallenge = computeCodeChallenge(codeVerifier)
        val builder = Uri.Builder()
            .scheme("https")
            .authority("www.dropbox.com")
            .path("/oauth2/authorize")
            .appendQueryParameter("client_id", appKey.trim())
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("code_challenge", codeChallenge)
            .appendQueryParameter("code_challenge_method", "S256")
            .appendQueryParameter("token_access_type", "offline")

        if (scope.isNotBlank()) {
            builder.appendQueryParameter("scope", scope.trim())
        }

        if (useRedirectUri) {
            builder.appendQueryParameter("redirect_uri", REDIRECT_URI)
            if (state.isNotBlank()) {
                builder.appendQueryParameter("state", state)
            }
        }
        return builder.build().toString()
    }

    suspend fun exchangeCodeForToken(
        appKey: String,
        code: String,
        codeVerifier: String,
        useRedirectUri: Boolean = true
    ): Result<DropboxAuthResult> = withContext(Dispatchers.IO) {
        runCatching {
            val formBuilder = FormBody.Builder()
                .add("code", code.trim())
                .add("grant_type", "authorization_code")
                .add("client_id", appKey.trim())
                .add("code_verifier", codeVerifier.trim())

            if (useRedirectUri) {
                formBuilder.add("redirect_uri", REDIRECT_URI)
            }

            val request = Request.Builder()
                .url("https://api.dropboxapi.com/oauth2/token")
                .post(formBuilder.build())
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(
                        "Dropbox 토큰 발급 실패 (${response.code}): ${extractDropboxError(bodyString)}"
                    )
                }
                val json = JSONObject(bodyString)
                DropboxAuthResult(
                    accessToken = json.getString("access_token"),
                    refreshToken = json.optString("refresh_token", ""),
                    accountId = json.optString("account_id", "")
                )
            }
        }
    }

    suspend fun refreshAccessToken(
        appKey: String,
        refreshToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val form = FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("refresh_token", refreshToken.trim())
                .add("client_id", appKey.trim())
                .build()

            val request = Request.Builder()
                .url("https://api.dropboxapi.com/oauth2/token")
                .post(form)
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IllegalStateException(
                        "토큰 갱신 실패 (${response.code}): ${extractDropboxError(bodyString)}"
                    )
                }
                val json = JSONObject(bodyString)
                json.getString("access_token")
            }
        }
    }

    suspend fun fetchCurrentAccount(accessToken: String): Result<DropboxAccountInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://api.dropboxapi.com/2/users/get_current_account")
                .addHeader("Authorization", "Bearer ${accessToken.trim()}")
                .post("null".toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    // If the token is valid but only has files.content.write (without account_info.read),
                    // Dropbox returns 400 missing_scope: account_info.read. Treat it as a valid personal account.
                    if (bodyString.contains("missing_scope") || bodyString.contains("account_info.read")) {
                        return@runCatching DropboxAccountInfo(
                            displayName = "Dropbox 개인 계정",
                            email = "사진 자동 업로드 연결됨"
                        )
                    }
                    throw IllegalStateException("계정 확인 실패 (${response.code}): 토큰을 다시 확인해 주세요.")
                }
                val json = JSONObject(bodyString)
                val nameObj = json.optJSONObject("name")
                val displayName = nameObj?.optString("display_name") ?: "Dropbox 사용자"
                val email = json.optString("email", "")
                DropboxAccountInfo(displayName = displayName, email = email)
            }
        }
    }

    suspend fun uploadImageFile(
        accessToken: String,
        localFile: File,
        dropboxPath: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = localFile.readBytes()
            val argJson = JSONObject().apply {
                put("path", dropboxPath)
                put("mode", "add")
                put("autorename", true)
                put("mute", false)
            }.toString()

            val request = Request.Builder()
                .url("https://content.dropboxapi.com/2/files/upload")
                .addHeader("Authorization", "Bearer ${accessToken.trim()}")
                .addHeader("Dropbox-API-Arg", escapeNonAsciiForHttpHeader(argJson))
                .post(bytes.toRequestBody("application/octet-stream".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val bodyString = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw DropboxHttpException(
                        code = response.code,
                        message = "업로드 오류 (${response.code}): ${extractDropboxError(bodyString)}"
                    )
                }
                val json = JSONObject(bodyString)
                json.optString("path_display", dropboxPath)
            }
        }
    }

    fun processImageFile(
        sourceFile: File,
        targetFile: File,
        maxDimensionPx: Int,
        jpegQuality: Int
    ): File {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOptions)

        var inSampleSize = 1
        if (maxDimensionPx > 0 && boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
            val maxOriginal = maxOf(boundsOptions.outWidth, boundsOptions.outHeight)
            while (maxOriginal / inSampleSize > maxDimensionPx * 2) {
                inSampleSize *= 2
            }
        }

        val decodeOptions = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
        if (decoded == null) {
            if (sourceFile.absolutePath != targetFile.absolutePath) {
                targetFile.parentFile?.mkdirs()
                sourceFile.copyTo(targetFile, overwrite = true)
            }
            return targetFile
        }

        val exifOrientation = runCatching {
            ExifInterface(sourceFile.absolutePath)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val rotated = rotateBitmapIfNeeded(decoded, exifOrientation)
        val scaled = if (maxDimensionPx > 0 && maxOf(rotated.width, rotated.height) > maxDimensionPx) {
            val scale = maxDimensionPx.toFloat() / maxOf(rotated.width, rotated.height).toFloat()
            val newW = (rotated.width * scale).toInt().coerceAtLeast(1)
            val newH = (rotated.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, newW, newH, true).also {
                if (it != rotated) rotated.recycle()
            }
        } else {
            rotated
        }

        val outStream = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(50, 100), outStream)
        scaled.recycle()

        targetFile.parentFile?.mkdirs()
        targetFile.writeBytes(outStream.toByteArray())
        return targetFile
    }

    private fun rotateBitmapIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true).also {
            if (it != bitmap) bitmap.recycle()
        }
    }

    internal fun escapeNonAsciiForHttpHeader(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch.code < 0x80) {
                sb.append(ch)
            } else {
                sb.append(String.format("\\u%04x", ch.code))
            }
        }
        return sb.toString()
    }

    private fun extractDropboxError(body: String): String {
        return runCatching {
            val json = JSONObject(body)
            json.optString(
                "error_description",
                json.optString("error_summary", body.take(120))
            )
        }.getOrDefault(body.take(120))
    }

    companion object {
        const val REDIRECT_URI = "snapbox://oauth"

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }
}

class DropboxHttpException(val code: Int, override val message: String) : IllegalStateException(message)
