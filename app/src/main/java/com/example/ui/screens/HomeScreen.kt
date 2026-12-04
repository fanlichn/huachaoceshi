package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.MainUiState
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun HomeScreen(
  uiState: MainUiState,
  onToggleSmsPermission: () -> Unit,
  onToggleCallLogPermission: () -> Unit,
  onToggleDefaultSmsRole: () -> Unit,
  onOpenDefaultAppsSettings: () -> Unit,
  onOpenAppSettings: () -> Unit,
  onNavigateToSms: () -> Unit,
  onNavigateToCallLog: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val perms = uiState.permissions
  val allReady = perms.hasReadSms && perms.hasCallLogPermissions && perms.isDefaultSmsApp

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 680.dp),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        HeroOverviewBanner(
          allReady = allReady,
          smsGranted = perms.hasReadSms,
          callGranted = perms.hasCallLogPermissions,
          defaultSmsGranted = perms.isDefaultSmsApp,
        )
      }

      item {
        Text(
          text = "权限管理开关",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      item {
        ElevatedCard(
          shape = MaterialTheme.shapes.large,
          colors =
            CardDefaults.elevatedCardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            PermissionSwitchRow(
              icon = Icons.Rounded.Sms,
              title = "短信读取权限",
              subtitle = "对应 READ_SMS，用于读取手机短信数量与列表内容",
              checked = perms.hasReadSms,
              statusLabel = if (perms.hasReadSms) "已授权" else "未授权",
              testTag = "sms_permission_switch",
              onToggle = onToggleSmsPermission,
            )

            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            PermissionSwitchRow(
              icon = Icons.Rounded.Call,
              title = "通话记录读写权限",
              subtitle = "对应 READ_CALL_LOG 与 WRITE_CALL_LOG，用于读取与删除通话记录",
              checked = perms.hasCallLogPermissions,
              statusLabel = if (perms.hasCallLogPermissions) "已授权" else "未授权",
              testTag = "call_log_permission_switch",
              onToggle = onToggleCallLogPermission,
            )

            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            )

            PermissionSwitchRow(
              icon = Icons.Rounded.VerifiedUser,
              title = "设为默认短信应用（用于开启删除短信能力）",
              subtitle = "安卓系统规定仅默认短信应用可删短信，删完后可随时恢复默认",
              checked = perms.isDefaultSmsApp,
              statusLabel = if (perms.isDefaultSmsApp) "当前默认" else "未设为默认",
              testTag = "default_sms_switch",
              onToggle = onToggleDefaultSmsRole,
            )

            Surface(
              onClick = onOpenDefaultAppsSettings,
              color = MaterialTheme.colorScheme.surfaceContainer,
              shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("open_default_apps_settings_button"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "如果弹窗未出现，点此前往系统「默认应用」手动切换",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.primary,
                  fontWeight = FontWeight.Medium,
                  modifier = Modifier.weight(1f),
                )
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = "前往系统默认应用设置",
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }

      item {
        OutlinedButton(
          onClick = onOpenAppSettings,
          modifier = Modifier.fillMaxWidth().testTag("open_app_settings_button"),
          shape = MaterialTheme.shapes.medium,
        ) {
          Icon(
            imageVector = Icons.Rounded.Settings,
            contentDescription = "打开应用权限设置",
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text("打开系统「应用权限设置」页面")
        }
      }

      item {
        Text(
          text = "数据统计概览",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
          modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp),
        )
      }

      item {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val isWide = maxWidth >= 460.dp
          if (isWide) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              StatSummaryCard(
                title = "短信总数",
                count = uiState.smsCount,
                hasPermission = perms.hasReadSms,
                isDemoMode = uiState.isSmsDemoMode,
                isLoading = uiState.isLoadingSms,
                icon = Icons.Rounded.Sms,
                accentColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                actionHint = "查看与清理短信",
                testTag = "sms_stats_card",
                onClick = onNavigateToSms,
                modifier = Modifier.weight(1f),
              )
              StatSummaryCard(
                title = "通话记录",
                count = uiState.callLogCount,
                hasPermission = perms.hasCallLogPermissions,
                isDemoMode = uiState.isCallLogDemoMode,
                isLoading = uiState.isLoadingCallLogs,
                icon = Icons.Rounded.Call,
                accentColor = MaterialTheme.colorScheme.secondary,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                actionHint = "查看与清理通话记录",
                testTag = "call_log_stats_card",
                onClick = onNavigateToCallLog,
                modifier = Modifier.weight(1f),
              )
            }
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              StatSummaryCard(
                title = "短信总数",
                count = uiState.smsCount,
                hasPermission = perms.hasReadSms,
                isDemoMode = uiState.isSmsDemoMode,
                isLoading = uiState.isLoadingSms,
                icon = Icons.Rounded.Sms,
                accentColor = MaterialTheme.colorScheme.primary,
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                actionHint = "查看与清理短信",
                testTag = "sms_stats_card",
                onClick = onNavigateToSms,
                modifier = Modifier.fillMaxWidth(),
              )
              StatSummaryCard(
                title = "通话记录",
                count = uiState.callLogCount,
                hasPermission = perms.hasCallLogPermissions,
                isDemoMode = uiState.isCallLogDemoMode,
                isLoading = uiState.isLoadingCallLogs,
                icon = Icons.Rounded.Call,
                accentColor = MaterialTheme.colorScheme.secondary,
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                actionHint = "查看与清理通话记录",
                testTag = "call_log_stats_card",
                onClick = onNavigateToCallLog,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }
        }
      }

      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceContainer,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Rounded.Info,
              contentDescription = "使用提示",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text =
                "自动刷新机制：从系统权限页或默认应用弹窗返回本应用时，将自动重新检测权限状态并刷新短信与通话记录数量。短信清理完成后，可在上方开关或系统默认应用中随时恢复原默认短信应用。",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun HeroOverviewBanner(
  allReady: Boolean,
  smsGranted: Boolean,
  callGranted: Boolean,
  defaultSmsGranted: Boolean,
) {
  val gradient =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primary,
          MaterialTheme.colorScheme.secondary,
        )
    )

  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.extraLarge)
        .background(gradient)
        .padding(20.dp)
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "短信通话清理助手",
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "本地安全读取与批量管理手机记录",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.88f),
          )
        }
        Box(
          modifier =
            Modifier.size(46.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.18f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (allReady) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
            contentDescription = "权限总体状态",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
          )
        }
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BannerStatusChip(label = "短信读取", ready = smsGranted)
        BannerStatusChip(label = "通话权限", ready = callGranted)
        BannerStatusChip(label = "默认短信", ready = defaultSmsGranted)
      }
    }
  }
}

@Composable
private fun BannerStatusChip(label: String, ready: Boolean) {
  Surface(
    shape = RoundedCornerShape(50),
    color = if (ready) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.22f),
  ) {
    Text(
      text = if (ready) "✓ $label" else "○ $label",
      style = MaterialTheme.typography.labelMedium,
      color = Color.White,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
    )
  }
}

@Composable
private fun PermissionSwitchRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  checked: Boolean,
  statusLabel: String,
  testTag: String,
  onToggle: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clickable(onClick = onToggle)
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier.size(42.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(
            if (checked) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint =
          if (checked) MaterialTheme.colorScheme.primary
          else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          modifier = Modifier.weight(1f, fill = false),
        )
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = if (checked) SuccessGreenContainer else WarningAmberContainer,
        ) {
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = if (checked) SuccessGreen else WarningAmber,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    Switch(
      checked = checked,
      onCheckedChange = { onToggle() },
      modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
    )
  }
}

@Composable
private fun StatSummaryCard(
  title: String,
  count: Int,
  hasPermission: Boolean,
  isDemoMode: Boolean,
  isLoading: Boolean,
  icon: ImageVector,
  accentColor: Color,
  containerColor: Color,
  actionHint: String,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = containerColor),
    modifier = modifier.testTag(testTag),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(22.dp),
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = actionHint,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      val countDisplay =
        when {
          isLoading -> "读取中..."
          hasPermission || isDemoMode -> "${title}：$count 条"
          else -> "${title}：未授权"
        }

      Text(
        text = countDisplay,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = accentColor,
      )

      Text(
        text =
          when {
            isDemoMode -> "当前显示演示数据 · 点击进入管理"
            hasPermission -> "点击进入${actionHint}"
            else -> "请先开启上方权限开关，或点击查看引导"
          },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
