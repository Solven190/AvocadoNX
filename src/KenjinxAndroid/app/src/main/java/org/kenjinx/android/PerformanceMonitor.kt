package org.kenjinx.android

import android.app.ActivityManager
import android.content.Context.ACTIVITY_SERVICE
import android.content.Context.BATTERY_SERVICE
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Process
import android.util.Log
import androidx.compose.runtime.MutableState

object PerformanceMonitor {
    fun getMemoryUsage(
        usedMem: MutableState<Int>,
        totalMem: MutableState<Int>) {
        MainActivity.mainViewModel?.activity?.apply {
            val actManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            actManager.getMemoryInfo(memInfo)
            val availMemory = memInfo.availMem.toDouble() / (1024 * 1024)
            val totalMemory = memInfo.totalMem.toDouble() / (1024 * 1024)

            usedMem.value = (totalMemory - availMemory).toInt()
            totalMem.value = totalMemory.toInt()
        }
    }

    // App memory (emulator process PSS, MB)
    fun getAppMemoryUsage(appMem: MutableState<Int>) {
        MainActivity.mainViewModel?.activity?.apply {
            runCatching {
                val actManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
                val info = actManager.getProcessMemoryInfo(intArrayOf(Process.myPid()))
                if (info.isNotEmpty()) {
                    // totalPss is in KB
                    appMem.value = info[0].totalPss / 1024
                }
            }.onFailure {
                Log.e("Performance Monitor", "Failed to read app memory usage", it)
            }
        }
    }

    // Battery temperature in degrees Celsius (keeps the last value when unavailable)
    fun getBatteryTemperature(batteryTempC: MutableState<Float>) {
        MainActivity.mainViewModel?.activity?.apply {
            runCatching {
                // Battery temperature is not a BatteryManager property; read it from
                // the sticky ACTION_BATTERY_CHANGED broadcast (EXTRA_TEMPERATURE,
                // in tenths of a degree Celsius).
                val intent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val tenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE)
                    ?: Integer.MIN_VALUE
                if (tenths != Integer.MIN_VALUE) {
                    batteryTempC.value = tenths / 10f
                }
            }.onFailure {
                Log.e("Performance Monitor", "Failed to read battery temperature", it)
            }
        }
    }

    // Battery info: current draw in mA and remaining capacity in percent
    fun getBatteryInfo(
        batteryCurrentMa: MutableState<Int>,
        batteryCapacityPct: MutableState<Int>) {
        MainActivity.mainViewModel?.activity?.apply {
            runCatching {
                val batteryManager = getSystemService(BATTERY_SERVICE) as BatteryManager
                // BATTERY_PROPERTY_CURRENT_NOW is in microamperes
                val currentUa = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
                if (currentUa != Integer.MIN_VALUE) {
                    batteryCurrentMa.value = currentUa / 1000
                }
                val capacity = batteryManager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                if (capacity != Integer.MIN_VALUE) {
                    batteryCapacityPct.value = capacity
                }
            }.onFailure {
                Log.e("Performance Monitor", "Failed to read battery info", it)
            }
        }
    }
}
