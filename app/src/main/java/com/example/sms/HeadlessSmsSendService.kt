package com.example.sms

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * 系统默认短信应用角色 (RoleManager.ROLE_SMS) 所需的来电快捷短信回复服务组件。
 */
class HeadlessSmsSendService : Service() {
  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    stopSelf(startId)
    return START_NOT_STICKY
  }
}
