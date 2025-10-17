package com.quin.findmythings.ble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.AdvertiseCallback
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertiseSettings
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.ParcelUuid
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import com.quin.findmythings.R
import java.util.UUID

class AdvertiserForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "ble_advertise_channel"
        private const val NOTIFICATION_ID = 2001
        private const val TAG = "AdvertiserService"

        // 👇 Shared UUID (must match scanner filter if you use one)
        val SERVICE_UUID: UUID = UUID.fromString("12345678-1234-5678-1234-56789abcdef0")
    }

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var advertiser: BluetoothLeAdvertiser? = null

    private val advertiseCallback = object : AdvertiseCallback() {
        override fun onStartSuccess(settingsInEffect: AdvertiseSettings?) {
            Log.d(TAG, "Advertising started successfully.")
        }

        override fun onStartFailure(errorCode: Int) {
            Log.e(TAG, "Advertising failed: $errorCode")
        }
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Advertiser service created.")

        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())

        initBluetooth()
        startAdvertising()
    }

    override fun onDestroy() {
        super.onDestroy()
        stopAdvertising()
        Log.d(TAG, "Advertiser service destroyed.")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // region === BLE Advertise Setup ===
    private fun initBluetooth() {
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter

        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) {
            Log.e(TAG, "Bluetooth is disabled or not supported.")
        } else {
            advertiser = bluetoothAdapter!!.bluetoothLeAdvertiser
        }
    }

    private fun startAdvertising() {
        if (advertiser == null) {
            Log.e(TAG, "BLE advertiser not available.")
            return
        }

        val settings = AdvertiseSettings.Builder()
            .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
            .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
            .setConnectable(false)
            .build()

        val data = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()

        advertiser?.startAdvertising(settings, data, advertiseCallback)
    }

    private fun stopAdvertising() {
        advertiser?.stopAdvertising(advertiseCallback)
        Log.d(TAG, "Stopped advertising.")
    }
    // endregion

    // region === Foreground Notification ===
    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FindMyThings Advertiser")
            .setContentText("Broadcasting BLE signal…")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "BLE Advertising",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
    // endregion
}
