package com.example.data

import android.Manifest
import android.app.role.RoleManager
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.CallLog
import android.provider.Telephony
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface RecordRepository {
  fun checkPermissions(): PermissionStatus

  suspend fun loadSmsRecords(): Result<List<SmsRecord>>

  suspend fun loadCallLogRecords(): Result<List<CallLogRecord>>

  suspend fun deleteSmsById(id: Long): Result<Int>

  suspend fun deleteCallLogById(id: Long): Result<Int>

  suspend fun deleteAllSms(
    ids: List<Long>,
    onProgress: suspend (deleted: Int, total: Int) -> Unit,
  ): Result<Int>

  suspend fun deleteAllCallLogs(
    ids: List<Long>,
    onProgress: suspend (deleted: Int, total: Int) -> Unit,
  ): Result<Int>
}

class SystemRecordRepository(private val context: Context) : RecordRepository {

  override fun checkPermissions(): PermissionStatus {
    val hasReadSms = hasPermissionSafe(Manifest.permission.READ_SMS)
    val hasReadCallLog = hasPermissionSafe(Manifest.permission.READ_CALL_LOG)
    val hasWriteCallLog = hasPermissionSafe(Manifest.permission.WRITE_CALL_LOG)
    val isDefaultSms = checkIsDefaultSmsApp()

    return PermissionStatus(
      hasReadSms = hasReadSms,
      hasReadCallLog = hasReadCallLog,
      hasWriteCallLog = hasWriteCallLog,
      isDefaultSmsApp = isDefaultSms,
    )
  }

  private fun hasPermissionSafe(permission: String): Boolean =
    try {
      ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
      false
    }

  private fun checkIsDefaultSmsApp(): Boolean =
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

  override suspend fun loadSmsRecords(): Result<List<SmsRecord>> =
    withContext(Dispatchers.IO) {
      try {
        val records = mutableListOf<SmsRecord>()
        val projection =
          arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE,
            Telephony.Sms.TYPE,
          )
        context.contentResolver
          .query(
            Telephony.Sms.CONTENT_URI,
            projection,
            null,
            null,
            "${Telephony.Sms.DATE} DESC",
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndex(Telephony.Sms._ID)
            val addressIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
            val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
            val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
            val typeIdx = cursor.getColumnIndex(Telephony.Sms.TYPE)

            while (cursor.moveToNext()) {
              val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
              val address =
                if (addressIdx >= 0) cursor.getString(addressIdx).orEmpty().ifBlank { "未知号码" }
                else "未知号码"
              val body =
                if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty().ifBlank { "（无短信正文）" }
                else "（无短信正文）"
              val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
              val type = if (typeIdx >= 0) cursor.getInt(typeIdx) else Telephony.Sms.MESSAGE_TYPE_INBOX
              records.add(
                SmsRecord(
                  id = id,
                  address = address,
                  body = body,
                  dateMillis = date,
                  type = type,
                )
              )
            }
          }
        Result.success(records)
      } catch (e: SecurityException) {
        Result.failure(e)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun loadCallLogRecords(): Result<List<CallLogRecord>> =
    withContext(Dispatchers.IO) {
      try {
        val records = mutableListOf<CallLogRecord>()
        val projection =
          arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.TYPE,
          )
        context.contentResolver
          .query(
            CallLog.Calls.CONTENT_URI,
            projection,
            null,
            null,
            "${CallLog.Calls.DATE} DESC",
          )
          ?.use { cursor ->
            val idIdx = cursor.getColumnIndex(CallLog.Calls._ID)
            val numberIdx = cursor.getColumnIndex(CallLog.Calls.NUMBER)
            val nameIdx = cursor.getColumnIndex(CallLog.Calls.CACHED_NAME)
            val dateIdx = cursor.getColumnIndex(CallLog.Calls.DATE)
            val durationIdx = cursor.getColumnIndex(CallLog.Calls.DURATION)
            val typeIdx = cursor.getColumnIndex(CallLog.Calls.TYPE)

            while (cursor.moveToNext()) {
              val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
              val number = if (numberIdx >= 0) cursor.getString(numberIdx).orEmpty() else ""
              val cachedName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
              val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
              val duration = if (durationIdx >= 0) cursor.getLong(durationIdx) else 0L
              val type =
                if (typeIdx >= 0) cursor.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE
              records.add(
                CallLogRecord(
                  id = id,
                  number = number,
                  cachedName = cachedName,
                  dateMillis = date,
                  durationSeconds = duration,
                  type = type,
                )
              )
            }
          }
        Result.success(records)
      } catch (e: SecurityException) {
        Result.failure(e)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun deleteSmsById(id: Long): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        var deleted =
          context.contentResolver.delete(
            Telephony.Sms.CONTENT_URI,
            "${Telephony.Sms._ID} = ?",
            arrayOf(id.toString()),
          )
        if (deleted <= 0) {
          val itemUri = ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, id)
          deleted = context.contentResolver.delete(itemUri, null, null)
        }
        Result.success(deleted)
      } catch (e: SecurityException) {
        Result.failure(e)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun deleteCallLogById(id: Long): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        val deleted =
          context.contentResolver.delete(
            CallLog.Calls.CONTENT_URI,
            "${CallLog.Calls._ID} = ?",
            arrayOf(id.toString()),
          )
        Result.success(deleted)
      } catch (e: SecurityException) {
        Result.failure(e)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun deleteAllSms(
    ids: List<Long>,
    onProgress: suspend (deleted: Int, total: Int) -> Unit,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        if (ids.isEmpty()) {
          val deleted = context.contentResolver.delete(Telephony.Sms.CONTENT_URI, null, null)
          onProgress(deleted.coerceAtLeast(0), deleted.coerceAtLeast(0))
          return@withContext Result.success(deleted.coerceAtLeast(0))
        }

        val total = ids.size
        var totalDeleted = 0
        var processed = 0
        onProgress(0, total)

        ids.chunked(25).forEach { chunk ->
          val placeholders = chunk.joinToString(",") { "?" }
          val args = chunk.map { it.toString() }.toTypedArray()
          val rows =
            context.contentResolver.delete(
              Telephony.Sms.CONTENT_URI,
              "${Telephony.Sms._ID} IN ($placeholders)",
              args,
            )
          totalDeleted += rows.coerceAtLeast(0)
          processed += chunk.size
          onProgress(processed.coerceAtMost(total), total)
        }

        if (totalDeleted == 0 && total > 0) {
          val fallbackRows = context.contentResolver.delete(Telephony.Sms.CONTENT_URI, null, null)
          totalDeleted = fallbackRows.coerceAtLeast(0)
        }

        Result.success(totalDeleted)
      } catch (e: SecurityException) {
        Result.failure(e)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }

  override suspend fun deleteAllCallLogs(
    ids: List<Long>,
    onProgress: suspend (deleted: Int, total: Int) -> Unit,
  ): Result<Int> =
    withContext(Dispatchers.IO) {
      try {
        if (ids.isEmpty()) {
          val deleted = context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null)
          onProgress(deleted.coerceAtLeast(0), deleted.coerceAtLeast(0))
          return@withContext Result.success(deleted.coerceAtLeast(0))
        }

        val total = ids.size
        var totalDeleted = 0
        var processed = 0
        onProgress(0, total)

        ids.chunked(25).forEach { chunk ->
          val placeholders = chunk.joinToString(",") { "?" }
          val args = chunk.map { it.toString() }.toTypedArray()
          val rows =
            context.contentResolver.delete(
              CallLog.Calls.CONTENT_URI,
              "${CallLog.Calls._ID} IN ($placeholders)",
              args,
            )
          totalDeleted += rows.coerceAtLeast(0)
          processed += chunk.size
          onProgress(processed.coerceAtMost(total), total)
        }

        Result.success(totalDeleted)
      } catch (e: SecurityException) {
        Result.failure(e)
      } catch (e: Exception) {
        Result.failure(e)
      }
    }
}
