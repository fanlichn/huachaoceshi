package com.example

import android.Manifest
import android.app.Activity
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.provider.Telephony
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AppTab
import com.example.ui.MainUiState
import com.example.ui.MainViewModel
import com.example.ui.components.BatchDeleteConfirmDialog
import com.example.ui.components.BatchDeleteProgressDialog
import com.example.ui.components.SingleCallLogDeleteDialog
import com.example.ui.components.SingleSmsDeleteDialog
import com.example.ui.screens.CallLogListScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SmsListScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent { MyApplicationTheme { RecordCleanerApp() } }
  }
}

@Composable
fun RecordCleanerApp(viewModel: MainViewModel = viewModel()) {
  val context = LocalContext.current
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  // 从系统设置页或默认应用弹窗返回 App 时，自动刷新权限状态与统计数据
  LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissionsAndData() }

  // 统一 Toast 提示监听
  LaunchedEffect(viewModel) {
    viewModel.toastEvents.collect { message ->
      Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
  }

  // 返回键：处于二级标签页时返回首页
  BackHandler(enabled = uiState.selectedTab != AppTab.HOME) { viewModel.selectTab(AppTab.HOME) }

  // 短信权限申请 Launcher
  val smsPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      viewModel.refreshPermissionsAndData()
      if (granted) {
        viewModel.emitToast("短信读取权限已开启")
      } else {
        viewModel.emitToast("请在系统「应用权限」页面手动开启短信权限")
        openAppDetailsSettings(context)
      }
    }

  // 通话记录权限申请 Launcher
  val callLogPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
      viewModel.refreshPermissionsAndData()
      val readGranted = result[Manifest.permission.READ_CALL_LOG] == true
      val writeGranted = result[Manifest.permission.WRITE_CALL_LOG] == true
      if (readGranted && writeGranted) {
        viewModel.emitToast("通话记录读写权限已开启")
      } else {
        viewModel.emitToast("请在系统「应用权限」页面手动开启通话记录权限")
        openAppDetailsSettings(context)
      }
    }

  // 默认短信应用切换 Launcher：监听系统返回结果，若未弹出或被系统取消则自动引导至系统「默认应用」设置
  val defaultSmsRoleLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      viewModel.refreshPermissionsAndData()
      val isNowDefault = isDefaultSmsApp(context)
      when {
        isNowDefault -> {
          viewModel.emitToast("已设为默认短信应用，删完短信后可随时恢复默认")
        }
        result.resultCode != Activity.RESULT_OK -> {
          viewModel.emitToast("未弹出或已取消授权，已为您打开系统「默认应用」设置，请手动选择「短信通话清理」")
          openDefaultAppsSettings(context)
        }
        else -> {
          viewModel.emitToast("尚未切换成功，请在系统「默认应用」中手动选择本应用")
          openDefaultAppsSettings(context)
        }
      }
    }

  val onToggleSmsPermission = {
    if (uiState.permissions.hasReadSms) {
      viewModel.emitToast("如需关闭短信权限，请在系统「权限管理」中取消授权")
      openAppDetailsSettings(context)
    } else {
      smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
    }
  }

  val onToggleCallLogPermission = {
    if (uiState.permissions.hasCallLogPermissions) {
      viewModel.emitToast("如需关闭通话记录权限，请在系统「权限管理」中取消授权")
      openAppDetailsSettings(context)
    } else {
      callLogPermissionLauncher.launch(
        arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG)
      )
    }
  }

  val onToggleDefaultSmsRole = {
    if (uiState.permissions.isDefaultSmsApp) {
      viewModel.emitToast("请在系统「默认应用」中选择原短信应用即可恢复默认")
      openDefaultAppsSettings(context)
    } else {
      requestDefaultSmsRole(
        context = context,
        launchIntent = { intent -> defaultSmsRoleLauncher.launch(intent) },
        onFallback = { msg -> viewModel.emitToast(msg) },
      )
    }
  }

  val onOpenDefaultAppsSettings = {
    viewModel.emitToast("请在「默认信息/短信应用」中选择「短信通话清理」，删完后可随时改回")
    openDefaultAppsSettings(context)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    if (useNavigationRail) {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
      ) { innerPadding ->
        Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          NavigationRail(modifier = Modifier.fillMaxHeight()) {
            navDestinations().forEach { item ->
              val selected = uiState.selectedTab == item.tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  NavTabIcon(
                    tab = item.tab,
                    selected = selected,
                    selectedIcon = item.selectedIcon,
                    unselectedIcon = item.unselectedIcon,
                    uiState = uiState,
                  )
                },
                label = { Text(item.tab.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            MainTabContent(
              uiState = uiState,
              viewModel = viewModel,
              onToggleSmsPermission = onToggleSmsPermission,
              onToggleCallLogPermission = onToggleCallLogPermission,
              onToggleDefaultSmsRole = onToggleDefaultSmsRole,
              onOpenDefaultAppsSettings = onOpenDefaultAppsSettings,
              onOpenAppSettings = {
                viewModel.emitToast("请在「权限」中按需开启或关闭授权")
                openAppDetailsSettings(context)
              },
            )
          }
        }
      }
    } else {
      Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
          NavigationBar {
            navDestinations().forEach { item ->
              val selected = uiState.selectedTab == item.tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(item.tab) },
                icon = {
                  NavTabIcon(
                    tab = item.tab,
                    selected = selected,
                    selectedIcon = item.selectedIcon,
                    unselectedIcon = item.unselectedIcon,
                    uiState = uiState,
                  )
                },
                label = { Text(item.tab.label) },
                modifier = Modifier.testTag(item.testTag),
              )
            }
          }
        },
      ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
          MainTabContent(
            uiState = uiState,
            viewModel = viewModel,
            onToggleSmsPermission = onToggleSmsPermission,
            onToggleCallLogPermission = onToggleCallLogPermission,
            onToggleDefaultSmsRole = onToggleDefaultSmsRole,
            onOpenDefaultAppsSettings = onOpenDefaultAppsSettings,
            onOpenAppSettings = {
              viewModel.emitToast("请在「权限」中按需开启或关闭授权")
              openAppDetailsSettings(context)
            },
          )
        }
      }
    }
  }

  // 确认与进度弹窗
  uiState.pendingSingleDeleteSms?.let { target ->
    SingleSmsDeleteDialog(
      record = target,
      onConfirm = { viewModel.confirmSingleDeleteSms() },
      onDismiss = { viewModel.dismissSingleDeleteSms() },
    )
  }

  uiState.pendingSingleDeleteCall?.let { target ->
    SingleCallLogDeleteDialog(
      record = target,
      onConfirm = { viewModel.confirmSingleDeleteCallLog() },
      onDismiss = { viewModel.dismissSingleDeleteCallLog() },
    )
  }

  if (uiState.showBatchDeleteSmsDialog) {
    BatchDeleteConfirmDialog(
      categoryLabel = "短信记录",
      count = uiState.smsCount,
      isDemoMode = uiState.isSmsDemoMode,
      onConfirm = { viewModel.confirmBatchDeleteSms() },
      onDismiss = { viewModel.dismissBatchDeleteSms() },
    )
  }

  if (uiState.showBatchDeleteCallDialog) {
    BatchDeleteConfirmDialog(
      categoryLabel = "通话记录",
      count = uiState.callLogCount,
      isDemoMode = uiState.isCallLogDemoMode,
      onConfirm = { viewModel.confirmBatchDeleteCallLogs() },
      onDismiss = { viewModel.dismissBatchDeleteCallLogs() },
    )
  }

  BatchDeleteProgressDialog(progress = uiState.batchProgress)
}

@Composable
private fun MainTabContent(
  uiState: MainUiState,
  viewModel: MainViewModel,
  onToggleSmsPermission: () -> Unit,
  onToggleCallLogPermission: () -> Unit,
  onToggleDefaultSmsRole: () -> Unit,
  onOpenDefaultAppsSettings: () -> Unit,
  onOpenAppSettings: () -> Unit,
) {
  when (uiState.selectedTab) {
    AppTab.HOME ->
      HomeScreen(
        uiState = uiState,
        onToggleSmsPermission = onToggleSmsPermission,
        onToggleCallLogPermission = onToggleCallLogPermission,
        onToggleDefaultSmsRole = onToggleDefaultSmsRole,
        onOpenDefaultAppsSettings = onOpenDefaultAppsSettings,
        onOpenAppSettings = onOpenAppSettings,
        onNavigateToSms = { viewModel.selectTab(AppTab.SMS) },
        onNavigateToCallLog = { viewModel.selectTab(AppTab.CALL_LOG) },
      )

    AppTab.SMS ->
      SmsListScreen(
        uiState = uiState,
        onRefresh = { viewModel.refreshPermissionsAndData() },
        onDeleteSingle = { record -> viewModel.requestSingleDeleteSms(record) },
        onBatchDelete = { viewModel.requestBatchDeleteSms() },
        onGoHome = { viewModel.selectTab(AppTab.HOME) },
        onEnableDemoMode = { viewModel.enableSmsDemoMode() },
        onClearDemoMode = { viewModel.clearSmsDemoMode() },
      )

    AppTab.CALL_LOG ->
      CallLogListScreen(
        uiState = uiState,
        onRefresh = { viewModel.refreshPermissionsAndData() },
        onDeleteSingle = { record -> viewModel.requestSingleDeleteCallLog(record) },
        onBatchDelete = { viewModel.requestBatchDeleteCallLogs() },
        onGoHome = { viewModel.selectTab(AppTab.HOME) },
        onEnableDemoMode = { viewModel.enableCallLogDemoMode() },
        onClearDemoMode = { viewModel.clearCallLogDemoMode() },
      )
  }
}

private data class NavDestination(
  val tab: AppTab,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private fun navDestinations(): List<NavDestination> =
  listOf(
    NavDestination(AppTab.HOME, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home_tab"),
    NavDestination(AppTab.SMS, Icons.Rounded.Sms, Icons.Outlined.Sms, "nav_sms_tab"),
    NavDestination(AppTab.CALL_LOG, Icons.Rounded.Call, Icons.Outlined.Call, "nav_call_log_tab"),
  )

@Composable
private fun NavTabIcon(
  tab: AppTab,
  selected: Boolean,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  uiState: MainUiState,
) {
  val count =
    when (tab) {
      AppTab.HOME -> 0
      AppTab.SMS -> uiState.smsCount
      AppTab.CALL_LOG -> uiState.callLogCount
    }

  val icon = if (selected) selectedIcon else unselectedIcon
  if (count > 0) {
    BadgedBox(badge = { Badge { Text(if (count > 99) "99+" else count.toString()) } }) {
      Icon(imageVector = icon, contentDescription = tab.label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = tab.label)
  }
}

private fun isDefaultSmsApp(context: Context): Boolean =
  try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      roleManager?.isRoleHeld(RoleManager.ROLE_SMS) == true
    } else {
      Telephony.Sms.getDefaultSmsPackage(context) == context.packageName
    }
  } catch (_: Throwable) {
    false
  }

private fun openAppDetailsSettings(context: Context) {
  try {
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  } catch (_: Exception) {
    Toast.makeText(context, "无法自动打开系统设置，请前往设置-应用管理中授权", Toast.LENGTH_LONG)
      .show()
  }
}

private fun openDefaultAppsSettings(context: Context) {
  try {
    val intent =
      Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  } catch (_: Exception) {
    try {
      val settingsIntent =
        Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      context.startActivity(settingsIntent)
    } catch (_: Exception) {
      openAppDetailsSettings(context)
    }
  }
}

private fun requestDefaultSmsRole(
  context: Context,
  launchIntent: (Intent) -> Unit,
  onFallback: (String) -> Unit,
) {
  try {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val roleManager = context.getSystemService(RoleManager::class.java)
      if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_SMS)) {
        launchIntent(roleManager.createRequestRoleIntent(RoleManager.ROLE_SMS))
        return
      }
    }
    val intent =
      Intent(Telephony.Sms.Intents.ACTION_CHANGE_DEFAULT).apply {
        putExtra(Telephony.Sms.Intents.EXTRA_PACKAGE_NAME, context.packageName)
      }
    launchIntent(intent)
  } catch (_: Exception) {
    onFallback("无法唤起默认短信弹窗，已为您跳转系统「默认应用」设置")
    openDefaultAppsSettings(context)
  }
}
