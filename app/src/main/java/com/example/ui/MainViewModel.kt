package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BatchDeleteProgress
import com.example.data.CallLogRecord
import com.example.data.DemoPreviewData
import com.example.data.PermissionStatus
import com.example.data.RecordRepository
import com.example.data.SmsRecord
import com.example.data.SystemRecordRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
  HOME("首页"),
  SMS("短信管理"),
  CALL_LOG("通话记录"),
}

data class MainUiState(
  val selectedTab: AppTab = AppTab.HOME,
  val permissions: PermissionStatus = PermissionStatus(),
  val smsRecords: List<SmsRecord> = emptyList(),
  val callLogRecords: List<CallLogRecord> = emptyList(),
  val isLoadingSms: Boolean = false,
  val isLoadingCallLogs: Boolean = false,
  val isSmsDemoMode: Boolean = false,
  val isCallLogDemoMode: Boolean = false,
  val batchProgress: BatchDeleteProgress = BatchDeleteProgress(),
  val pendingSingleDeleteSms: SmsRecord? = null,
  val pendingSingleDeleteCall: CallLogRecord? = null,
  val showBatchDeleteSmsDialog: Boolean = false,
  val showBatchDeleteCallDialog: Boolean = false,
  val smsLoadError: String? = null,
  val callLogLoadError: String? = null,
) {
  val smsCount: Int
    get() = smsRecords.size

  val callLogCount: Int
    get() = callLogRecords.size
}

class MainViewModel(
  application: Application,
  private val repository: RecordRepository,
) : AndroidViewModel(application) {

  constructor(application: Application) : this(application, SystemRecordRepository(application))

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  init {
    refreshPermissionsAndData()
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(selectedTab = tab) }
  }

  fun refreshPermissionsAndData() {
    val perms = repository.checkPermissions()
    _uiState.update { it.copy(permissions = perms) }

    if (perms.hasReadSms) {
      loadSms()
    } else {
      _uiState.update {
        it.copy(
          smsRecords = if (it.isSmsDemoMode) it.smsRecords else emptyList(),
          isLoadingSms = false,
          smsLoadError = null,
        )
      }
    }

    if (perms.hasCallLogPermissions) {
      loadCallLogs()
    } else {
      _uiState.update {
        it.copy(
          callLogRecords = if (it.isCallLogDemoMode) it.callLogRecords else emptyList(),
          isLoadingCallLogs = false,
          callLogLoadError = null,
        )
      }
    }
  }

  private fun loadSms() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingSms = true, smsLoadError = null) }
      repository
        .loadSmsRecords()
        .onSuccess { records ->
          _uiState.update { current ->
            val useDemo = records.isEmpty() && current.isSmsDemoMode
            current.copy(
              smsRecords = if (useDemo) current.smsRecords else records,
              isSmsDemoMode = useDemo,
              isLoadingSms = false,
              smsLoadError = null,
            )
          }
        }
        .onFailure { error ->
          _uiState.update { current ->
            current.copy(
              smsRecords = if (current.isSmsDemoMode) current.smsRecords else emptyList(),
              isLoadingSms = false,
              smsLoadError = error.message ?: "读取短信失败",
            )
          }
        }
    }
  }

  private fun loadCallLogs() {
    viewModelScope.launch {
      _uiState.update { it.copy(isLoadingCallLogs = true, callLogLoadError = null) }
      repository
        .loadCallLogRecords()
        .onSuccess { records ->
          _uiState.update { current ->
            val useDemo = records.isEmpty() && current.isCallLogDemoMode
            current.copy(
              callLogRecords = if (useDemo) current.callLogRecords else records,
              isCallLogDemoMode = useDemo,
              isLoadingCallLogs = false,
              callLogLoadError = null,
            )
          }
        }
        .onFailure { error ->
          _uiState.update { current ->
            current.copy(
              callLogRecords = if (current.isCallLogDemoMode) current.callLogRecords else emptyList(),
              isLoadingCallLogs = false,
              callLogLoadError = error.message ?: "读取通话记录失败",
            )
          }
        }
    }
  }

  fun enableSmsDemoMode() {
    _uiState.update {
      it.copy(smsRecords = DemoPreviewData.sampleSmsRecords(), isSmsDemoMode = true)
    }
    emitToast("已加载测试演示短信数据（仅界面预览，不影响系统短信库）")
  }

  fun clearSmsDemoMode() {
    _uiState.update { it.copy(smsRecords = emptyList(), isSmsDemoMode = false) }
    refreshPermissionsAndData()
  }

  fun enableCallLogDemoMode() {
    _uiState.update {
      it.copy(callLogRecords = DemoPreviewData.sampleCallLogRecords(), isCallLogDemoMode = true)
    }
    emitToast("已加载测试演示通话记录（仅界面预览，不影响系统通话库）")
  }

  fun clearCallLogDemoMode() {
    _uiState.update { it.copy(callLogRecords = emptyList(), isCallLogDemoMode = false) }
    refreshPermissionsAndData()
  }

  fun requestSingleDeleteSms(record: SmsRecord) {
    if (record.isDemo) {
      _uiState.update { it.copy(pendingSingleDeleteSms = record) }
      return
    }
    val perms = repository.checkPermissions()
    _uiState.update { it.copy(permissions = perms) }
    if (!perms.hasReadSms) {
      emitToast("请先返回首页开启「短信读取权限」开关")
      return
    }
    if (!perms.isDefaultSmsApp) {
      emitToast("系统限制：请先在首页开启「设为默认短信应用」开关后再删除短信")
      return
    }
    _uiState.update { it.copy(pendingSingleDeleteSms = record) }
  }

  fun dismissSingleDeleteSms() {
    _uiState.update { it.copy(pendingSingleDeleteSms = null) }
  }

  fun confirmSingleDeleteSms() {
    val target = _uiState.value.pendingSingleDeleteSms ?: return
    _uiState.update { it.copy(pendingSingleDeleteSms = null) }

    if (target.isDemo) {
      _uiState.update { state ->
        val remaining = state.smsRecords.filterNot { it.id == target.id }
        state.copy(smsRecords = remaining, isSmsDemoMode = remaining.isNotEmpty())
      }
      emitToast("已删除演示短信记录")
      return
    }

    val perms = repository.checkPermissions()
    if (!perms.hasReadSms || !perms.isDefaultSmsApp) {
      _uiState.update { it.copy(permissions = perms) }
      emitToast("权限不足或未设为默认短信应用，请先在首页开启对应开关")
      return
    }

    viewModelScope.launch {
      repository
        .deleteSmsById(target.id)
        .onSuccess { deleted ->
          if (deleted > 0) {
            emitToast("已成功删除该条短信")
          } else {
            emitToast("未能删除短信，请确认已设为默认短信应用")
          }
          loadSms()
        }
        .onFailure { err ->
          emitToast("删除短信失败：${err.message ?: "请检查默认短信应用权限"}")
        }
    }
  }

  fun requestBatchDeleteSms() {
    val state = _uiState.value
    if (state.smsRecords.isEmpty()) {
      emitToast("当前没有可清空的短信记录")
      return
    }
    if (state.isSmsDemoMode) {
      _uiState.update { it.copy(showBatchDeleteSmsDialog = true) }
      return
    }
    val perms = repository.checkPermissions()
    _uiState.update { it.copy(permissions = perms) }
    if (!perms.hasReadSms) {
      emitToast("请先返回首页开启「短信读取权限」开关")
      return
    }
    if (!perms.isDefaultSmsApp) {
      emitToast("系统限制：请先在首页开启「设为默认短信应用」开关后再批量删除短信")
      return
    }
    _uiState.update { it.copy(showBatchDeleteSmsDialog = true) }
  }

  fun dismissBatchDeleteSms() {
    _uiState.update { it.copy(showBatchDeleteSmsDialog = false) }
  }

  fun confirmBatchDeleteSms() {
    val state = _uiState.value
    _uiState.update { it.copy(showBatchDeleteSmsDialog = false) }

    if (state.isSmsDemoMode) {
      val total = state.smsRecords.size
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            batchProgress =
              BatchDeleteProgress(
                isDeleting = true,
                categoryLabel = "演示短信",
                deletedCount = 0,
                totalCount = total,
              )
          )
        }
        for (i in 1..total) {
          delay(120)
          _uiState.update {
            it.copy(batchProgress = it.batchProgress.copy(deletedCount = i))
          }
        }
        _uiState.update {
          it.copy(
            smsRecords = emptyList(),
            isSmsDemoMode = false,
            batchProgress = BatchDeleteProgress(),
          )
        }
        emitToast("已清空 $total 条演示短信记录")
      }
      return
    }

    val perms = repository.checkPermissions()
    if (!perms.hasReadSms || !perms.isDefaultSmsApp) {
      _uiState.update { it.copy(permissions = perms) }
      emitToast("权限不足或未设为默认短信应用，请先在首页开启对应开关")
      return
    }

    val ids = state.smsRecords.map { it.id }
    val total = ids.size
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          batchProgress =
            BatchDeleteProgress(
              isDeleting = true,
              categoryLabel = "短信",
              deletedCount = 0,
              totalCount = total,
            )
        )
      }
      repository
        .deleteAllSms(ids) { processed, max ->
          _uiState.update {
            it.copy(
              batchProgress =
                it.batchProgress.copy(deletedCount = processed, totalCount = max)
            )
          }
        }
        .onSuccess { deleted ->
          _uiState.update { it.copy(batchProgress = BatchDeleteProgress()) }
          emitToast(
            if (deleted > 0) "已成功清空 $deleted 条短信，删完后可在首页恢复默认短信应用"
            else "未删除任何短信，请确认应用已获得默认短信应用权限"
          )
          loadSms()
        }
        .onFailure { err ->
          _uiState.update { it.copy(batchProgress = BatchDeleteProgress()) }
          emitToast("批量删除短信失败：${err.message ?: "系统权限受限"}")
          loadSms()
        }
    }
  }

  fun requestSingleDeleteCallLog(record: CallLogRecord) {
    if (record.isDemo) {
      _uiState.update { it.copy(pendingSingleDeleteCall = record) }
      return
    }
    val perms = repository.checkPermissions()
    _uiState.update { it.copy(permissions = perms) }
    if (!perms.hasCallLogPermissions) {
      emitToast("请先返回首页开启「通话记录读写权限」开关")
      return
    }
    _uiState.update { it.copy(pendingSingleDeleteCall = record) }
  }

  fun dismissSingleDeleteCallLog() {
    _uiState.update { it.copy(pendingSingleDeleteCall = null) }
  }

  fun confirmSingleDeleteCallLog() {
    val target = _uiState.value.pendingSingleDeleteCall ?: return
    _uiState.update { it.copy(pendingSingleDeleteCall = null) }

    if (target.isDemo) {
      _uiState.update { state ->
        val remaining = state.callLogRecords.filterNot { it.id == target.id }
        state.copy(callLogRecords = remaining, isCallLogDemoMode = remaining.isNotEmpty())
      }
      emitToast("已删除演示通话记录")
      return
    }

    val perms = repository.checkPermissions()
    if (!perms.hasCallLogPermissions) {
      _uiState.update { it.copy(permissions = perms) }
      emitToast("缺少通话记录读写权限，请先在首页开启对应开关")
      return
    }

    viewModelScope.launch {
      repository
        .deleteCallLogById(target.id)
        .onSuccess { deleted ->
          if (deleted > 0) {
            emitToast("已成功删除该条通话记录")
          } else {
            emitToast("未能删除通话记录，请检查权限状态")
          }
          loadCallLogs()
        }
        .onFailure { err ->
          emitToast("删除通话记录失败：${err.message ?: "系统权限受限"}")
        }
    }
  }

  fun requestBatchDeleteCallLogs() {
    val state = _uiState.value
    if (state.callLogRecords.isEmpty()) {
      emitToast("当前没有可清空的通话记录")
      return
    }
    if (state.isCallLogDemoMode) {
      _uiState.update { it.copy(showBatchDeleteCallDialog = true) }
      return
    }
    val perms = repository.checkPermissions()
    _uiState.update { it.copy(permissions = perms) }
    if (!perms.hasCallLogPermissions) {
      emitToast("请先返回首页开启「通话记录读写权限」开关")
      return
    }
    _uiState.update { it.copy(showBatchDeleteCallDialog = true) }
  }

  fun dismissBatchDeleteCallLogs() {
    _uiState.update { it.copy(showBatchDeleteCallDialog = false) }
  }

  fun confirmBatchDeleteCallLogs() {
    val state = _uiState.value
    _uiState.update { it.copy(showBatchDeleteCallDialog = false) }

    if (state.isCallLogDemoMode) {
      val total = state.callLogRecords.size
      viewModelScope.launch {
        _uiState.update {
          it.copy(
            batchProgress =
              BatchDeleteProgress(
                isDeleting = true,
                categoryLabel = "演示通话记录",
                deletedCount = 0,
                totalCount = total,
              )
          )
        }
        for (i in 1..total) {
          delay(120)
          _uiState.update {
            it.copy(batchProgress = it.batchProgress.copy(deletedCount = i))
          }
        }
        _uiState.update {
          it.copy(
            callLogRecords = emptyList(),
            isCallLogDemoMode = false,
            batchProgress = BatchDeleteProgress(),
          )
        }
        emitToast("已清空 $total 条演示通话记录")
      }
      return
    }

    val perms = repository.checkPermissions()
    if (!perms.hasCallLogPermissions) {
      _uiState.update { it.copy(permissions = perms) }
      emitToast("缺少通话记录读写权限，请先在首页开启对应开关")
      return
    }

    val ids = state.callLogRecords.map { it.id }
    val total = ids.size
    viewModelScope.launch {
      _uiState.update {
        it.copy(
          batchProgress =
            BatchDeleteProgress(
              isDeleting = true,
              categoryLabel = "通话记录",
              deletedCount = 0,
              totalCount = total,
            )
        )
      }
      repository
        .deleteAllCallLogs(ids) { processed, max ->
          _uiState.update {
            it.copy(
              batchProgress =
                it.batchProgress.copy(deletedCount = processed, totalCount = max)
            )
          }
        }
        .onSuccess { deleted ->
          _uiState.update { it.copy(batchProgress = BatchDeleteProgress()) }
          emitToast(
            if (deleted > 0) "已成功清空 $deleted 条通话记录"
            else "未删除任何通话记录，请确认权限状态"
          )
          loadCallLogs()
        }
        .onFailure { err ->
          _uiState.update { it.copy(batchProgress = BatchDeleteProgress()) }
          emitToast("批量删除通话记录失败：${err.message ?: "系统权限受限"}")
          loadCallLogs()
        }
    }
  }

  fun emitToast(message: String) {
    _toastEvents.tryEmit(message)
  }
}
