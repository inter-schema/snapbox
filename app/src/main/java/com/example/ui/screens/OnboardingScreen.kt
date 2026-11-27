package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SubjectFolder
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
import com.example.ui.theme.WarmApricot
import com.example.ui.theme.WarmLinen
import com.example.ui.theme.WarmSeashell

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    dropboxConnected: Boolean,
    selectedSubject: SubjectFolder,
    onSelectSubject: (SubjectFolder) -> Unit,
    onOpenDropboxConnect: () -> Unit,
    onStartCamera: () -> Unit
) {
    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(WarmSeashell, ChampagneCream.copy(alpha = 0.7f), MistyRose)
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .drawBehind {
                drawCircle(
                    color = MelonCoral.copy(alpha = 0.25f),
                    radius = size.width * 0.42f,
                    center = Offset(size.width * 0.92f, size.height * 0.08f)
                )
                drawCircle(
                    color = SageMint.copy(alpha = 0.45f),
                    radius = size.width * 0.36f,
                    center = Offset(size.width * 0.06f, size.height * 0.48f)
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Top student badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SageMint,
                    border = BorderStroke(1.dp, SageDeep.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.School,
                            contentDescription = null,
                            tint = SageDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.onboarding_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = SageDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Title & subtitle
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_title),
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkEspresso
                    )
                    Text(
                        text = stringResource(R.string.onboarding_subtitle),
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted
                    )
                }

                // Hero illustration card with floating pastel tag
                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MistyRose,
                        border = BorderStroke(1.5.dp, BlushPink),
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_onboarding_hero),
                            contentDescription = "문제집 사진을 찍어 Dropbox로 바로 보내는 일러스트",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(188.dp)
                                .clip(RoundedCornerShape(28.dp))
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PeachApricot,
                        border = BorderStroke(1.dp, WarmApricot),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = (-12).dp, y = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = InkEspresso,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "ChatGPT 파일 제한 해결!",
                                style = MaterialTheme.typography.labelMedium,
                                color = InkEspresso,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                // 3-Step Workflow Cards
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardingFlowStep(
                        stepLabel = "01",
                        title = "문제집 · 칠판 찰칵 촬영",
                        description = "저장 버튼 누를 필요 없이 찍자마자 바로 전송 대기열로 들어가요.",
                        icon = Icons.Rounded.CameraAlt,
                        cardColor = ChampagneCream
                    )
                    OnboardingFlowStep(
                        stepLabel = "02",
                        title = "내 Dropbox 과목 폴더에 자동 저장",
                        description = "수학·영어·필기 폴더별로 자동 정리되어 폰 용량도 차지하지 않아요.",
                        icon = Icons.Rounded.CloudDone,
                        cardColor = WarmLinen
                    )
                    OnboardingFlowStep(
                        stepLabel = "03",
                        title = "ChatGPT에서 Dropbox로 바로 불러오기",
                        description = "ChatGPT '+' 버튼 → Dropbox 연결로 파일 첨부 제한을 가볍게 넘겨보세요.",
                        icon = Icons.Rounded.FolderSpecial,
                        cardColor = SageMint
                    )
                }

                // Quick Subject Folder Selector
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = WarmSeashell,
                    border = BorderStroke(1.dp, RoseOutline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "지금 공부 중인 과목을 골라볼까요?",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkEspresso
                        )
                        Text(
                            text = "선택한 폴더(/SnapBox/${if (selectedSubject.subfolderName.isBlank()) "전체" else selectedSubject.subfolderName})로 바로 저장돼요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SubjectFolder.entries.filter { it != SubjectFolder.ALL }.forEach { subject ->
                                val isSelected = subject == selectedSubject
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectSubject(subject) },
                                    label = { Text(subject.displayName) },
                                    leadingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MistyRose,
                                        labelColor = InkMuted,
                                        selectedContainerColor = MelonCoral,
                                        selectedLabelColor = InkEspresso,
                                        selectedLeadingIconColor = CoralAccent
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = isSelected,
                                        borderColor = RoseOutline,
                                        selectedBorderColor = CoralAccent
                                    ),
                                    modifier = Modifier.testTag("onboarding_subject_${subject.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Action Dock
            Surface(
                color = WarmSeashell.copy(alpha = 0.96f),
                shadowElevation = 8.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .navigationBarsPadding()
                        .padding(horizontal = 22.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (dropboxConnected) {
                        Button(
                            onClick = onStartCamera,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAccent,
                                contentColor = CoralOnAccent
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("btn_onboarding_start_camera")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Dropbox 연결됨 · 카메라 바로 시작", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Button(
                            onClick = onOpenDropboxConnect,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAccent,
                                contentColor = CoralOnAccent
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("btn_onboarding_connect_dropbox")
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.onboarding_cta_connect),
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onStartCamera,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.2.dp, RoseOutline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MistyRose.copy(alpha = 0.55f),
                                contentColor = InkEspresso
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_onboarding_skip_camera")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                tint = CoralAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.onboarding_cta_camera),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingFlowStep(
    stepLabel: String,
    title: String,
    description: String,
    icon: ImageVector,
    cardColor: Color
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardColor,
        border = BorderStroke(1.dp, RoseOutline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = WarmSeashell,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CoralAccent,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stepLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = CoralAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = InkEspresso
                    )
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkMuted
                )
            }
        }
    }
}
