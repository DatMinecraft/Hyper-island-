package com.dynamichyper.poco

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class HyperNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val pkg = sbn?.packageName ?: return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getString("android.title") ?: return

        val service = DynamicOverlayService.instance ?: return
        when {
            pkg.contains("zing") || pkg.contains("spotify") || pkg.contains("music") -> {
                service.applyTestState(
                    RustEngine.MODE_MUSIC,
                    RustEngine.MODE_IDLE,
                    "♪ $title"
                )
            }
            pkg.contains("zing.zalo") || pkg.contains("orca") || pkg.contains("messenger") -> {
                service.applyTestState(
                    RustEngine.MODE_QUICK_REPLY,
                    RustEngine.MODE_IDLE,
                    "💬 $title"
                )
            }
            pkg.contains("screenrecorder") -> {
                service.applyTestState(
                    RustEngine.MODE_SCREEN_REC,
                    RustEngine.MODE_IDLE,
                    "● REC Đang quay màn hình"
                )
            }
        }
    }
}
