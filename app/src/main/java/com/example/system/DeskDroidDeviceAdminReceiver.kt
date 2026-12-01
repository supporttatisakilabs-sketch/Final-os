package com.example.system

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent

class DeskDroidDeviceAdminReceiver : DeviceAdminReceiver() {
    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return "Disabling DeskDroid OS admin removes Kiosk Lock protection."
    }
}
