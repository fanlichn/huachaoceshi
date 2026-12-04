package com.example.data

import android.provider.CallLog
import android.provider.Telephony
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SmsRecord(
  val id: Long,
  val address: String,
  val body: String,
  val dateMillis: Long,
  val type: Int,
  val isDemo: Boolean = false,
)

data class CallLogRecord(
  val id: Long,
  val number: String,
  val cachedName: String?,
  val dateMillis: Long,
  val durationSeconds: Long,
  val type: Int,
  val isDemo: Boolean = false,
) {
  val displayTitle: String
    get() =
      when {
        !cachedName.isNullOrBlank() && number.isNotBlank() -> "$cachedName ($number)"
        !cachedName.isNullOrBlank() -> cachedName
        number.isNotBlank() -> number
        else -> "未知号码"
      }
}

data class PermissionStatus(
  val hasReadSms: Boolean = false,
  val hasReadCallLog: Boolean = false,
  val hasWriteCallLog: Boolean = false,
  val isDefaultSmsApp: Boolean = false,
) {
  val hasCallLogPermissions: Boolean
    get() = hasReadCallLog && hasWriteCallLog
}

data class BatchDeleteProgress(
  val isDeleting: Boolean = false,
  val categoryLabel: String = "",
  val deletedCount: Int = 0,
  val totalCount: Int = 0,
) {
  val fraction: Float
    get() = if (totalCount > 0) (deletedCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
}

object RecordFormatters {
  private val dateFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)

  fun formatTimestamp(millis: Long): String {
    if (millis <= 0L) return "未知时间"
    return try {
      synchronized(dateFormatter) { dateFormatter.format(Date(millis)) }
    } catch (_: Exception) {
      "未知时间"
    }
  }

  fun formatSmsType(type: Int): String =
    when (type) {
      Telephony.Sms.MESSAGE_TYPE_INBOX -> "接收"
      Telephony.Sms.MESSAGE_TYPE_SENT -> "发送"
      Telephony.Sms.MESSAGE_TYPE_DRAFT -> "草稿"
      Telephony.Sms.MESSAGE_TYPE_OUTBOX -> "发件箱"
      Telephony.Sms.MESSAGE_TYPE_FAILED -> "发送失败"
      else -> "短信"
    }

  fun formatCallType(type: Int): String =
    when (type) {
      CallLog.Calls.INCOMING_TYPE -> "呼入"
      CallLog.Calls.OUTGOING_TYPE -> "呼出"
      CallLog.Calls.MISSED_TYPE -> "未接来电"
      CallLog.Calls.REJECTED_TYPE -> "已拒接"
      CallLog.Calls.BLOCKED_TYPE -> "已拦截"
      CallLog.Calls.VOICEMAIL_TYPE -> "语音信箱"
      else -> "通话"
    }

  fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return "0秒"
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    val secs = seconds % 60
    return buildString {
      if (hours > 0) append("${hours}小时")
      if (minutes > 0) append("${minutes}分")
      if (secs > 0 || (hours == 0L && minutes == 0L)) append("${secs}秒")
    }
  }
}

/**
 * 静态演示数据：仅在真实设备/模拟器无记录且用户主动点击“加载演示数据”时用于界面体验，不会写入系统数据库。
 */
object DemoPreviewData {
  fun sampleSmsRecords(): List<SmsRecord> {
    val now = System.currentTimeMillis()
    return listOf(
      SmsRecord(
        id = -101L,
        address = "106900008888",
        body = "【快递驿站】您的包裹已到达菜鸟驿站，取件码 6-2-1048，请凭码及时领取。",
        dateMillis = now - 15 * 60_000L,
        type = Telephony.Sms.MESSAGE_TYPE_INBOX,
        isDemo = true,
      ),
      SmsRecord(
        id = -102L,
        address = "95588",
        body = "您尾号 3812 的储蓄卡于今日完成一笔快捷支付支出人民币 36.50 元，当前余额 4,218.20 元。",
        dateMillis = now - 2 * 3_600_000L,
        type = Telephony.Sms.MESSAGE_TYPE_INBOX,
        isDemo = true,
      ),
      SmsRecord(
        id = -103L,
        address = "10086",
        body = "尊敬的客户，截至本月初，您本机剩余国内通用流量 18.42 GB，剩余国内通话 210 分钟。",
        dateMillis = now - 18 * 3_600_000L,
        type = Telephony.Sms.MESSAGE_TYPE_INBOX,
        isDemo = true,
      ),
      SmsRecord(
        id = -104L,
        address = "13800138000",
        body = "下午三点会议室B讨论产品迭代需求，记得带测试机。",
        dateMillis = now - 48 * 3_600_000L,
        type = Telephony.Sms.MESSAGE_TYPE_SENT,
        isDemo = true,
      ),
    )
  }

  fun sampleCallLogRecords(): List<CallLogRecord> {
    val now = System.currentTimeMillis()
    return listOf(
      CallLogRecord(
        id = -201L,
        number = "13912345678",
        cachedName = "张经理",
        dateMillis = now - 25 * 60_000L,
        durationSeconds = 184L,
        type = CallLog.Calls.INCOMING_TYPE,
        isDemo = true,
      ),
      CallLogRecord(
        id = -202L,
        number = "010-88886666",
        cachedName = "顺丰客服",
        dateMillis = now - 3 * 3_600_000L,
        durationSeconds = 62L,
        type = CallLog.Calls.OUTGOING_TYPE,
        isDemo = true,
      ),
      CallLogRecord(
        id = -203L,
        number = "18600001234",
        cachedName = null,
        dateMillis = now - 9 * 3_600_000L,
        durationSeconds = 0L,
        type = CallLog.Calls.MISSED_TYPE,
        isDemo = true,
      ),
      CallLogRecord(
        id = -204L,
        number = "400-820-8820",
        cachedName = "银行客服",
        dateMillis = now - 30 * 3_600_000L,
        durationSeconds = 0L,
        type = CallLog.Calls.REJECTED_TYPE,
        isDemo = true,
      ),
    )
  }
}
