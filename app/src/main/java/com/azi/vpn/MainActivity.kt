package com.azi.vpn

import android.app.Activity
import android.net.VpnService
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import com.azi.vpn.ui.EmailAuthCard
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val executor = Executors.newSingleThreadExecutor()
    private var backend: GoBackend? = null
    private var tunnelConfig: Config? = null
    private var isConnected by mutableStateOf(false)
    private var status by mutableStateOf("No VPN profile loaded. Import a WireGuard .conf file.")
    private var profileName by mutableStateOf("No profile selected")
    private var backendReady by mutableStateOf(false)

    private val tunnel = object : Tunnel {
        override fun getName(): String = "azi-vpn"
        override fun onStateChange(newState: Tunnel.State) {
            runOnUiThread {
                isConnected = newState == Tunnel.State.UP
                status = if (isConnected) "Tunnel is active. Check your server endpoint and traffic." else "VPN is disconnected."
            }
        }
    }

    private val vpnPermission = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) connectTunnel()
        else status = "Android VPN permission was denied."
    }

    private val profilePicker = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            status = "Reading WireGuard profile…"
            executor.execute {
                try {
                    val bytes = contentResolver.openInputStream(uri).use { input ->
                        requireNotNull(input) { "Android could not open this file." }
                        input.readBytes()
                    }
                    require(bytes.isNotEmpty()) { "The selected file is empty." }
                    val text = String(bytes, StandardCharsets.UTF_8)
                        .removePrefix("\uFEFF")
                        .replace("\r\n", "\n")
                        .replace("\r", "\n")
                    require(text.contains("[Interface]", ignoreCase = true)) {
                        "This file has no [Interface] section. Choose a WireGuard .conf profile, not a ZIP or QR image."
                    }
                    val parsed = ByteArrayInputStream(text.toByteArray(StandardCharsets.UTF_8)).use {
                        Config.parse(it)
                    }
                    runOnUiThread {
                        tunnelConfig = parsed
                        profileName = uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
                            ?: "WireGuard profile"
                        status = "Profile imported. You can now request a VPN connection."
                    }
                } catch (error: Exception) {
                    runOnUiThread {
                        tunnelConfig = null
                        profileName = "No profile selected"
                        val detail = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
                        status = "Import failed: $detail"
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            backend = GoBackend(this)
            backendReady = true
        } catch (error: Exception) {
            status = "VPN engine could not start: ${error.message ?: "Unknown initialization error"}"
        }

        setContent {
            MaterialTheme {
                AZiVpnScreen(
                    connected = isConnected,
                    status = status,
                    profileName = profileName,
                    canConnect = tunnelConfig != null && backendReady,
                    onImport = { profilePicker.launch(arrayOf("text/plain", "application/octet-stream", "*/*")) },
                    onConnect = {
                        if (tunnelConfig == null) {
                            status = "Import a valid WireGuard .conf file first."
                        } else {
                            try {
                                val intent = VpnService.prepare(this)
                                if (intent == null) connectTunnel() else vpnPermission.launch(intent)
                            } catch (error: Exception) {
                                status = "Could not request Android VPN permission: ${error.message ?: "Unknown error"}"
                            }
                        }
                    },
                    onDisconnect = { disconnectTunnel() }
                )
            }
        }
    }

    private fun connectTunnel() {
        val config = tunnelConfig ?: run {
            status = "Import a WireGuard profile first."
            return
        }
        val vpnBackend = backend ?: run {
            status = "VPN engine is not ready. Restart the app and try again."
            return
        }
        status = "Connecting to the endpoint in your profile…"
        executor.execute {
            try {
                vpnBackend.setState(tunnel, Tunnel.State.UP, config)
            } catch (error: Exception) {
                runOnUiThread {
                    isConnected = false
                    status = "Connection failed: ${error.message ?: "Check the profile and server availability."}"
                }
            }
        }
    }

    private fun disconnectTunnel() {
        val vpnBackend = backend ?: return
        status = "Disconnecting…"
        executor.execute {
            try {
                vpnBackend.setState(tunnel, Tunnel.State.DOWN, null)
            } catch (error: Exception) {
                runOnUiThread { status = "Disconnect failed: ${error.message ?: "Unknown error"}" }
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
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("AZi VPN", color = silver, fontSize = 34.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Secure connection control", color = Color(0xFF9EACBC))
            Spacer(Modifier.height(22.dp))
            EmailAuthCard()
            Spacer(Modifier.height(26.dp))
            Text(
                if (connected) "CONNECTED" else "NOT CONNECTED",
                color = if (connected) Color(0xFF70D6A0) else silver,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(16.dp))
            Text(profileName, color = silver, fontSize = 16.sp)
            Spacer(Modifier.height(12.dp))
            Text(status, color = Color(0xFFB6C1CE), fontSize = 14.sp)
            Spacer(Modifier.height(28.dp))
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
                Text(if (connected) "Disconnect VPN" else "Connect VPN", fontSize = 17.sp)
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(
                onClick = onImport,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Import WireGuard profile (.conf)", color = silver)
            }
            Spacer(Modifier.height(24.dp))
            Text(
                "A real connection requires a valid WireGuard profile and an active VPN server. Selecting a region alone does not create a tunnel.",
                color = Color(0xFF8795A6),
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
        }
    }
}
