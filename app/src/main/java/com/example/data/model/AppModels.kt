package com.example.data.model

enum class SubjectFolder(
    val displayName: String,
    val subfolderName: String
) {
    ALL("전체", ""),
    MATH("수학", "수학"),
    ENGLISH("영어", "영어"),
    KOREAN("국어", "국어"),
    SCIENCE("과학", "과학"),
    NOTES("칠판·필기", "필기")
}

enum class QualityPreset(
    val label: String,
    val subtitle: String,
    val maxDimensionPx: Int,
    val jpegQuality: Int
) {
    LIGHT("가볍게", "빠른 전송 · 데이터 절약", 1280, 76),
    SHARP("선명하게 (추천)", "작은 수식·글씨도 또렷", 1920, 86),
    ORIGINAL("원본 화질", "압축 없는 고해상도", 0, 95)
}

enum class FileNamingRule(
    val label: String,
    val example: String
) {
    DATE_SUBJECT_SEQ("날짜_과목_번호", "20261114_수학_01.jpg"),
    SUBJECT_TIME("과목_시각", "수학_143025.jpg")
}

enum class UploadStatus(val label: String) {
    PENDING("전송 대기"),
    UPLOADING("전송 중"),
    UPLOADED("Dropbox 저장 완료"),
    WAITING_WIFI("Wi-Fi 대기"),
    FAILED("전송 실패")
}

enum class CameraFlashMode(val label: String) {
    AUTO("자동"),
    ON("켜짐"),
    OFF("꺼짐")
}

data class UserSettings(
    val hasCompletedOnboarding: Boolean = false,
    val dropboxConnected: Boolean = false,
    val dropboxDisplayName: String = "",
    val dropboxEmail: String = "",
    val dropboxAccessToken: String = "",
    val dropboxAppKey: String = "",
    val baseFolder: String = "/SnapBox",
    val selectedSubject: SubjectFolder = SubjectFolder.MATH,
    val autoSubjectSubfolder: Boolean = true,
    val qualityPreset: QualityPreset = QualityPreset.SHARP,
    val fileNamingRule: FileNamingRule = FileNamingRule.DATE_SUBJECT_SEQ,
    val wifiOnlyUpload: Boolean = false,
    val deleteLocalAfterUpload: Boolean = false,
    val showGridLines: Boolean = true
)
