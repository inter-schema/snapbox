package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.UploadRecordEntity
import com.example.data.model.UploadStatus
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.ChampagneCream
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CoralOnAccent
import com.example.ui.theme.ErrorSoftContainer
import com.example.ui.theme.ErrorTerracotta
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.InkMuted
import com.example.ui.theme.MistyRose
import com.example.ui.theme.PeachApricot
import com.example.ui.theme.RoseOutline
import com.example.ui.theme.SageDeep
import com.example.ui.theme.SageMint
import com.example.ui.theme.WarmLinen
import com.example.ui.theme.WarmSeashell
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadQueueSheet(
    records: List<UploadRecordEntity>,
    dropboxConnected: Boolean,
    onDismiss: () -> Unit,
    onPickFromGallery: () -> Unit,
    onRetryRecord: (UploadRecordEntity) -> Unit,
    onRetryAll: () -> Unit,
    onDeleteRecord: (UploadRecordEntity) -> Unit,
    onOpenDropboxConnect: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasPending = records.any { it.status != UploadStatus.UPLOADED && it.status != UploadStatus.UPLOADING }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WarmSeashell,
        contentColor = InkEspresso
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "최근 촬영 및 전송 내역",
                        style = MaterialTheme.typography.titleLarge,
                        color = InkEspresso
                    )
                    Text(
                        text = "총 ${records.size}장 · ChatGPT에서 Dropbox 경로로 불러오세요",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkMuted
                    )
                }
                OutlinedButton(
                    onClick = onPickFromGallery,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RoseOutline),
                    modifier = Modifier.testTag("btn_pick_gallery")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = CoralAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("앨범 올리기", color = InkEspresso)
                }
            }

            if (!dropboxConnected) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PeachApricot,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Dropbox가 연결되면 대기 중인 사진이 자동 업로드돼요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkEspresso,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = onOpenDropboxConnect,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CoralAccent,
                                contentColor = CoralOnAccent
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("연결")
                        }
                    }
                }
            } else if (hasPending) {
                Button(
                    onClick = onRetryAll,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CoralAccent,
                        contentColor = CoralOnAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("대기/실패 항목 모두 다시 전송", fontWeight = FontWeight.Bold)
                }
            }

            if (records.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ChampagneCream,
                    border = BorderStroke(1.dp, RoseOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            tint = CoralAccent,
                            modifier = Modifier.size(40.dp)
                        )
                        Text(
                            text = "아직 촬영한 공부 사진이 없어요",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkEspresso
                        )
                        Text(
                            text = "카메라로 문제집이나 필기를 찍으면 바로 이곳에 기록되고 Dropbox로 전송됩니다.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(records, key = { it.id }) { record ->
                        UploadRecordRow(
                            record = record,
                            onRetry = { onRetryRecord(record) },
                            onDelete = { onDeleteRecord(record) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UploadRecordRow(
    record: UploadRecordEntity,
    onRetry: () -> Unit,
    onDelete: () -> Unit
) {
    val file = File(record.localPath)
    val badgeBg = when (record.status) {
        UploadStatus.UPLOADED -> SageMint
        UploadStatus.UPLOADING -> ChampagneCream
        UploadStatus.FAILED -> ErrorSoftContainer
        UploadStatus.WAITING_WIFI, UploadStatus.PENDING -> PeachApricot
    }
    val badgeTint = when (record.status) {
        UploadStatus.UPLOADED -> SageDeep
        UploadStatus.UPLOADING -> CoralAccent
        UploadStatus.FAILED -> ErrorTerracotta
        UploadStatus.WAITING_WIFI, UploadStatus.PENDING -> AmberDeep
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = WarmLinen,
        border = BorderStroke(1.dp, RoseOutline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MistyRose),
                contentAlignment = Alignment.Center
            ) {
                if (file.exists()) {
                    AsyncImage(
                        model = file,
                        contentDescription = record.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.CloudQueue,
                        contentDescription = null,
                        tint = InkMuted
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = record.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    color = InkEspresso,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = record.dropboxPath,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        when (record.status) {
                            UploadStatus.UPLOADING -> CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                color = badgeTint,
                                strokeWidth = 2.dp
                            )
                            UploadStatus.UPLOADED -> Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(13.dp)
                            )
                            UploadStatus.WAITING_WIFI -> Icon(
                                Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(13.dp)
                            )
                            UploadStatus.FAILED -> Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(13.dp)
                            )
                            UploadStatus.PENDING -> Icon(
                                Icons.Rounded.CloudQueue,
                                contentDescription = null,
                                tint = badgeTint,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = record.errorMessage ?: record.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (record.status == UploadStatus.FAILED || record.status == UploadStatus.PENDING || record.status == UploadStatus.WAITING_WIFI) {
                IconButton(onClick = onRetry) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "다시 전송",
                        tint = CoralAccent
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "기록 삭제",
                    tint = InkMuted
                )
            }
        }
    }
}
