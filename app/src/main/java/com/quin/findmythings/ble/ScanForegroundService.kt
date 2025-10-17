package com.quin.findmythings.ble

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.ParcelUuid
import android.util.Log
import androidx.core.app.NotificationCompat
import com.quin.findmythings.R
import java.util.UUID

class ScanForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "ble_scan_channel"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "ScanForegroundService"
    }

    private var bluetoothAdapter: BluetoothAdapter? = null
    private var bleScanner: BluetoothLeScanner? = null

    // region === LIFECYCLE ===
    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Service created")

        createNotificationChannel()
        initBluetooth()
        startBleScan()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Service started")
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        stopBleScan()
        Log.d(TAG, "Service destroyed")
    }

    override fun onBind(intent: Intent?): IBinder? = null
    // endregion

    // region === BLE INITIALIZATION ===
    private fun initBluetooth() {
        val bluetoothManager = getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        bluetoothAdapter = bluetoothManager.adapter

        if (bluetoothAdapter == null || !bluetoothAdapter!!.isEnabled) {
            Log.e(TAG, "Bluetooth is disabled or not supported.")
        } else {
            bleScanner = bluetoothAdapter!!.bluetoothLeScanner
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBleScan() {
        if (bleScanner == null) {
            Log.e(TAG, "BLE scanner not initialized.")
            return
        }

        Log.d(TAG, "Starting BLE scan...")

        // 👇 Define the UUID filter (same as advertiser)
        val serviceUuid = ParcelUuid(UUID.fromString("12345678-1234-5678-1234-56789abcdef0"))
        val filters = listOf(
            ScanFilter.Builder()
                .setServiceUuid(serviceUuid)
                .build()
        )

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        // Pass filters + settings
        bleScanner?.startScan(filters, settings, bleScanCallback)
    }


    @SuppressLint("MissingPermission")
    private fun stopBleScan() {
        bleScanner?.stopScan(bleScanCallback)
        Log.d(TAG, "Stopped BLE scan.")
    }

    private val bleScanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult?) {
            super.onScanResult(callbackType, result)
            result?.device?.let { device ->
                Log.d(
                    TAG,
                    "Found device: ${device.name ?: "Unknown"} - ${device.address} | RSSI: ${result.rssi}"
                )
                // TODO: Save result to local DB or send to Firebase in next step
            }
        }

        override fun onScanFailed(errorCode: Int) {
            super.onScanFailed(errorCode)
            Log.e(TAG, "Scan failed with error: $errorCode")
        }
    }
    // endregion 59:EE:AB:47:3B:20

    // region === FOREGROUND NOTIFICATION ===
    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("FindMyThings")
            .setContentText("Scanning for nearby BLE devices…")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "BLE Scanning",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }
    // endregion
}
