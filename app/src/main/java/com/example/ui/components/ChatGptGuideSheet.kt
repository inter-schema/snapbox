package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BlushPink
import com.example.ui.theme.ChampagneCream
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralOnAccent
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PeachApricot
import com.example.ui.theme.RoseOutline
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageMint
import com.example.ui.theme.WarmSeashell

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatGptGuideSheet(
    targetFolderPath: String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmSeashell,
        contentColor = InkEspresso
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = PeachApricot,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = InkEspresso,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Column {
                    Text(
                        text = "ChatGPT에서 사진 불러오는 방법",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkEspresso
                    )
                    Text(
                        text = "저장 위치: $targetFolderPath",
                        style = MaterialTheme.typography.labelMedium,
                        color = SageDeep
                    )
                }
            }

            GuideStepCard(
                step = "1",
                title = "SnapBox 카메라로 찰칵 찍기",
                description = "모르는 수학 문제, 영어 지문, 칠판 필기를 찍으면 Dropbox 과목 폴더로 바로 저장돼요.",
                icon = Icons.Rounded.CameraAlt,
                containerColor = ChampagneCream
            )
            GuideStepCard(
                step = "2",
                title = "ChatGPT 입력창 '+' 버튼 누르기",
                description = "직접 사진 앱에서 고르는 대신 '+' 메뉴에서 '파일 업로드' 또는 '연결된 앱 → Dropbox'를 선택하세요.",
                icon = Icons.Rounded.CloudUpload,
                containerColor = BlushPink
            )
            GuideStepCard(
                step = "3",
                title = "$targetFolderPath 에서 바로 불러오기",
                description = "방금 찍은 과목별 사진이 최신순으로 떠서, 파일 첨부 제한을 우회해 바로 풀이를 물어볼 수 있어요!",
                icon = Icons.Rounded.FolderOpen,
                containerColor = SageMint
            )

            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralAccent,
                    contentColor = CoralOnAccent
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("이해했어요!", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    step: String,
    title: String,
    description: String,
    icon: ImageVector,
    containerColor: Color
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.dp, RoseOutline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = CircleShape,
                color = WarmSeashell,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = InkEspresso,
                    modifier = Modifier.padding(7.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "STEP $step · $title",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkEspresso
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }
    }
}
