package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.DropboxUploader
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.ChampagneCream
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralOnAccent
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MistyRose
import com.example.ui.theme.PeachApricot
import com.example.ui.theme.RoseOutline
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageMint
import com.example.ui.theme.WarmLinen
import com.example.ui.theme.WarmSeashell
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropboxConnectSheet(
    initialAppKey: String,
    isConnecting: Boolean,
    onDismiss: () -> Unit,
    onPrepareOAuthUrl: suspend (String, Boolean) -> String,
    onExchangeManualCode: (String, String) -> Unit,
    onConnectWithToken: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var appKey by remember { mutableStateOf(initialAppKey) }
    var useAutoRedirect by remember { mutableStateOf(true) }
    var manualAuthCode by remember { mutableStateOf("") }
    var accessToken by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmSeashell,
        contentColor = InkEspresso
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SageMint,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = SageDeep,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column {
                    Text(
                        text = "Dropbox 연결하기",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkEspresso
                    )
                    Text(
                        text = "첫 연결 후 앱을 열면 바로 카메라가 켜지고 자동 전송돼요",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                }
            }

            // APK Multi-user Isolation Assurance Banner
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SageMint.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, SageDeep.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = SageDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "APK를 다른 사람이 설치해도 내 클라우드로 올라가지 않아요. 각 기기에서 로그인한 본인의 Dropbox로만 안전하게 전송됩니다.",
                        style = MaterialTheme.typography.labelMedium,
                        color = InkEspresso
                    )
                }
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MistyRose,
                contentColor = InkEspresso
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("OAuth 간편 로그인") },
                    modifier = Modifier.testTag("tab_dropbox_oauth")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("토큰 직접 입력") },
                    modifier = Modifier.testTag("tab_dropbox_token")
                )
            }

            if (selectedTab == 0) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ChampagneCream,
                    border = BorderStroke(1.dp, RoseOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "개인 계정 전용 OAuth 2.0 (scope: files.content.write)",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkEspresso
                        )
                        Text(
                            text = "• App Key는 앱 식별자(Client ID)일 뿐 내 계정 비밀번호가 아니므로, 다른 사람이 로그인하면 그 사람 본인의 Dropbox로만 저장됩니다.\n" +
                                "• '업무용 계정으로 로그인'이 떴다면 Dropbox App Console → Permissions 탭 하단의 Team Scopes 체크를 모두 해제하고 상단 files.content.write만 체크 후 Submit을 눌러주세요.\n" +
                                "• 친구들도 로그인하게 하려면 콘솔 Settings 탭에서 'Enable additional users'를 눌러주세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        if (useAutoRedirect) {
                            AssistChip(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(
                                        ClipData.newPlainText("Redirect URI", DropboxUploader.REDIRECT_URI)
                                    )
                                    Toast.makeText(context, "snapbox://oauth 복사 완료!", Toast.LENGTH_SHORT).show()
                                },
                                label = { Text("${DropboxUploader.REDIRECT_URI} 복사") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = appKey,
                    onValueChange = { appKey = it },
                    label = { Text("Dropbox App Key") },
                    placeholder = { Text("예: abcd1234efgh567") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_dropbox_app_key")
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = useAutoRedirect,
                        onCheckedChange = { useAutoRedirect = it },
                        colors = CheckboxDefaults.colors(checkedColor = CoralAccent),
                        modifier = Modifier.testTag("checkbox_oauth_auto_redirect")
                    )
                    Text(
                        text = "승인 후 앱으로 자동 복귀 (${DropboxUploader.REDIRECT_URI} 사용)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkEspresso
                    )
                }

                Button(
                    onClick = {
                        scope.launch {
                            val authUrl = onPrepareOAuthUrl(appKey, useAutoRedirect)
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))
                            runCatching { context.startActivity(intent) }
                        }
                    },
                    enabled = appKey.isNotBlank() && !isConnecting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralAccent,
                        contentColor = CoralOnAccent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_launch_dropbox_oauth")
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CoralOnAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Link, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (useAutoRedirect) "Dropbox 로그인 페이지 열기" else "1단계: 인증 코드 발급 페이지 열기",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (!useAutoRedirect) {
                    HorizontalDivider(color = RoseOutline.copy(alpha = 0.5f))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = WarmLinen,
                        border = BorderStroke(1.dp, RoseOutline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "2단계: 발급받은 인증 코드 붙여넣기",
                                style = MaterialTheme.typography.titleMedium,
                                color = InkEspresso
                            )
                            OutlinedTextField(
                                value = manualAuthCode,
                                onValueChange = { manualAuthCode = it },
                                label = { Text("Dropbox 인증 코드 (Authorization Code)") },
                                placeholder = { Text("브라우저에 표시된 코드 붙여넣기") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_dropbox_auth_code")
                            )
                            Button(
                                onClick = { onExchangeManualCode(appKey, manualAuthCode) },
                                enabled = manualAuthCode.isNotBlank() && !isConnecting,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SageDeep,
                                    contentColor = WarmSeashell
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("btn_exchange_manual_code")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("인증 코드로 연결 완료", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ChampagneCream,
                    border = BorderStroke(1.dp, RoseOutline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "생성한 액세스 토큰으로 즉시 연결",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkEspresso
                        )
                        Text(
                            text = "Dropbox App Console에서 발급한 Generated Access Token(files.content.write 권한 포함)을 붙여넣으면 바로 계정을 확인하고 연결합니다.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = PeachApricot.copy(alpha = 0.85f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = AmberDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "주의: 액세스 토큰(sl.u...)은 내 계정 전용 비밀번호와 같으므로 타인에게 공유하지 마세요. 다른 사람은 'OAuth 간편 로그인' 탭을 사용해야 각자의 클라우드로 연결됩니다.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkEspresso
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = accessToken,
                    onValueChange = { accessToken = it },
                    label = { Text("Dropbox Access Token") },
                    placeholder = { Text("sl.u.xxxx...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_dropbox_token")
                )

                Button(
                    onClick = { onConnectWithToken(accessToken) },
                    enabled = accessToken.isNotBlank() && !isConnecting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralAccent,
                        contentColor = CoralOnAccent
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("btn_connect_dropbox_token")
                ) {
                    if (isConnecting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CoralOnAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Rounded.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("토큰 확인 및 연결하기", fontWeight = FontWeight.Bold)
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("닫기", color = InkMuted)
            }
        }
    }
}
