package com.dynamichyper.poco

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager

class DynamicOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var overlayView: DynamicOverlayView
    private lateinit var params: WindowManager.LayoutParams

    companion object {
        var instance: DynamicOverlayService? = null
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        RustEngine.nativeInit()

        startForegroundNotification()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        overlayView = DynamicOverlayView(this)

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            520,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        updateDisplayMetrics(resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)
        windowManager.addView(overlayView, params)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        updateDisplayMetrics(isLandscape)
    }

    private fun updateDisplayMetrics(isLandscape: Boolean) {
        val dm = resources.displayMetrics
        RustEngine.nativeSetDisplayMetrics(
            dm.widthPixels.toFloat(),
            dm.heightPixels.toFloat(),
            dm.density,
            isLandscape
        )
    }

    fun applyTestState(
        primary: Int,
        secondary: Int,
        label: String,
        splitCam: Boolean = false,
        autoHideIdle: Boolean = false
    ) {
        overlayView.primaryMode = primary
        overlayView.secondaryMode = secondary
        overlayView.statusLabel = label
        overlayView.splitAroundCamera = splitCam
        overlayView.autoHidePortraitIdle = autoHideIdle
        overlayView.expanded = false
        overlayView.syncState()
    }

    private fun startForegroundNotification() {
        val channelId = "dynamichyper_poco_channel"
        val channel = NotificationChannel(
            channelId,
            "DynamicHyper POCO Service",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = Notification.Builder(this, channelId)
            .setContentTitle("DynamicHyper Rust đang chạy")
            .setContentText("Tối ưu 120Hz cho POCO M7 Pro 5G")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .build()

        startForeground(101, notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
        if (::overlayView.isInitialized) {
            windowManager.removeView(overlayView)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
