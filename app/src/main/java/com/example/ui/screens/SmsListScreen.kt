package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.RecordFormatters
import com.example.data.SmsRecord
import com.example.ui.MainUiState
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun SmsListScreen(
  uiState: MainUiState,
  onRefresh: () -> Unit,
  onDeleteSingle: (SmsRecord) -> Unit,
  onBatchDelete: () -> Unit,
  onGoHome: () -> Unit,
  onEnableDemoMode: () -> Unit,
  onClearDemoMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val perms = uiState.permissions

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
      // 顶部状态栏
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
                text = "短信管理列表",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text =
                  when {
                    uiState.isSmsDemoMode -> "演示模式：${uiState.smsCount} 条测试短信"
                    perms.hasReadSms -> "共读取到 ${uiState.smsCount} 条手机短信"
                    else -> "尚未开启短信读取权限"
                  },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = onRefresh,
              modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_sms_button"),
            ) {
              Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "刷新短信列表")
            }
          }

          if (perms.hasReadSms && !perms.isDefaultSmsApp && !uiState.isSmsDemoMode) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = WarningAmberContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.WarningAmber,
                  contentDescription = "未设为默认短信应用",
                  tint = WarningAmber,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "未设为默认短信应用，暂无法删除短信",
                  style = MaterialTheme.typography.bodySmall,
                  color = WarningAmber,
                  modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onGoHome) {
                  Text("去开启", color = WarningAmber, fontWeight = FontWeight.Bold)
                }
              }
            }
          }

          if (uiState.isSmsDemoMode) {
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
                  text = "当前为本地演示预览数据（不影响系统短信库）",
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

      // 列表主体
      Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        when {
          uiState.isLoadingSms -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator()
                Text("正在读取手机短信...", style = MaterialTheme.typography.bodyMedium)
              }
            }
          }

          !perms.hasReadSms && !uiState.isSmsDemoMode -> {
            EmptyOrBlockedGuideCard(
              icon = Icons.Rounded.Lock,
              title = "未获得短信读取权限",
              description = "请先返回首页开启「短信读取权限」开关，系统授权后将自动展示手机中的短信内容。",
              primaryButtonLabel = "返回首页去授权",
              primaryTestTag = "go_home_for_sms_perm",
              onPrimaryClick = onGoHome,
              secondaryButtonLabel = "加载演示数据（仅预览体验）",
              secondaryTestTag = "load_demo_sms_button",
              onSecondaryClick = onEnableDemoMode,
            )
          }

          uiState.smsRecords.isEmpty() -> {
            EmptyOrBlockedGuideCard(
              icon = Icons.Rounded.Inbox,
              title = "暂无短信记录",
              description =
                uiState.smsLoadError
                  ?: "当前设备（或模拟器）系统短信库为空。如需测试列表展示与删除弹窗交互，可加载本地演示数据。",
              primaryButtonLabel = "重新扫描短信",
              primaryTestTag = "rescan_sms_button",
              onPrimaryClick = onRefresh,
              secondaryButtonLabel = "加载演示数据（仅预览体验）",
              secondaryTestTag = "load_demo_sms_button",
              onSecondaryClick = onEnableDemoMode,
            )
          }

          else -> {
            LazyColumn(
              modifier = Modifier.fillMaxSize().testTag("sms_list"),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(items = uiState.smsRecords, key = { it.id }) { record ->
                SmsRecordItem(record = record, onDeleteClick = { onDeleteSingle(record) })
              }
            }
          }
        }
      }

      // 底部醒目红色「一键清空全部」按钮区域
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
              .testTag("batch_delete_sms_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteSweep,
            contentDescription = "一键清空全部短信",
            modifier = Modifier.size(20.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text =
              if (uiState.smsCount > 0) "一键清空全部（${uiState.smsCount} 条）"
              else "一键清空全部",
            style = MaterialTheme.typography.titleMedium,
          )
        }
      }
    }
  }
}

@Composable
private fun SmsRecordItem(record: SmsRecord, onDeleteClick: () -> Unit) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    modifier = Modifier.fillMaxWidth().testTag("sms_item_${record.id}"),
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
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Sms,
          contentDescription = "短信图标",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = record.address,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text = RecordFormatters.formatSmsType(record.type),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }

        Text(
          text = record.body,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Text(
          text = RecordFormatters.formatTimestamp(record.dateMillis),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.outline,
        )
      }

      IconButton(
        onClick = onDeleteClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_sms_${record.id}"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Delete,
          contentDescription = "删除此条短信",
          tint = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

@Composable
internal fun EmptyOrBlockedGuideCard(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  title: String,
  description: String,
  primaryButtonLabel: String,
  primaryTestTag: String,
  onPrimaryClick: () -> Unit,
  secondaryButtonLabel: String,
  secondaryTestTag: String,
  onSecondaryClick: () -> Unit,
) {
  Box(
    modifier = Modifier.fillMaxSize().padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      shape = MaterialTheme.shapes.large,
      colors =
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier =
            Modifier.size(56.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp),
          )
        }

        Text(text = title, style = MaterialTheme.typography.titleLarge)
        Text(
          text = description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
          onClick = onPrimaryClick,
          modifier = Modifier.fillMaxWidth().testTag(primaryTestTag),
        ) {
          Text(primaryButtonLabel)
        }

        OutlinedButton(
          onClick = onSecondaryClick,
          modifier = Modifier.fillMaxWidth().testTag(secondaryTestTag),
        ) {
          Text(secondaryButtonLabel)
        }
      }
    }
  }
}
