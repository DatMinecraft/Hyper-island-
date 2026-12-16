package com.dynamichyper.poco

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = ScrollView(this).apply {
            setBackgroundColor(0xFF0A0A0C.toInt())
        }
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 72, 48, 72)
        }

        val title = TextView(this).apply {
            text = "DynamicHyper Rust • POCO M7 Pro 5G"
            textSize = 22f
            setTextColor(0xFFFFFFFF.toInt())
        }
        val subtitle = TextView(this).apply {
            text = "Engine vật lý 120Hz viết bằng Rust (ARM64 Cortex-A78)
Hỗ trợ Xoay Ngang chơi game, Quay màn hình & Chống chèn 2 đảo."
            textSize = 14f
            setTextColor(0xFFA1A1AA.toInt())
            setPadding(0, 12, 0, 36)
        }
        layout.addView(title)
        layout.addView(subtitle)

        fun addActionButton(label: String, onClick: () -> Unit) {
            val btn = Button(this).apply {
                text = label
                setOnClickListener { onClick() }
            }
            layout.addView(btn)
        }

        addActionButton("1. Cấp quyền Hiển thị trên ứng dụng khác (HyperOS)") {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            }
        }

        addActionButton("2. Cấp quyền Đọc thông báo (Nhạc / Tin nhắn / Quay MH)") {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        addActionButton("3. Khởi động Dynamic Island Rust 120Hz") {
            startForegroundService(Intent(this, DynamicOverlayService::class.java))
        }

        addActionButton("Test: Mi Music (Nghe nhạc)") {
            DynamicOverlayService.instance?.applyTestState(
                RustEngine.MODE_MUSIC,
                RustEngine.MODE_IDLE,
                "♪ Liệu Giờ • Mi Music"
            )
        }

        addActionButton("Test: Quay Màn Hình (REC)") {
            DynamicOverlayService.instance?.applyTestState(
                RustEngine.MODE_SCREEN_REC,
                RustEngine.MODE_IDLE,
                "● REC 1080P • 60FPS"
            )
        }

        addActionButton("Test: 2 Đảo Chống Chèn (Nhạc + Quay MH)") {
            DynamicOverlayService.instance?.applyTestState(
                RustEngine.MODE_MUSIC,
                RustEngine.MODE_SCREEN_REC,
                "♪ Mi Music + REC",
                splitCam = false
            )
        }

        addActionButton("Test: Tin nhắn trả lời nhanh (Zalo)") {
            DynamicOverlayService.instance?.applyTestState(
                RustEngine.MODE_QUICK_REPLY,
                RustEngine.MODE_IDLE,
                "💬 Tin nhắn mới • Chạm để trả lời"
            )
        }

        addActionButton("Test: Chế độ Game Turbo (Xoay Ngang)") {
            DynamicOverlayService.instance?.applyTestState(
                RustEngine.MODE_GAME_TURBO,
                RustEngine.MODE_SCREEN_REC,
                "🎮 120 FPS • Game Turbo",
                splitCam = true
            )
        }

        root.addView(layout)
        setContentView(root)
    }
}
