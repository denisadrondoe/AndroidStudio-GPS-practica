package com.example.gps_practica

import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import android.graphics.Color as AColor
import androidx.compose.runtime.livedata.observeAsState
@Composable
fun MapTopBar(
    settingsViewModel: SettingsViewModel = viewModel(),
    locationViewModel: LocationViewModel = viewModel()
) {
    var expanded by remember { mutableStateOf(false) }
    var showIntervalDialog by remember { mutableStateOf(false) }
    var showDevicesDialog by remember { mutableStateOf(false) }

    var newDistance by remember { mutableStateOf(settingsViewModel.minDistanceMeters.value) }

    TopAppBar(
        title = { Text("GPS Practica") },
        actions = {
            IconButton(onClick = { expanded = true }) {
                Icon(imageVector = Icons.Default.Menu, contentDescription = "Meniu")
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(onClick = {
                    expanded = false
                    showIntervalDialog = true
                }) { Text("Frecvența de salvare") }

                // ➕ NOU: dialog pentru dispozitive & culori
                DropdownMenuItem(onClick = {
                    expanded = false
                    showDevicesDialog = true
                }) { Text("Dispozitive & Culori") }

                DropdownMenuItem(onClick = { expanded = false }) { Text("Despre") }
            }
        }
    )

    // EXISTENT: dialog interval/distanță
    if (showIntervalDialog) {
        AlertDialog(
            onDismissRequest = { showIntervalDialog = false },
            title = { Text("Setează frecvența de salvare") },
            text = {
                Column {
                    TextField(
                        value = newDistance.toString(),
                        onValueChange = { value -> newDistance = value.toFloatOrNull() ?: newDistance },
                        label = { Text("Distanță minimă (m)") }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    settingsViewModel.updateSettings(newDistance)
                    showIntervalDialog = false
                }) { Text("OK") }
            },
            dismissButton = { Button(onClick = { showIntervalDialog = false }) { Text("Anulează") } }
        )
    }

    // dialog Dispozitive & Culori
    if (showDevicesDialog) {
        val deviceIds by locationViewModel.deviceIds.observeAsState(emptyList())
        val selectedSet by settingsViewModel.selectedDeviceIds.observeAsState(emptySet())
        val deviceColors by settingsViewModel.deviceColors.observeAsState(emptyMap())
        val palette = settingsViewModel.palette

        AlertDialog(
            onDismissRequest = { showDevicesDialog = false },
            title = { Text("Dispozitive & Culori") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (deviceIds.isEmpty()) {
                        Text("Nu există încă dispozitive în DB.")
                    } else {
                        // buton „Selectează toate”
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    // gol = toate (vom trata în MapScreen)
                                    settingsViewModel.setSelectedDevices(emptySet())
                                }
                            ) { Text("Selectează toate") }
                            Spacer(Modifier.width(8.dp))
                            Text("(dacă nu bifezi nimic, se vor afișa toate)")
                        }

                        // lista de device-uri
                        deviceIds.forEach { id ->
                            val isChecked = selectedSet.contains(id) || selectedSet.isEmpty()
                            val currentColor = deviceColors[id] ?: settingsViewModel.getColorForDevice(id)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        // dacă vreau „toate”, las setul gol
                                        // altfel, mențin explicit setul
                                        val newSet = when {
                                            checked && selectedSet.isEmpty() -> setOf(id) // trec pe select explicit
                                            checked -> selectedSet + id
                                            else -> selectedSet - id
                                        }
                                        settingsViewModel.setSelectedDevices(newSet)
                                    }
                                )
                                Text("Device $id", modifier = Modifier.weight(1f))

                                // culoare curentă
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(composeColorFromInt(currentColor))
                                )

                                Spacer(Modifier.width(12.dp))

                                // paletă simplă de culori pentru alegere rapidă
                                Row {
                                    palette.forEach { cInt ->
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(composeColorFromInt(cInt))
                                                .clickable {
                                                    settingsViewModel.setColorForDevice(id, cInt)
                                                }
                                        )
                                        Spacer(Modifier.width(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showDevicesDialog = false }) { Text("OK") }
            },
            dismissButton = {
                Button(onClick = { showDevicesDialog = false }) { Text("Anulează") }
            }
        )
    }
}

// Helper: convertește ARGB int (android.graphics.Color) -> Compose Color
private fun composeColorFromInt(argb: Int): Color {
    val a = (AColor.alpha(argb) / 255f)
    val r = (AColor.red(argb) / 255f)
    val g = (AColor.green(argb) / 255f)
    val b = (AColor.blue(argb) / 255f)
    return Color(r, g, b, a)
}
