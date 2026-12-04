package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.BatchDeleteProgress
import com.example.data.CallLogRecord
import com.example.data.RecordFormatters
import com.example.data.SmsRecord

@Composable
fun SingleSmsDeleteDialog(
  record: SmsRecord,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("confirm_single_delete_sms_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Rounded.DeleteForever,
        contentDescription = "删除短信确认",
        tint = MaterialTheme.colorScheme.error,
      )
    },
    title = { Text("确认删除短信") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text =
            if (record.isDemo) "确定要移除这条演示短信吗？"
            else "确定要从手机中永久删除来自「${record.address}」的这条短信吗？删除后无法恢复。",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text = "时间：${RecordFormatters.formatTimestamp(record.dateMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        modifier = Modifier.testTag("confirm_single_sms_delete_btn"),
      ) {
        Text("确认删除")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_single_sms_delete_btn"),
      ) {
        Text("取消")
      }
    },
  )
}

@Composable
fun SingleCallLogDeleteDialog(
  record: CallLogRecord,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("confirm_single_delete_call_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Rounded.DeleteForever,
        contentDescription = "删除通话记录确认",
        tint = MaterialTheme.colorScheme.error,
      )
    },
    title = { Text("确认删除通话记录") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text =
            if (record.isDemo) "确定要移除这条演示通话记录吗？"
            else "确定要从手机中永久删除与「${record.displayTitle}」的这条通话记录吗？删除后无法恢复。",
          style = MaterialTheme.typography.bodyMedium,
        )
        Text(
          text =
            "${RecordFormatters.formatCallType(record.type)} · ${RecordFormatters.formatDuration(record.durationSeconds)} · ${RecordFormatters.formatTimestamp(record.dateMillis)}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        modifier = Modifier.testTag("confirm_single_call_delete_btn"),
      ) {
        Text("确认删除")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_single_call_delete_btn"),
      ) {
        Text("取消")
      }
    },
  )
}

@Composable
fun BatchDeleteConfirmDialog(
  categoryLabel: String,
  count: Int,
  isDemoMode: Boolean,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    modifier = Modifier.testTag("confirm_batch_delete_dialog"),
    icon = {
      Icon(
        imageVector = Icons.Rounded.WarningAmber,
        contentDescription = "高风险清理警告",
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(34.dp),
      )
    },
    title = {
      Text(
        text = "高风险操作警告",
        color = MaterialTheme.colorScheme.error,
        fontWeight = FontWeight.Bold,
      )
    },
    text = {
      Text(
        text =
          if (isDemoMode) {
            "确定要清空当前全部 $count 条演示${categoryLabel}吗？"
          } else {
            "确定要永久删除手机上所有 $count 条${categoryLabel}吗？此操作不可恢复！"
          },
        style = MaterialTheme.typography.bodyLarge,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        modifier = Modifier.testTag("confirm_batch_delete_btn"),
      ) {
        Text("确定永久清空")
      }
    },
    dismissButton = {
      OutlinedButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("cancel_batch_delete_btn"),
      ) {
        Text("我再想想")
      }
    },
  )
}

@Composable
fun BatchDeleteProgressDialog(progress: BatchDeleteProgress) {
  if (!progress.isDeleting) return

  Dialog(
    onDismissRequest = {},
    properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
  ) {
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      modifier = Modifier.fillMaxWidth().testTag("batch_delete_progress_dialog"),
    ) {
      Column(
        modifier = Modifier.padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "正在批量清理${progress.categoryLabel}...",
          style = MaterialTheme.typography.titleMedium,
        )
        LinearProgressIndicator(
          progress = { progress.fraction },
          modifier = Modifier.fillMaxWidth(),
          color = MaterialTheme.colorScheme.error,
        )
        Text(
          text = "进度：${progress.deletedCount} / ${progress.totalCount} 条",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
