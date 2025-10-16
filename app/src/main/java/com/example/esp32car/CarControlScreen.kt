package com.example.esp32car

import android.bluetooth.BluetoothDevice
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarControlScreen(
    bluetoothManager: BluetoothManager,
    onEnableBluetooth: () -> Unit,
    onRequestPermissions: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isConnected by remember { mutableStateOf(false) }
    var selectedDevice by remember { mutableStateOf<BluetoothDevice?>(null) }
    var pairedDevices by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var showDeviceDialog by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf("Desconectado") }
    var isLoading by remember { mutableStateOf(false) }

    // Estados para tracking de botones presionados
    var isButtonPressed by remember { mutableStateOf(false) }
    var currentCommand by remember { mutableStateOf<Char?>(null) }

    // Actualizar estado de conexión
    LaunchedEffect(Unit) {
        isConnected = bluetoothManager.isConnected
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("CONTROL REMOTO - ESP32") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Tarjeta de estado de conexión
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (isConnected)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (isConnected) Icons.Default.Bluetooth else Icons.Default.BluetoothDisabled,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    if (selectedDevice != null) {
                        @Suppress("MissingPermission")
                        Text(
                            text = selectedDevice!!.name ?: "Dispositivo sin nombre",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Botones de conexión
            if (!isConnected) {
                Button(
                    onClick = {
                        if (!bluetoothManager.isBluetoothAvailable()) {
                            statusMessage = "Bluetooth no disponible"
                            return@Button
                        }

                        if (!bluetoothManager.isBluetoothEnabled()) {
                            onEnableBluetooth()
                            return@Button
                        }

                        if (!bluetoothManager.hasBluetoothPermissions()) {
                            onRequestPermissions()
                            return@Button
                        }

                        pairedDevices = bluetoothManager.getPairedDevices()
                        if (pairedDevices.isEmpty()) {
                            statusMessage = "No hay dispositivos emparejados"
                        } else {
                            showDeviceDialog = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isLoading
                ) {
                    Icon(Icons.Default.BluetoothSearching, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Seleccionar Dispositivo")
                }
            } else {
                Button(
                    onClick = {
                        bluetoothManager.disconnect()
                        isConnected = false
                        statusMessage = "Desconectado"
                        selectedDevice = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.BluetoothDisabled, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Desconectar")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Controles del carrito
            if (isConnected) {
                Text(
                    text = "Controles",
                    style = MaterialTheme.typography.headlineSmall
                )

                // Botón Avanzar
                PressableControlButton(
                    text = "Avanzar",
                    icon = Icons.Default.ArrowUpward,
                    enabled = isConnected && !isLoading,
                    command = 'a',
                    onPress = { command ->
                        if (!isButtonPressed) {
                            isButtonPressed = true
                            currentCommand = command
                            scope.launch {
                                bluetoothManager.sendCommand(command).fold(
                                    onSuccess = { statusMessage = "→ Avanzar" },
                                    onFailure = {
                                        statusMessage = "Error al enviar comando"
                                        isConnected = false
                                    }
                                )
                            }
                        }
                    },
                    onRelease = {
                        if (isButtonPressed) {
                            isButtonPressed = false
                            currentCommand = null
                            scope.launch {
                                bluetoothManager.sendCommand('s').fold(
                                    onSuccess = { statusMessage = "⏹ Detenido" },
                                    onFailure = {
                                        statusMessage = "Error al enviar comando"
                                        isConnected = false
                                    }
                                )
                            }
                        }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Botón Izquierda
                    PressableControlButton(
                        text = "Izquierda",
                        icon = Icons.Default.ArrowBack,
                        enabled = isConnected && !isLoading,
                        command = 'i',
                        onPress = { command ->
                            if (!isButtonPressed) {
                                isButtonPressed = true
                                currentCommand = command
                                scope.launch {
                                    bluetoothManager.sendCommand(command).fold(
                                        onSuccess = { statusMessage = "← Izquierda" },
                                        onFailure = {
                                            statusMessage = "Error al enviar comando"
                                            isConnected = false
                                        }
                                    )
                                }
                            }
                        },
                        onRelease = {
                            if (isButtonPressed) {
                                isButtonPressed = false
                                currentCommand = null
                                scope.launch {
                                    bluetoothManager.sendCommand('s').fold(
                                        onSuccess = { statusMessage = "⏹ Detenido" },
                                        onFailure = {
                                            statusMessage = "Error al enviar comando"
                                            isConnected = false
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    // Botón Derecha
                    PressableControlButton(
                        text = "Derecha",
                        icon = Icons.Default.ArrowForward,
                        enabled = isConnected && !isLoading,
                        command = 'd',
                        onPress = { command ->
                            if (!isButtonPressed) {
                                isButtonPressed = true
                                currentCommand = command
                                scope.launch {
                                    bluetoothManager.sendCommand(command).fold(
                                        onSuccess = { statusMessage = "→ Derecha" },
                                        onFailure = {
                                            statusMessage = "Error al enviar comando"
                                            isConnected = false
                                        }
                                    )
                                }
                            }
                        },
                        onRelease = {
                            if (isButtonPressed) {
                                isButtonPressed = false
                                currentCommand = null
                                scope.launch {
                                    bluetoothManager.sendCommand('s').fold(
                                        onSuccess = { statusMessage = "⏹ Detenido" },
                                        onFailure = {
                                            statusMessage = "Error al enviar comando"
                                            isConnected = false
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Botón Retroceder
                PressableControlButton(
                    text = "Retroceder",
                    icon = Icons.Default.ArrowDownward,
                    enabled = isConnected && !isLoading,
                    command = 'r',
                    onPress = { command ->
                        if (!isButtonPressed) {
                            isButtonPressed = true
                            currentCommand = command
                            scope.launch {
                                bluetoothManager.sendCommand(command).fold(
                                    onSuccess = { statusMessage = "↓ Retroceder" },
                                    onFailure = {
                                        statusMessage = "Error al enviar comando"
                                        isConnected = false
                                    }
                                )
                            }
                        }
                    },
                    onRelease = {
                        if (isButtonPressed) {
                            isButtonPressed = false
                            currentCommand = null
                            scope.launch {
                                bluetoothManager.sendCommand('s').fold(
                                    onSuccess = { statusMessage = "⏹ Detenido" },
                                    onFailure = {
                                        statusMessage = "Error al enviar comando"
                                        isConnected = false
                                    }
                                )
                            }
                        }
                    }
                )
            }
        }
    }

    // Diálogo para seleccionar dispositivo
    if (showDeviceDialog) {
        AlertDialog(
            onDismissRequest = { showDeviceDialog = false },
            title = { Text("Seleccionar Dispositivo") },
            text = {
                Column {
                    @Suppress("MissingPermission")
                    pairedDevices.forEach { device ->
                        TextButton(
                            onClick = {
                                selectedDevice = device
                                showDeviceDialog = false
                                isLoading = true
                                statusMessage = "Conectando..."

                                scope.launch {
                                    bluetoothManager.connectToDevice(device.address).fold(
                                        onSuccess = {
                                            isConnected = true
                                            statusMessage = "Conectado"
                                        },
                                        onFailure = { error ->
                                            isConnected = false
                                            statusMessage = "Error: ${error.message}"
                                        }
                                    )
                                    isLoading = false
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = device.name ?: "Dispositivo sin nombre\n${device.address}",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDeviceDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun PressableControlButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    command: Char,
    onPress: (Char) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = { /* El onClick ya no se usa, manejamos con pointerInput */ },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(80.dp)
            .pointerInput(enabled) {
                if (enabled) {
                    detectTapGestures(
                        onPress = {
                            // Llamar cuando se presiona el botón
                            onPress(command)

                            // Esperar a que se suelte (tryAwaitRelease suspende hasta que se suelta)
                            tryAwaitRelease()

                            // Llamar cuando se suelta el botón
                            onRelease()
                        }
                    )
                }
            },
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text)
        }
    }
}