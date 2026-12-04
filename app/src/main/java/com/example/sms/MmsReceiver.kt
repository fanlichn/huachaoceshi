package com.example.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * 系统默认短信应用角色 (RoleManager.ROLE_SMS) 所需的彩信/WAP Push 接收广播组件。
 */
class MmsReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context?, intent: Intent?) = Unit
}
