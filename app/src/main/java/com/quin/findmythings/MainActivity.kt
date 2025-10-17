package com.quin.findmythings

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.quin.findmythings.ble.AdvertiserForegroundService
import com.quin.findmythings.ble.ScanForegroundService
import com.quin.findmythings.ui.theme.FindMyThingsTheme

class MainActivity : ComponentActivity() {

    // Register permission launcher
    private val requestPermissionsLauncher = registerForActivityResult(
        RequestMultiplePermissions()
    ) { perms ->
        // We can react or just let Compose re-compose reading from state
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FindMyThingsTheme {
                FindMyThingsApp(
                    onRequestPermissions = { requestAppPermissions() }
                )
            }
        }
    }

    private fun requestAppPermissions() {
        val perms = mutableListOf<String>().apply {
            add(Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_ADVERTISE)
            } else {
                // pre-S: coarse/fine handled above
            }
            add(Manifest.permission.FOREGROUND_SERVICE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) { // Android 14+
                add(Manifest.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE)
            }
        }.toTypedArray()

        requestPermissionsLauncher.launch(perms)
    }
}

@Composable
fun FindMyThingsApp(onRequestPermissions: () -> Unit) {
    val context = LocalContext.current
    var isAdvertiser by remember { mutableStateOf(false) }
    var showInstructions by remember { mutableStateOf(true) }

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.Top,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("FindMyThings — BLE Proximity", style = MaterialTheme.typography.headlineMedium)

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Choose mode (install on two devices: advertiser + scanner):",
                    style = MaterialTheme.typography.bodySmall
                )

                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Mode: ")
                    Switch(
                        checked = isAdvertiser,
                        onCheckedChange = { isAdvertiser = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isAdvertiser) "Advertiser" else "Scanner")
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(onClick = onRequestPermissions) {
                    Text("Request Required Permissions")
                }

                Button(onClick = {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, ScanForegroundService::class.java)
                    )
                }) {
                    Text("Start Scanning")
                }

                Button(onClick = {
                    context.stopService(Intent(context, ScanForegroundService::class.java))
                }) {
                    Text("Stop Scanning")
                }

                Button(onClick = {
                    ContextCompat.startForegroundService(
                        context,
                        Intent(context, AdvertiserForegroundService::class.java)
                    )
                }) {
                    Text("Start Advertising")
                }

                Button(onClick = {
                    context.stopService(Intent(context, AdvertiserForegroundService::class.java))
                }) {
                    Text("Stop Advertising")
                }

                Spacer(modifier = Modifier.height(18.dp))
                if (showInstructions) {
                    Text(
                        "Instructions:\n• On Device A set Mode to ADVERTISER and start advertising (next steps).\n• On Device B set Mode to SCANNER and start scanning.\n• You will implement BLE logic in Step 2.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
