package com.autome.domain.engine.triggers

import android.content.Context
import android.net.wifi.WifiManager
import com.autome.domain.models.Trigger
import com.autome.domain.models.TriggerType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles [TriggerType.WIFI_STATE] triggers.
 *
 * Expected params:
 *  "ssid"   – network name to watch, or "*" for any network (required)
 *  "event"  – "CONNECTED" | "DISCONNECTED" (default "CONNECTED")
 *
 * The trigger fires when the current WiFi connection state matches the
 * configured event/SSID.  Event-level params from the broadcast receiver
 * ("wifiSsid", "wifiConnected") are preferred over live reads so the
 * handler is accurate at broadcast time.
 */
@Singleton
class WiFiTriggerHandler @Inject constructor() : TriggerHandler {

    override val triggerType = TriggerType.WIFI_STATE

    @Suppress("DEPRECATION")
    override fun isFiring(
        trigger: Trigger,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val targetSsid = trigger.params["ssid"] ?: return false
        val targetEvent = trigger.params["event"]?.uppercase() ?: "CONNECTED"

        val isConnected = eventParams["wifiConnected"]?.toBooleanStrictOrNull()
            ?: isWifiConnected(context)
        val currentSsid = eventParams["wifiSsid"] ?: getCurrentSsid(context)

        return when (targetEvent) {
            "CONNECTED" -> isConnected &&
                    (targetSsid == "*" || currentSsid == targetSsid)
            "DISCONNECTED" -> !isConnected &&
                    (targetSsid == "*" || currentSsid == null || currentSsid == targetSsid)
            else -> false
        }
    }

    @Suppress("DEPRECATION")
    private fun isWifiConnected(context: Context): Boolean {
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return wm.isWifiEnabled && wm.connectionInfo?.networkId != -1
    }

    @Suppress("DEPRECATION")
    private fun getCurrentSsid(context: Context): String? {
        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        return wm.connectionInfo?.ssid?.removePrefix("\"")?.removeSuffix("\"")
    }
}
