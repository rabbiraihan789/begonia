// language: Kotlin, file: TouchWakeup.kt, target: Android 16 (API 36)
package com.begonia.parts.util

import android.content.Context
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder

object TouchWakeup {

    private const val TAG = "TouchWakeup"
    private const val EV_SYN: Short = 0
    private const val SYN_CONFIG: Short = 4
    private const val INPUT_EVENT_WAKEUP_MODE_OFF = 4
    private const val INPUT_EVENT_WAKEUP_MODE_ON = 5

    fun setEnabled(enabled: Boolean) {
        val value = if (enabled) INPUT_EVENT_WAKEUP_MODE_ON else INPUT_EVENT_WAKEUP_MODE_OFF
        val eventPath = findTouchEventNode() ?: return
        val packet = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN).apply {
            putLong(0L) // tv_sec
            putLong(0L) // tv_usec
            putShort(EV_SYN)
            putShort(SYN_CONFIG)
            putInt(value)
        }.array()

        try {
            FileOutputStream(eventPath).use { it.write(packet) }
        } catch (e: IOException) {
            Log.w(TAG, "Failed writing DT2W event ($value) to $eventPath", e)
        }
    }

    fun restore(context: Context) {
        val enabled = Settings.Secure.getInt(
            context.contentResolver,
            Settings.Secure.DOUBLE_TAP_TO_WAKE,
            0
        ) == 1
        setEnabled(enabled)
    }

    private fun findTouchEventNode(): String? {
        val inputClass = File("/sys/class/input")
        val entries = inputClass.listFiles() ?: return null
        for (entry in entries) {
            if (!entry.name.startsWith("event")) continue
            val name = KernelNode.read("${entry.absolutePath}/device/name") ?: continue
            if (name.contains("NVTCapacitiveTouchScreen") || name.contains("fts_ts") || name.contains("goodix")) {
                return "/dev/input/${entry.name}"
            }
        }
        return null
    }
}
