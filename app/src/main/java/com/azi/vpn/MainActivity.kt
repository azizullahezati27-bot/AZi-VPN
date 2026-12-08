package com.azi.vpn

import android.app.Activity
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var backend: GoBackend
    private var tunnelConfig: Config? = null
    private var isConnected by mutableStateOf(false)
    private var status by mutableStateOf("Import a WireGuard configuration to begin")
    private var profileName by mutableStateOf("No profile imported")

    private val tunnel = object : Tunnel {
        override fun getName(): String = "azi-vpn"
        override fun onStateChange(newState: Tunnel.State) {
            runOnUiThread {
                isConnected = newState == Tunnel.State.UP
                status = if (isConnected) "Protected by WireGuard" else "Disconnected"
            }
        }
    }

    private val vpnPermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) connectTunnel()
        else status = "VPN permission was not granted"
    }

    private val profilePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            status = "Reading configuration…"
            executor.execute {
                try {
                    contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "Unable to open selected file" }
                        val parsed = Config.parse(input)
                        runOnUiThread {
                            tunnelConfig = parsed
                            profileName = uri.lastPathSegment?.substringAfterLast('/') ?: "WireGuard profile"
                            status = "Configuration imported. Ready to connect."
                        }
                    }
                } catch (error: Exception) {
                    runOnUiThread {
                        tunnelConfig = null
                        status = "Import failed: ${error.message ?: "Invalid configuration"}"
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        backend = GoBackend(this)
        setContent {
            MaterialTheme {
                AZiVpnScreen(
                    connected = isConnected,
                    status = status,
                    profileName = profileName,
                    canConnect = tunnelConfig != null,
                    onImport = { profilePicker.launch(arrayOf("*/*")) },
                    onConnect = {
                        val intent = VpnService.prepare(this)
                        if (intent == null) connectTunnel() else vpnPermission.launch(intent)
                    },
                    onDisconnect = { disconnectTunnel() }
                )
            }
        }
    }

    private fun connectTunnel() {
        val config = tunnelConfig ?: run {
            status = "Import a WireGuard profile first"
            return
        }
        status = "Connecting…"
        executor.execute {
            try {
                backend.setState(tunnel, Tunnel.State.UP, config)
            } catch (error: Exception) {
                runOnUiThread {
                    isConnected = false
                    status = "Connection failed: ${error.message ?: "Unknown error"}"
                }
            }
        }
    }

    private fun disconnectTunnel() {
        status = "Disconnecting…"
        executor.execute {
            try {
                backend.setState(tunnel, Tunnel.State.DOWN, null)
            } catch (error: Exception) {
                runOnUiThread { status = "Disconnect error: ${error.message ?: "Unknown error"}" }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun AZiVpnScreen(
    connected: Boolean,
    status: String,
    profileName: String,
    canConnect: Boolean,
    onImport: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit
) {
    val navy = Color(0xFF101827)
    val silver = Color(0xFFD9E0E8)
    Surface(modifier = Modifier.fillMaxSize(), color = navy) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("AZi VPN", color = silver, fontSize = 34.sp)
            Spacer(Modifier.height(8.dp))
            Text("Private connection. Clear control.", color = Color(0xFF9EACBC))
            Spacer(Modifier.height(42.dp))
            Text(
                if (connected) "CONNECTED" else "NOT CONNECTED",
                color = if (connected) Color(0xFF70D6A0) else silver,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(18.dp))
            Text(profileName, color = silver, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Text(status, color = Color(0xFFB6C1CE), fontSize = 13.sp)
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = if (connected) onDisconnect else onConnect,
                enabled = connected || canConnect,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (connected) Color(0xFFB94B55) else Color(0xFFB9C7D8),
                    contentColor = navy
                )
            ) {
                Text(if (connected) "Disconnect" else "Connect", fontSize = 17.sp)
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Import WireGuard profile (.conf)", color = silver)
            }
            Spacer(Modifier.height(28.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("WireGuard • Android", color = Color(0xFF8795A6), fontSize = 12.sp)
            }
        }
    }
}
