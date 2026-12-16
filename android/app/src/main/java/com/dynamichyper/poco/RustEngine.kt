package com.dynamichyper.poco

object RustEngine {
    init {
        System.loadLibrary("dynamichyper_rust")
    }

    const val MODE_IDLE = 0
    const val MODE_MUSIC = 1
    const val MODE_SCREEN_REC = 2
    const val MODE_SILENT_VOL = 3
    const val MODE_QUICK_REPLY = 4
    const val MODE_CHARGING_67W = 5
    const val MODE_GAME_TURBO = 6

    external fun nativeInit()
    external fun nativeSetDisplayMetrics(
        screenW: Float,
        screenH: Float,
        density: Float,
        isLandscape: Boolean
    )
    external fun nativeSetState(
        primaryMode: Int,
        secondaryMode: Int,
        expanded: Boolean,
        splitAroundCamera: Boolean,
        autoHidePortraitIdle: Boolean
    )
    external fun nativeStep(dtSeconds: Float): FloatArray
}
