package com.pulse4pro.buds.ui

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Earbuds
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse4pro.buds.model.ConnectionMode
import com.pulse4pro.buds.ui.screens.ControlsScreen
import com.pulse4pro.buds.ui.screens.EqScreen
import com.pulse4pro.buds.ui.screens.HomeScreen
import com.pulse4pro.buds.ui.screens.LabScreen
import com.pulse4pro.buds.ui.theme.ObsidianTokens

private enum class PulseTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    EQ("EQ", Icons.Rounded.GraphicEq),
    CONTROLS("Controls", Icons.Rounded.Tune),
    LAB("Lab", Icons.Rounded.Science)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pulse4ProRoot(viewModel: BudsViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by remember { mutableStateOf(PulseTab.HOME) }
    var showDevicePicker by remember { mutableStateOf(false) }

    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result.values.all { it }
        viewModel.onBluetoothPermissionResult(granted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A0D16),
                        ObsidianTokens.Background,
                        Color(0xFF050609)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = state.statusBanner != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                state.statusBanner?.let { banner ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ObsidianTokens.SurfaceActive)
                            .border(1.dp, ObsidianTokens.HairlineBright, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = banner,
                            style = MaterialTheme.typography.labelMedium,
                            color = ObsidianTokens.TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss",
                            tint = ObsidianTokens.TextMuted,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { viewModel.dismissBanner() }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                Crossfade(targetState = activeTab, label = "tab_crossfade") { tab ->
                    when (tab) {
                        PulseTab.HOME -> HomeScreen(
                            state = state,
                            viewModel = viewModel,
                            onOpenDevicePicker = {
                                viewModel.refreshPairedDevices()
                                showDevicePicker = true
                            },
                            onNavigateToEq = { activeTab = PulseTab.EQ },
                            onNavigateToLab = { activeTab = PulseTab.LAB },
                            onNavigateToControls = { activeTab = PulseTab.CONTROLS }
                        )

                        PulseTab.EQ -> EqScreen(state = state, viewModel = viewModel)
                        PulseTab.CONTROLS -> ControlsScreen(state = state, viewModel = viewModel)
                        PulseTab.LAB -> LabScreen(state = state, viewModel = viewModel)
                    }
                }
            }
        }

        // Floating Obsidian bottom navigation pill
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 18.dp, vertical = 14.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(ObsidianTokens.SurfaceGlass)
                .border(1.dp, ObsidianTokens.HairlineBright.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PulseTab.entries.forEach { tab ->
                val selected = tab == activeTab
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) ObsidianTokens.IceCyanDim else Color.Transparent)
                        .border(
                            1.dp,
                            if (selected) ObsidianTokens.IceCyan.copy(alpha = 0.45f) else Color.Transparent,
                            CircleShape
                        )
                        .clickable { activeTab = tab }
                        .padding(horizontal = if (selected) 16.dp else 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) ObsidianTokens.IceCyan else ObsidianTokens.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    if (selected) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = ObsidianTokens.IceCyan
                        )
                    }
                }
            }
        }
    }

    if (showDevicePicker) {
        ModalBottomSheet(
            onDismissRequest = { showDevicePicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianTokens.SurfaceCard,
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Connect Galaxy Buds4 Pro",
                            style = MaterialTheme.typography.headlineSmall,
                            color = ObsidianTokens.TextPrimary
                        )
                        Text(
                            text = "SPP RFCOMM channel (GEARMANAGER)",
                            style = MaterialTheme.typography.labelSmall,
                            color = ObsidianTokens.TextMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = ObsidianTokens.IceCyan,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { viewModel.refreshPairedDevices() }
                    )
                }

                if (state.needsBluetoothPermission) {
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                btPermissionLauncher.launch(
                                    arrayOf(
                                        android.Manifest.permission.BLUETOOTH_CONNECT,
                                        android.Manifest.permission.BLUETOOTH_SCAN
                                    )
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianTokens.IceCyan,
                            contentColor = ObsidianTokens.Background
                        )
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Grant Bluetooth Permission", fontWeight = FontWeight.SemiBold)
                    }
                } else if (state.pairedDevices.isEmpty()) {
                    Text(
                        text = "No paired Bluetooth devices found yet. Pair your Galaxy Buds4 Pro in Android Settings, then tap refresh.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ObsidianTokens.TextSecondary
                    )
                } else {
                    state.pairedDevices.forEach { dev ->
                        val isCurrent = state.deviceAddress == dev.address &&
                            (state.connectionMode == ConnectionMode.LIVE_SPP ||
                                state.connectionMode == ConnectionMode.LIVE_SMEP ||
                                state.connectionMode == ConnectionMode.AUDIO_ONLY)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (dev.isLikelyBuds4Pro) ObsidianTokens.IceCyanDim else ObsidianTokens.Background)
                                .border(
                                    1.dp,
                                    if (isCurrent) ObsidianTokens.Emerald else if (dev.isLikelyBuds4Pro) ObsidianTokens.IceCyan.copy(alpha = 0.5f) else ObsidianTokens.Hairline,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    viewModel.connectToDevice(dev.address, dev.name)
                                    showDevicePicker = false
                                }
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (dev.isLikelyBuds4Pro) Icons.Rounded.Earbuds else Icons.Rounded.Bluetooth,
                                contentDescription = null,
                                tint = if (dev.isLikelyBuds4Pro) ObsidianTokens.IceCyan else ObsidianTokens.TextSecondary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = dev.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ObsidianTokens.TextPrimary
                                )
                                val meta = buildString {
                                    append(dev.address)
                                    if (dev.isConnected) append(" · Audio connected")
                                    dev.batteryPercent?.let { append(" · $it%") }
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (dev.isConnected) ObsidianTokens.Emerald else ObsidianTokens.TextMuted
                                )
                            }
                            if (isCurrent) {
                                Text("Connected", style = MaterialTheme.typography.labelSmall, color = ObsidianTokens.Emerald)
                            }
                        }
                    }
                    Text(
                        text = "Tip: On Samsung phones, Galaxy Buds Manager / Wearable may hold the exclusive SPP socket. Force-stop it in Settings → Apps for direct ANC control, or Pulse4Pro will still attach in A2DP + live 9-Band DSP mode.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ObsidianTokens.TextMuted
                    )
                }

                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = {
                        viewModel.enableDemoMode()
                        showDevicePicker = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianTokens.SurfaceActive,
                        contentColor = ObsidianTokens.TextPrimary
                    )
                ) {
                    Text("Use Studio Demo Preview")
                }
            }
        }
    }
}
