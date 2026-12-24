package com.example.multimediacarapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.wifi.SupplicantState
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat

/**
 * @property level 0 quando desconectado; de 1 a 3 conforme a força do sinal.
 * @property name nome da rede, ou null se desconectado ou se o Android não o informar.
 */
data class WifiStatus(val level: Int, val name: String?)

/** Acompanha a rede Wi-Fi conectada entre [start] e [stop]. */
class WifiMonitor(context: Context, private val onChange: (WifiStatus) -> Unit) {

    private val context = context.applicationContext
    private val wifiManager = this.context.getSystemService(WifiManager::class.java)

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = onChange(currentStatus())
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.RSSI_CHANGED_ACTION)
        }
        // São broadcasts protegidos: só o sistema pode enviá-los.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
        onChange(currentStatus())
    }

    fun stop() = context.unregisterReceiver(receiver)

    // As APIs substitutas não existem no Android 7.
    @Suppress("DEPRECATION")
    private fun currentStatus(): WifiStatus {
        val info = wifiManager.connectionInfo
        if (!wifiManager.isWifiEnabled || info?.supplicantState != SupplicantState.COMPLETED) {
            return WifiStatus(level = 0, name = null)
        }
        return WifiStatus(
            level = WifiManager.calculateSignalLevel(info.rssi, 3) + 1,
            // A partir do Android 8.1 o nome exige permissão de localização.
            name = info.ssid?.removeSurrounding("\"")
                ?.takeUnless { it.isEmpty() || it == WifiManager.UNKNOWN_SSID },
        )
    }
}
