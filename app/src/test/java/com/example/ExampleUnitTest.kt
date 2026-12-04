package com.example

import android.app.Application
import android.provider.CallLog
import android.provider.Telephony
import com.example.data.BatchDeleteProgress
import com.example.data.CallLogRecord
import com.example.data.DemoPreviewData
import com.example.data.PermissionStatus
import com.example.data.RecordFormatters
import com.example.data.RecordRepository
import com.example.data.SmsRecord
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun androidViewModelFactory_createsMainViewModelWithoutReflectionError() {
    val factory = androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.getInstance(Application())
    val vm = factory.create(MainViewModel::class.java)
    assertNotNull(vm)
    assertEquals(AppTab.HOME, vm.uiState.value.selectedTab)
  }

  @Test
  fun formatters_handleDurationsTimestampsAndTypes() {
    assertEquals("0秒", RecordFormatters.formatDuration(0))
    assertEquals("45秒", RecordFormatters.formatDuration(45))
    assertEquals("2分5秒", RecordFormatters.formatDuration(125))
    assertEquals("1小时1分1秒", RecordFormatters.formatDuration(3661))
    assertEquals("未知时间", RecordFormatters.formatTimestamp(0))
    assertEquals("接收", RecordFormatters.formatSmsType(Telephony.Sms.MESSAGE_TYPE_INBOX))
    assertEquals("发送", RecordFormatters.formatSmsType(Telephony.Sms.MESSAGE_TYPE_SENT))
    assertEquals("未接来电", RecordFormatters.formatCallType(CallLog.Calls.MISSED_TYPE))
    assertEquals("呼出", RecordFormatters.formatCallType(CallLog.Calls.OUTGOING_TYPE))
  }

  @Test
  fun demoPreviewData_providesValidSampleRecords() {
    val sms = DemoPreviewData.sampleSmsRecords()
    val calls = DemoPreviewData.sampleCallLogRecords()
    assertTrue(sms.isNotEmpty())
    assertTrue(calls.isNotEmpty())
    assertTrue(sms.all { it.isDemo })
    assertTrue(calls.all { it.isDemo })
  }

  @Test
  fun viewModel_blocksSmsDeleteWhenNotDefaultSmsApp() = runTest {
    val fakeRepo =
      UnitFakeRecordRepository(
        permissions =
          PermissionStatus(
            hasReadSms = true,
            hasReadCallLog = true,
            hasWriteCallLog = true,
            isDefaultSmsApp = false,
          ),
        sms =
          mutableListOf(
            SmsRecord(1L, "10086", "测试短信", 1_700_000_000_000L, Telephony.Sms.MESSAGE_TYPE_INBOX)
          ),
      )

    val viewModel = MainViewModel(Application(), fakeRepo)
    val toasts = mutableListOf<String>()
    val collectJob = launch { toasts.add(viewModel.toastEvents.first()) }

    advanceUntilIdle()
    assertEquals(1, viewModel.uiState.value.smsCount)

    viewModel.requestSingleDeleteSms(viewModel.uiState.value.smsRecords.first())
    advanceUntilIdle()

    assertNull(viewModel.uiState.value.pendingSingleDeleteSms)
    assertTrue(toasts.any { it.contains("默认短信应用") })
    collectJob.cancel()
  }

  @Test
  fun viewModel_deletesSingleAndBatchRecordsWhenAuthorized() = runTest {
    val fakeRepo =
      UnitFakeRecordRepository(
        permissions =
          PermissionStatus(
            hasReadSms = true,
            hasReadCallLog = true,
            hasWriteCallLog = true,
            isDefaultSmsApp = true,
          ),
        sms =
          mutableListOf(
            SmsRecord(1L, "10086", "第一条", 1_700_000_000_000L, Telephony.Sms.MESSAGE_TYPE_INBOX),
            SmsRecord(2L, "95588", "第二条", 1_700_000_010_000L, Telephony.Sms.MESSAGE_TYPE_INBOX),
          ),
        calls =
          mutableListOf(
            CallLogRecord(10L, "13800138000", "测试联系人", 1_700_000_000_000L, 60L, CallLog.Calls.INCOMING_TYPE)
          ),
      )

    val viewModel = MainViewModel(Application(), fakeRepo)
    advanceUntilIdle()

    assertEquals(2, viewModel.uiState.value.smsCount)
    assertEquals(1, viewModel.uiState.value.callLogCount)

    viewModel.selectTab(AppTab.SMS)
    viewModel.requestSingleDeleteSms(viewModel.uiState.value.smsRecords.first())
    assertNotNull(viewModel.uiState.value.pendingSingleDeleteSms)
    viewModel.confirmSingleDeleteSms()
    advanceUntilIdle()

    assertEquals(1, viewModel.uiState.value.smsCount)

    viewModel.requestBatchDeleteSms()
    assertTrue(viewModel.uiState.value.showBatchDeleteSmsDialog)
    viewModel.confirmBatchDeleteSms()
    advanceUntilIdle()

    assertEquals(0, viewModel.uiState.value.smsCount)
    assertFalse(viewModel.uiState.value.batchProgress.isDeleting)
    assertEquals(BatchDeleteProgress(), viewModel.uiState.value.batchProgress)

    viewModel.selectTab(AppTab.CALL_LOG)
    viewModel.requestBatchDeleteCallLogs()
    assertTrue(viewModel.uiState.value.showBatchDeleteCallDialog)
    viewModel.confirmBatchDeleteCallLogs()
    advanceUntilIdle()

    assertEquals(0, viewModel.uiState.value.callLogCount)
  }
}

private class UnitFakeRecordRepository(
  var permissions: PermissionStatus,
  private val sms: MutableList<SmsRecord> = mutableListOf(),
  private val calls: MutableList<CallLogRecord> = mutableListOf(),
) : RecordRepository {
  override fun checkPermissions(): PermissionStatus = permissions

  override suspend fun loadSmsRecords(): Result<List<SmsRecord>> = Result.success(sms.toList())

  override suspend fun loadCallLogRecords(): Result<List<CallLogRecord>> = Result.success(calls.toList())

  override suspend fun deleteSmsById(id: Long): Result<Int> {
    val removed = sms.removeAll { it.id == id }
    return Result.success(if (removed) 1 else 0)
  }

  override suspend fun deleteCallLogById(id: Long): Result<Int> {
    val removed = calls.removeAll { it.id == id }
    return Result.success(if (removed) 1 else 0)
  }

  override suspend fun deleteAllSms(
    ids: List<Long>,
    onProgress: suspend (deleted: Int, total: Int) -> Unit,
  ): Result<Int> {
    val count = sms.size
    onProgress(count, count)
    sms.clear()
    return Result.success(count)
  }

  override suspend fun deleteAllCallLogs(
    ids: List<Long>,
    onProgress: suspend (deleted: Int, total: Int) -> Unit,
  ): Result<Int> {
    val count = calls.size
    onProgress(count, count)
    calls.clear()
    return Result.success(count)
  }
}
