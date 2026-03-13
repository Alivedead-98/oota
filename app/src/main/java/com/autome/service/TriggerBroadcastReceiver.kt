package com.autome.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.BatteryManager
import com.autome.domain.engine.RuleEngine
import com.autome.domain.models.TriggerType
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Listens for system broadcast events and forwards them to [RuleEngine].
 *
 * Handled broadcasts:
 *  - ACTION_BATTERY_CHANGED  → evaluates BATTERY_LEVEL rules
 *  - WIFI_STATE_CHANGED      → evaluates WIFI_STATE rules
 *
 * Event-specific data (battery level, WiFi SSID, connection state) is passed
 * to the engine as [eventParams] so that handlers have access to the most
 * accurate data at the time the event fires.
 */
@AndroidEntryPoint
class TriggerBroadcastReceiver : BroadcastReceiver() {

    @Inject
    lateinit var ruleEngine: RuleEngine

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BATTERY_CHANGED -> handleBattery(intent)
            WifiManager.WIFI_STATE_CHANGED_ACTION,
            WifiManager.NETWORK_STATE_CHANGED_ACTION -> handleWifi(context, intent)
        }
    }

    private fun handleBattery(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level == -1 || scale == -1) return
        val pct = (level * 100 / scale.toFloat()).toInt()
        scope.launch {
            ruleEngine.evaluate(
                triggerFilter = TriggerType.BATTERY_LEVEL,
                eventParams = mapOf("batteryLevel" to pct.toString())
            )
        }
    }

    @Suppress("DEPRECATION")
    private fun handleWifi(context: Context, intent: Intent) {
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val connected = wm.isWifiEnabled && wm.connectionInfo?.networkId != -1
        val ssid = wm.connectionInfo?.ssid?.removePrefix("\"")?.removeSuffix("\"") ?: ""
        scope.launch {
            ruleEngine.evaluate(
                triggerFilter = TriggerType.WIFI_STATE,
                eventParams = mapOf(
                    "wifiConnected" to connected.toString(),
                    "wifiSsid" to ssid
                )
            )
        }
    }
}
