package com.autome.domain.engine.conditions

import android.content.Context
import android.net.wifi.WifiManager
import com.autome.domain.models.Condition
import com.autome.domain.models.ConditionType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates [ConditionType.WIFI_CONNECTED].
 *
 * Params:
 *  "ssid"            – network name, or "*" for any network
 *  "mustBeConnected" – "true" | "false" (default "true")
 */
@Singleton
class WiFiConditionEvaluator @Inject constructor() : ConditionEvaluator {

    override val conditionType = ConditionType.WIFI_CONNECTED

    @Suppress("DEPRECATION")
    override fun evaluate(
        condition: Condition,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val ssid = condition.params["ssid"] ?: return false
        val mustBeConnected = condition.params["mustBeConnected"]?.toBooleanStrictOrNull() ?: true

        val wm = context.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val connected = wm.isWifiEnabled && wm.connectionInfo?.networkId != -1
        val currentSsid = wm.connectionInfo?.ssid?.removePrefix("\"")?.removeSuffix("\"")

        val ssidMatches = ssid == "*" || currentSsid == ssid

        return if (mustBeConnected) connected && ssidMatches else !connected || !ssidMatches
    }
}
