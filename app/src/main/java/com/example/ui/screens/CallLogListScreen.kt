package com.example.ui.screens

import android.provider.CallLog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CallMissed
import androidx.compose.material.icons.automirrored.rounded.CallReceived
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CallLogRecord
import com.example.data.RecordFormatters
import com.example.ui.MainUiState
import com.example.ui.theme.SuccessGreen

@Composable
fun CallLogListScreen(
  uiState: MainUiState,
  onRefresh: () -> Unit,
  onDeleteSingle: (CallLogRecord) -> Unit,
  onBatchDelete: () -> Unit,
  onGoHome: () -> Unit,
  onEnableDemoMode: () -> Unit,
  onClearDemoMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val perms = uiState.permissions

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "通话记录管理列表",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text =
                  when {
                    uiState.isCallLogDemoMode -> "演示模式：${uiState.callLogCount} 条测试通话记录"
                    perms.hasCallLogPermissions -> "共读取到 ${uiState.callLogCount} 条通话记录"
                    else -> "尚未开启通话记录读写权限"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onRefresh,
              modifier =
                Modifier.minimumInteractiveComponentSize().testTag("refresh_call_log_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "刷新通话记录")
            }
          }

          if (uiState.isCallLogDemoMode) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.tertiaryContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "当前为本地演示预览数据（不影响系统通话记录）",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onTertiaryContainer,
                  modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearDemoMode) { Text("退出演示") }
              }
            }
          }
        }
      }

      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when {
          uiState.isLoadingCallLogs -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text("正在读取通话记录...", style = MaterialTheme.typography.bodyMedium)
              }
            }
          }

          !perms.hasCallLogPermissions && !uiState.isCallLogDemoMode -> {
            EmptyOrBlockedGuideCard(
              icon = Icons.Rounded.Lock,
              title = "未获得通话记录读写权限",
              description = "请先返回首页开启「通话记录读写权限」开关，授权后即可查看并清理通话记录。",
              primaryButtonLabel = "返回首页去授权",
              primaryTestTag = "go_home_for_call_perm",
              onPrimaryClick = onGoHome,
              secondaryButtonLabel = "加载演示数据（仅预览体验）",
              secondaryTestTag = "load_demo_call_button",
              onSecondaryClick = onEnableDemoMode,
            )
          }

          uiState.callLogRecords.isEmpty() -> {
            EmptyOrBlockedGuideCard(
              icon = Icons.Rounded.History,
              title = "暂无通话记录",
              description =
                uiState.callLogLoadError
                  ?: "当前设备（或模拟器）系统通话记录为空。如需测试列表展示与删除交互，可加载本地演示数据。",
              primaryButtonLabel = "重新扫描记录",
              primaryTestTag = "rescan_call_button",
              onPrimaryClick = onRefresh,
              secondaryButtonLabel = "加载演示数据（仅预览体验）",
              secondaryTestTag = "load_demo_call_button",
              onSecondaryClick = onEnableDemoMode,
            )
          }

          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize().testTag("call_log_list"),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(items = uiState.callLogRecords, key = { it.id }) { record ->
                CallLogRecordItem(record = record, onDeleteClick = { onDeleteSingle(record) })
              }
            }
          }
        }
      }

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Button(
          onClick = onBatchDelete,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = MaterialTheme.colorScheme.error,
              contentColor = MaterialTheme.colorScheme.onError,
            ),
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp)
              .height(50.dp)
              .testTag("batch_delete_call_log_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteSweep,
            contentDescription = "一键清空全部通话记录",
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (uiState.callLogCount > 0) "一键清空全部（${uiState.callLogCount} 条）"
              else "一键清空全部",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun CallLogRecordItem(record: CallLogRecord, onDeleteClick: () -> Unit) {
  val (icon, tint) = callTypeIconAndColor(record.type)

  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("call_item_${record.id}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier.size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = RecordFormatters.formatCallType(record.type),
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = record.displayTitle,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = tint.copy(alpha = 0.14f),
          ) {
            Text(
              text = RecordFormatters.formatCallType(record.type),
              style = MaterialTheme.typography.labelSmall,
              color = tint,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
          Text(
            text = "时长 ${RecordFormatters.formatDuration(record.durationSeconds)}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        Text(
          text = RecordFormatters.formatTimestamp(record.dateMillis),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline,
        )
      }

      IconButton(
        onClick = onDeleteClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_call_${record.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Delete,
          contentDescription = "删除此条通话记录",
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

@Composable
private fun callTypeIconAndColor(type: Int): Pair<ImageVector, Color> =
  when (type) {
    CallLog.Calls.INCOMING_TYPE -> Icons.AutoMirrored.Rounded.CallReceived to SuccessGreen
    CallLog.Calls.OUTGOING_TYPE -> Icons.AutoMirrored.Rounded.CallMade to MaterialTheme.colorScheme.primary
    CallLog.Calls.MISSED_TYPE -> Icons.AutoMirrored.Rounded.CallMissed to MaterialTheme.colorScheme.error
    CallLog.Calls.REJECTED_TYPE,
    CallLog.Calls.BLOCKED_TYPE -> Icons.Rounded.Block to MaterialTheme.colorScheme.error
    else -> Icons.Rounded.Call to MaterialTheme.colorScheme.secondary
  }
