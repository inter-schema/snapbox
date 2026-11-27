package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FileNamingRule
import com.example.data.model.QualityPreset
import com.example.data.model.UserSettings
import com.example.ui.theme.BlushPink
import com.example.ui.theme.ChampagneCream
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralOnAccent
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MelonCoral
import com.example.ui.theme.MistyRose
import com.example.ui.theme.PeachApricot
import com.example.ui.theme.RoseOutline
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageMint
import com.example.ui.theme.WarmLinen
import com.example.ui.theme.WarmSeashell

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    uploadedCount: Int,
    onBack: () -> Unit,
    onOpenDropboxConnect: () -> Unit,
    onDisconnectDropbox: () -> Unit,
    onUpdateBaseFolder: (String) -> Unit,
    onUpdateAutoSubfolder: (Boolean) -> Unit,
    onUpdateNamingRule: (FileNamingRule) -> Unit,
    onUpdateQualityPreset: (QualityPreset) -> Unit,
    onUpdateWifiOnly: (Boolean) -> Unit,
    onUpdateDeleteLocal: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
    onReplayOnboarding: () -> Unit
) {
    var showFolderDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WarmSeashell,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkEspresso
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("btn_settings_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.nav_back),
                            tint = InkEspresso
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = WarmSeashell
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Section 1: Dropbox Connection Card
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = if (settings.dropboxConnected) SageMint else MistyRose,
                    border = BorderStroke(
                        1.2.dp,
                        if (settings.dropboxConnected) SageDeep.copy(alpha = 0.3f) else RoseOutline
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = WarmSeashell,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Icon(
                                    imageVector = if (settings.dropboxConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                                    contentDescription = null,
                                    tint = if (settings.dropboxConnected) SageDeep else CoralAccent,
                                    modifier = Modifier.padding(11.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (settings.dropboxConnected) {
                                        settings.dropboxDisplayName.ifBlank { "Dropbox 연결됨" }
                                    } else {
                                        "Dropbox 계정이 연결되지 않았어요"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkEspresso
                                )
                                Text(
                                    text = if (settings.dropboxConnected) {
                                        settings.dropboxEmail.ifBlank { "자동 업로드 활성화 · 누적 ${uploadedCount}장" }
                                    } else {
                                        "연결하면 카메라로 찍자마자 자동 저장됩니다."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMuted
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WarmSeashell.copy(alpha = 0.75f)
                        ) {
                            Text(
                                text = "🔒 이 기기 전용 연결: 로그인 정보는 현재 휴대폰 내부에만 저장되며, APK 파일에는 포함되지 않아 다른 사람과 섞이지 않습니다.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }

                        if (settings.dropboxConnected) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = onOpenDropboxConnect,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, SageDeep.copy(alpha = 0.4f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("계정 변경", color = SageDeep)
                                }
                                OutlinedButton(
                                    onClick = onDisconnectDropbox,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, RoseOutline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("btn_disconnect_dropbox")
                                ) {
                                    Text("연결 해제", color = CoralAccent)
                                }
                            }
                        } else {
                            Button(
                                onClick = onOpenDropboxConnect,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralAccent,
                                    contentColor = CoralOnAccent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_settings_connect_dropbox")
                            ) {
                                Text("Dropbox 연결하기", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Section 2: Folder & File Naming
                SettingsGroupCard(
                    title = "저장 폴더 & 파일 이름",
                    containerColor = WarmLinen
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showFolderDialog = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, tint = CoralAccent)
                            Column {
                                Text(
                                    text = "기본 Dropbox 폴더",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkEspresso
                                )
                                Text(
                                    text = settings.baseFolder,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SageDeep,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "폴더 경로 수정",
                            tint = InkMuted
                        )
                    }

                    HorizontalDivider(color = RoseOutline.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Rounded.CheckCircle,
                        title = "과목별 하위 폴더 자동 분류",
                        subtitle = "수학, 영어, 필기 폴더를 자동으로 나눠서 저장해요",
                        checked = settings.autoSubjectSubfolder,
                        onCheckedChange = onUpdateAutoSubfolder,
                        testTag = "switch_auto_subfolder"
                    )

                    HorizontalDivider(color = RoseOutline.copy(alpha = 0.5f))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "자동 파일 이름 형식",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkEspresso
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FileNamingRule.entries.forEach { rule ->
                                val selected = rule == settings.fileNamingRule
                                FilterChip(
                                    selected = selected,
                                    onClick = { onUpdateNamingRule(rule) },
                                    label = { Text(rule.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = WarmSeashell,
                                        selectedContainerColor = MelonCoral,
                                        selectedLabelColor = InkEspresso
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = RoseOutline,
                                        selectedBorderColor = CoralAccent
                                    )
                                )
                            }
                        }
                        Text(
                            text = "예시: ${settings.fileNamingRule.example}",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted
                        )
                    }
                }

                // Section 3: Quality & Data Saving
                SettingsGroupCard(
                    title = "사진 화질 & 데이터 절약",
                    containerColor = ChampagneCream
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.HighQuality, contentDescription = null, tint = CoralAccent)
                        Text(
                            text = "전송 화질 선택",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkEspresso
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        QualityPreset.entries.forEach { preset ->
                            val selected = preset == settings.qualityPreset
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) BlushPink else WarmSeashell.copy(alpha = 0.8f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CoralAccent else RoseOutline.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onUpdateQualityPreset(preset) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { onUpdateQualityPreset(preset) },
                                        colors = RadioButtonDefaults.colors(selectedColor = CoralAccent)
                                    )
                                    Column {
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = InkEspresso
                                        )
                                        Text(
                                            text = preset.subtitle,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = InkMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = RoseOutline.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Rounded.Wifi,
                        title = "Wi-Fi에서만 자동 업로드",
                        subtitle = "모바일 데이터(LTE/5G) 요금을 아낄 수 있어요",
                        checked = settings.wifiOnlyUpload,
                        onCheckedChange = onUpdateWifiOnly,
                        testTag = "switch_wifi_only"
                    )

                    HorizontalDivider(color = RoseOutline.copy(alpha = 0.5f))

                    SettingsSwitchRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "전송 후 기기 임시파일 자동 삭제",
                        subtitle = "Dropbox에 저장이 끝나면 휴대폰 용량을 바로 비워요",
                        checked = settings.deleteLocalAfterUpload,
                        onCheckedChange = onUpdateDeleteLocal,
                        testTag = "switch_delete_local"
                    )
                }

                // Section 4: ChatGPT Guide & Onboarding Replay
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = PeachApricot.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, RoseOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = InkEspresso)
                            Text(
                                text = "ChatGPT 파일첨부 활용 팁",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkEspresso
                            )
                        }
                        Text(
                            text = "Dropbox 폴더에 모아둔 문제집 사진을 ChatGPT에서 직접 불러오는 3단계 방법을 언제든 다시 확인할 수 있어요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onOpenGuide,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CoralAccent,
                                    contentColor = CoralOnAccent
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("사용법 보기")
                            }
                            OutlinedButton(
                                onClick = onReplayOnboarding,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, RoseOutline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = WarmSeashell
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("btn_replay_onboarding")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Replay,
                                    contentDescription = null,
                                    tint = InkEspresso,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("첫 화면 보기", color = InkEspresso)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showFolderDialog) {
        var folderInput by remember(settings.baseFolder) { mutableStateOf(settings.baseFolder) }
        AlertDialog(
            onDismissRequest = { showFolderDialog = false },
            containerColor = WarmSeashell,
            title = { Text("기본 Dropbox 폴더 설정", color = InkEspresso) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Dropbox 최상위 기준 폴더 경로를 입력하세요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                    OutlinedTextField(
                        value = folderInput,
                        onValueChange = { folderInput = it },
                        singleLine = true,
                        label = { Text("폴더 경로") },
                        placeholder = { Text("/SnapBox") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateBaseFolder(folderInput)
                        showFolderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralAccent)
                ) {
                    Text("저장")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFolderDialog = false }) {
                    Text("취소", color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    containerColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border = BorderStroke(1.dp, RoseOutline.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InkEspresso
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CoralAccent)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkEspresso
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = WarmSeashell,
                checkedTrackColor = CoralAccent,
                uncheckedThumbColor = InkMuted,
                uncheckedTrackColor = WarmSeashell
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
